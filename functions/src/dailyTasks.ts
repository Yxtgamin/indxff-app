import * as crypto from "crypto";
import { onCall, onRequest, HttpsError } from "firebase-functions/v2/https";
import { creditVirtualPoints, db, istDateKey, REGION, requireAuth } from "./common";

const ADMOB_KEYS_URL = "https://gstatic.com/admob/reward/verifier-keys.json";

function hashAnswer(answer: string, salt: string): string {
  return crypto.createHash("sha256").update(`${salt}:${answer.trim().toLowerCase()}`).digest("hex");
}

function generateMathQuestions(dateKey: string, count: number, min: number, max: number) {
  const seedBase = parseInt(crypto.createHash("md5").update(dateKey).digest("hex").slice(0, 8), 16);
  const out: Array<{ id: string; text: string; type: string; options: string[]; category: string; difficulty: number }> = [];
  for (let i = 0; i < count; i++) {
    const a = min + ((seedBase + i * 17) % Math.max(1, max - min + 1));
    const b = min + ((seedBase + i * 31) % Math.max(1, max - min + 1));
    out.push({
      id: `math_${dateKey}_${i}`,
      text: `What is ${a} + ${b}?`,
      type: "MATH_AUTO",
      options: [],
      category: "Quick Math",
      difficulty: 1,
    });
  }
  return out;
}

export const getDailyQuiz = onCall({ region: REGION }, async (req) => {
  const uid = requireAuth(req.auth);
  const today = istDateKey();
  const [cfgSnap, qSnap, progSnap] = await Promise.all([
    db.ref("config/daily_quiz").get(),
    db.ref("quiz_questions").get(),
    db.ref(`daily_progress/${uid}/${today}`).get(),
  ]);

  const cfg = (cfgSnap.val() as Record<string, unknown>) ?? {};
  const count = Number(cfg.questionsPerDay ?? 5);
  const prog = (progSnap.val() as Record<string, unknown>) ?? {};

  const pool: Array<Record<string, unknown>> = [];
  qSnap.forEach((child) => {
    const val = child.val() as Record<string, unknown>;
    if (val && val.enabled !== false) {
      pool.push({
        id: child.key,
        text: String(val.text ?? ""),
        type: String(val.type ?? "MCQ"),
        options: Array.isArray(val.options) ? val.options : [],
        category: String(val.category ?? "Esports"),
        difficulty: Number(val.difficulty ?? 1),
      });
    }
  });

  const questions =
    pool.length >= count
      ? pool.slice(0, count)
      : [...pool, ...generateMathQuestions(today, count - pool.length, Number(cfg.mathMin ?? 1), Number(cfg.mathMax ?? 20))];

  return {
    dateKey: today,
    questions,
    quizDone: Boolean(prog.quizDone ?? false),
    correctCount: Number(prog.correct ?? 0),
    answeredCount: Number(prog.answered ?? 0),
  };
});

export const submitQuizAnswer = onCall({ region: REGION }, async (req) => {
  const uid = requireAuth(req.auth);
  const questionId = String(req.data?.questionId ?? "").trim();
  const answer = String(req.data?.answer ?? "").trim();
  if (!questionId || !answer) throw new HttpsError("invalid-argument", "Question ID and answer required.");

  const today = istDateKey();
  const cfg = ((await db.ref("config/daily_quiz").get()).val() as Record<string, unknown>) ?? {};
  const questionsPerDay = Number(cfg.questionsPerDay ?? 5);
  const quizReward = Number(cfg.quizReward ?? 10);
  const minCorrect = Number(cfg.minCorrect ?? 3);

  let isCorrect = false;
  let explanation = "";
  if (questionId.startsWith(`math_${today}_`)) {
    const idx = parseInt(questionId.split("_").pop() ?? "0", 10);
    const seedBase = parseInt(crypto.createHash("md5").update(today).digest("hex").slice(0, 8), 16);
    const min = Number(cfg.mathMin ?? 1);
    const max = Number(cfg.mathMax ?? 20);
    const a = min + ((seedBase + idx * 17) % Math.max(1, max - min + 1));
    const b = min + ((seedBase + idx * 31) % Math.max(1, max - min + 1));
    isCorrect = /^-?\d+$/.test(answer) && Number(answer) === a + b;
    explanation = `${a} + ${b} = ${a + b}`;
  } else {
    const q = (await db.ref(`quiz_questions/${questionId}`).get()).val() as Record<string, unknown> | null;
    if (!q) throw new HttpsError("not-found", "Question not found.");
    const hashes = Array.isArray(q.answerHashes) ? q.answerHashes.map(String) : [];
    const candidate = hashAnswer(answer, String(q.salt ?? ""));
    isCorrect = hashes.includes(candidate);
    explanation = String(q.explanation ?? "");
  }

  const progRef = db.ref(`daily_progress/${uid}/${today}`);
  let correctCount = 0;
  let answeredCount = 0;
  let quizDoneNow = false;
  let newlyCompleted = false;

  await progRef.transaction((p: Record<string, unknown> | null) => {
    const cur = p ?? { dateKey: today, quizDone: false, correct: 0, answered: 0, pointsToday: 0, adsToday: 0 };
    const prevDone = Boolean(cur.quizDone);
    answeredCount = Number(cur.answered ?? 0) + 1;
    correctCount = Number(cur.correct ?? 0) + (isCorrect ? 1 : 0);
    const passed = cfg.passRule === "MIN" ? correctCount >= minCorrect : answeredCount >= questionsPerDay;
    quizDoneNow = prevDone || passed;
    newlyCompleted = !prevDone && quizDoneNow;
    cur.answered = answeredCount;
    cur.correct = correctCount;
    cur.quizDone = quizDoneNow;
    if (newlyCompleted && quizReward > 0) {
      cur.pointsToday = Number(cur.pointsToday ?? 0) + quizReward;
    }
    return cur;
  });

  if (newlyCompleted && quizReward > 0) {
    await creditVirtualPoints(uid, quizReward, "deposit", "Quiz Reward", "Daily Quiz", today);
  }

  return {
    isCorrect,
    explanation,
    correctCount,
    answeredCount,
    quizDone: quizDoneNow,
    pointsAwarded: newlyCompleted ? quizReward : 0,
    message: newlyCompleted ? "Daily Quiz complete! Ad rewards unlocked." : isCorrect ? "Correct!" : "Incorrect.",
  };
});

export const issueAdNonce = onCall({ region: REGION }, async (req) => {
  const uid = requireAuth(req.auth);
  const tier = req.data?.tier === "low" ? "low" : "high";
  const today = istDateKey();

  const [tiersSnap, progSnap] = await Promise.all([
    db.ref("config/ad_tiers").get(),
    db.ref(`daily_progress/${uid}/${today}`).get(),
  ]);
  const tiers = (tiersSnap.val() as Record<string, unknown>) ?? {};
  const prog = (progSnap.val() as Record<string, unknown>) ?? {};

  if (!prog.quizDone) throw new HttpsError("failed-precondition", "Complete today's quiz first.");
  if (prog.blocked) throw new HttpsError("permission-denied", "Account blocked from daily ad rewards.");

  const maxPerDay = Number(tiers.maxAdsPerUserPerDay ?? 10);
  if (Number(prog.adsToday ?? 0) >= maxPerDay) {
    throw new HttpsError("resource-exhausted", "Daily ad limit reached.");
  }

  const tierCfg = (tiers[tier] as Record<string, unknown>) ?? {};
  const cooldown = Number(tierCfg.cooldownSeconds ?? 60) * 1000;
  if (Date.now() - Number(prog.lastAdAt ?? 0) < cooldown) {
    throw new HttpsError("resource-exhausted", "Cooldown active. Please wait.");
  }

  const nonce = crypto.randomBytes(16).toString("hex");
  await db.ref(`ad_nonces/${uid}/${nonce}`).set({ tier, createdAt: Date.now(), used: false });
  return { nonce };
});

export const adRewardCallback = onRequest({ region: REGION }, async (req, res) => {
  const rawQuery = req.originalUrl.split("?")[1] ?? "";
  const sig = String(req.query.signature ?? "");
  const keyId = String(req.query.key_id ?? "");
  const uid = String(req.query.user_id ?? "");
  const customData = String(req.query.custom_data ?? "");
  const [tierPart, nonce] = customData.split(":");

  if (!sig || !keyId || !uid || !nonce) {
    res.status(400).send("Missing SSV parameters");
    return;
  }

  const keysResp = await fetch(ADMOB_KEYS_URL);
  const keysJson = (await keysResp.json()) as { keys?: Array<{ keyId: number; pem: string }> };
  const keyObj = keysJson.keys?.find((k) => String(k.keyId) === keyId);
  const sigIndex = rawQuery.indexOf("&signature=");
  const signedContent = sigIndex >= 0 ? rawQuery.slice(0, sigIndex) : rawQuery;

  if (!keyObj) {
    res.status(403).send("Unknown AdMob key_id");
    return;
  }
  const verifier = crypto.createVerify("SHA256");
  verifier.update(signedContent);
  const normalizedSig = sig.replace(/-/g, "+").replace(/_/g, "/");
  if (!verifier.verify(keyObj.pem, Buffer.from(normalizedSig, "base64"))) {
    res.status(403).send("Invalid SSV signature");
    return;
  }

  const nonceRef = db.ref(`ad_nonces/${uid}/${nonce}`);
  const tx = await nonceRef.transaction((n: Record<string, unknown> | null) => {
    if (!n || n.used) return undefined;
    if (Date.now() - Number(n.createdAt ?? 0) > 30 * 60 * 1000) return undefined;
    n.used = true;
    return n;
  });
  if (!tx.committed) {
    res.status(200).send("Already processed or expired");
    return;
  }

  const tier = tierPart === "low" ? "low" : "high";
  const today = istDateKey();
  const [tiersSnap, progSnap] = await Promise.all([
    db.ref("config/ad_tiers").get(),
    db.ref(`daily_progress/${uid}/${today}`).get(),
  ]);
  const tiers = (tiersSnap.val() as Record<string, unknown>) ?? {};
  const tierCfg = (tiers[tier] as Record<string, unknown>) ?? {};
  const prog = (progSnap.val() as Record<string, unknown>) ?? {};
  const maxAds = Number(tiers.maxAdsPerUserPerDay ?? 10);
  const tierLimit = Number(tierCfg.dailyLimit ?? 5);
  const tierCount = tier === "high" ? Number(prog.highAdsToday ?? 0) : Number(prog.lowAdsToday ?? 0);

  if (prog.blocked || Number(prog.adsToday ?? 0) >= maxAds || tierCount >= tierLimit) {
    res.status(403).send("Daily reward limit reached or blocked");
    return;
  }

  const points = Number(tierCfg.rewardPerAd ?? 0);
  if (points > 0) {
    await creditVirtualPoints(uid, points, "deposit", "Ad Reward", `AdMob ${tier.toUpperCase()}`, nonce);
  }
  await db.ref(`ad_rewards/${uid}/${today}`).push({ uid, tier, points, nonce, verified: true, createdAt: Date.now() });
  await db.ref(`daily_progress/${uid}/${today}`).transaction((p: Record<string, unknown> | null) => {
    const cur = p ?? { dateKey: today };
    cur.adsToday = Number(cur.adsToday ?? 0) + 1;
    cur.pointsToday = Number(cur.pointsToday ?? 0) + points;
    cur.lastAdAt = Date.now();
    if (tier === "high") cur.highAdsToday = Number(cur.highAdsToday ?? 0) + 1;
    else cur.lowAdsToday = Number(cur.lowAdsToday ?? 0) + 1;
    return cur;
  });
  res.status(200).send("OK");
});

export const claimBonusTask = onCall({ region: REGION }, async (req) => {
  const uid = requireAuth(req.auth);
  const taskId = String(req.data?.taskId ?? "").trim();
  const today = istDateKey();
  const [taskSnap, progSnap] = await Promise.all([
    db.ref(`config/ad_tiers/bonusTasks/${taskId}`).get(),
    db.ref(`daily_progress/${uid}/${today}`).get(),
  ]);
  const task = taskSnap.val() as Record<string, unknown> | null;
  if (!task || task.enabled === false) throw new HttpsError("not-found", "Bonus task unavailable.");
  const adsReq = Number(task.adsRequired ?? 1);
  const prog = (progSnap.val() as Record<string, unknown>) ?? {};
  if (Number(prog.adsToday ?? 0) < adsReq) {
    throw new HttpsError("failed-precondition", `Watch ${adsReq} ads first.`);
  }
  const claimedRef = db.ref(`daily_progress/${uid}/${today}/claimedBonus/${taskId}`);
  const tx = await claimedRef.transaction((val) => (val ? undefined : true));
  if (!tx.committed) throw new HttpsError("already-exists", "Bonus already claimed today.");
  const pts = Number(task.bonusPoints ?? 0);
  if (pts > 0) await creditVirtualPoints(uid, pts, "deposit", "Daily Bonus", taskId, today);
  return { message: `+${pts} bonus virtual points credited!` };
});
