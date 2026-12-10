import * as crypto from "crypto";
import { onCall, HttpsError } from "firebase-functions/v2/https";
import {
  creditVirtualPoints,
  db,
  debitVirtualPoints,
  logAdminAction,
  REGION,
  requireAdmin,
  requireAuth,
} from "./common";

export const joinMatch = onCall({ region: REGION }, async (req) => {
  const uid = requireAuth(req.auth);
  const matchId = String(req.data?.matchId ?? "").trim();
  const players = Array.isArray(req.data?.players) ? req.data.players : [];
  if (!matchId || players.length === 0 || players.length > 4) {
    throw new HttpsError("invalid-argument", "Match ID and 1-4 players are required.");
  }

  const matchRef = db.ref(`matches/${matchId}`);
  const matchSnap = await matchRef.get();
  if (!matchSnap.exists()) throw new HttpsError("not-found", "Match not found.");
  const match = matchSnap.val() as Record<string, unknown>;
  const phaseStr = String(match.status ?? "upcoming").toLowerCase();
  if (phaseStr.includes("cancel") || phaseStr.includes("complet") || phaseStr.includes("finish") || phaseStr.includes("live") || phaseStr.includes("ongoing")) {
    throw new HttpsError("failed-precondition", "Match registration is closed.");
  }
  const entryFee = Math.max(0, Number(match.entry ?? 0));
  const totalSlots = Number(match.total ?? 0);

  const partSnap = await db.ref(`match_participants/${matchId}`).get();
  let alreadyJoined = false;
  partSnap.forEach((child) => {
    const p = child.val() as Record<string, unknown>;
    if (p?.joinedBy === uid || child.key === uid) alreadyJoined = true;
  });
  if (alreadyJoined) throw new HttpsError("already-exists", "You have already joined this match.");

  const currentCount = partSnap.numChildren();
  if (totalSlots > 0 && currentCount + players.length > totalSlots) {
    throw new HttpsError("resource-exhausted", "Not enough slots available.");
  }

  if (entryFee > 0) {
    await debitVirtualPoints(uid, entryFee, "Match Entry", "Virtual Points", matchId);
  }

  const now = Date.now();
  const updates: Record<string, unknown> = {};
  players.forEach((pl: Record<string, unknown>, idx: number) => {
    const key = db.ref(`match_participants/${matchId}`).push().key!;
    updates[`match_participants/${matchId}/${key}`] = {
      ign: String(pl.ign ?? "").trim(),
      uid: String(pl.uid ?? "").trim(),
      joinedBy: uid,
      slot: currentCount + idx + 1,
      joinedAt: now,
    };
  });
  await db.ref().update(updates);

  await matchRef.child("joined").transaction((val) => Number(val ?? 0) + players.length);
  await db.ref(`users/${uid}/matches`).transaction((val) => Number(val ?? 0) + 1);

  return { message: "Joined match successfully!" };
});

export const giftCreate = onCall({ region: REGION }, async (req) => {
  const uid = requireAuth(req.auth);
  const amount = Number(req.data?.amount ?? 0);
  if (!Number.isFinite(amount) || amount < 5 || amount > 50000) {
    throw new HttpsError("invalid-argument", "Amount must be between 5 and 50,000 virtual points.");
  }

  const { fromDep, fromWin } = await debitVirtualPoints(uid, amount, "Gift Sent", "Virtual Gift Card");
  const seg = () => crypto.randomBytes(2).toString("hex").toUpperCase();
  const code = `GIFT-${seg()}-${seg()}`;
  const now = Date.now();

  await db.ref().update({
    [`gift_codes/${code}`]: {
      code,
      amount,
      fromDep,
      fromWin,
      creator: uid,
      status: "active",
      claimed: false,
      cancelled: false,
      createdAt: now,
    },
    [`gift_idx/${uid}/${code}`]: now,
  });

  return { code };
});

export const giftClaim = onCall({ region: REGION }, async (req) => {
  const uid = requireAuth(req.auth);
  const code = String(req.data?.code ?? "").trim().toUpperCase();
  if (!code) throw new HttpsError("invalid-argument", "Gift code required.");

  const codeRef = db.ref(`gift_codes/${code}`);
  const nameSnap = await db.ref(`users/${uid}/username`).get();
  const claimerName = String(nameSnap.val() ?? "Player");
  let claimedAmount = 0;

  const tx = await codeRef.transaction((g: Record<string, unknown> | null) => {
    if (!g) return g;
    if (g.status !== "active" || g.claimed || g.cancelled) return undefined;
    if (g.creator === uid) return undefined;
    claimedAmount = Number(g.amount ?? 0);
    g.status = "claimed";
    g.claimed = true;
    g.claimed_by = uid;
    g.claimed_name = claimerName;
    g.claimedAt = Date.now();
    return g;
  });

  if (!tx.committed || claimedAmount <= 0) {
    throw new HttpsError("failed-precondition", "Gift code invalid, already claimed, or created by you.");
  }

  await creditVirtualPoints(uid, claimedAmount, "deposit", "Gift Received", "Virtual Gift Card", code);
  return { message: `+${claimedAmount} virtual points added from gift card!` };
});

export const giftCancel = onCall({ region: REGION }, async (req) => {
  const uid = requireAuth(req.auth);
  const code = String(req.data?.code ?? "").trim().toUpperCase();
  const codeRef = db.ref(`gift_codes/${code}`);
  let refundDep = 0;
  let refundWin = 0;

  const tx = await codeRef.transaction((g: Record<string, unknown> | null) => {
    if (!g) return g;
    if (g.creator !== uid || g.status !== "active" || g.claimed || g.cancelled) return undefined;
    refundDep = Number(g.fromDep ?? g.amount ?? 0);
    refundWin = Number(g.fromWin ?? 0);
    g.status = "cancelled";
    g.cancelled = true;
    return g;
  });

  if (!tx.committed) {
    throw new HttpsError("failed-precondition", "Cannot cancel this gift code.");
  }
  if (refundDep > 0) await creditVirtualPoints(uid, refundDep, "deposit", "Gift Refund", "Gift Code Cancelled", code);
  if (refundWin > 0) await creditVirtualPoints(uid, refundWin, "winning", "Gift Refund", "Gift Code Cancelled", code);

  return { message: "Gift code cancelled and virtual points refunded." };
});

export const claimReferral = onCall({ region: REGION }, async (req) => {
  const uid = requireAuth(req.auth);
  const [targetSnap, rewardSnap, userSnap] = await Promise.all([
    db.ref("app_settings/referral_target").get(),
    db.ref("app_settings/referral_reward").get(),
    db.ref(`users/${uid}`).get(),
  ]);
  const target = Number(targetSnap.val() ?? 5);
  const reward = Number(rewardSnap.val() ?? 20);
  const user = (userSnap.val() as Record<string, unknown>) ?? {};
  const referCount = Number(user.referCount ?? 0);

  const consumedTx = await db.ref(`users/${uid}/referConsumed`).transaction((cur) => {
    const prev = Number(cur ?? -1);
    if (referCount < target || prev >= referCount) return undefined;
    return referCount;
  });
  if (!consumedTx.committed) {
    throw new HttpsError("failed-precondition", `Invite ${target} friends first to unlock this bonus.`);
  }

  await creditVirtualPoints(uid, reward, "deposit", "Referral Bonus", "Milestone Reward");
  return { message: `+${reward} virtual points claimed!` };
});

export const distributePrizes = onCall({ region: REGION }, async (req) => {
  const adminUid = await requireAdmin(req.auth);
  const matchId = String(req.data?.matchId ?? "").trim();
  const rows = Array.isArray(req.data?.results) ? req.data.results : [];
  if (!matchId || rows.length === 0) {
    throw new HttpsError("invalid-argument", "Match ID and result rows required.");
  }
  const distSnap = await db.ref(`matches/${matchId}/prizesDistributed`).get();
  if (distSnap.val() === true) {
    throw new HttpsError("already-exists", "Prizes have already been distributed for this match.");
  }

  for (const row of rows as Array<Record<string, unknown>>) {
    const winnerUid = String(row.uid ?? "").trim();
    const prize = Number(row.prize ?? 0);
    if (winnerUid && prize > 0) {
      await creditVirtualPoints(winnerUid, prize, "winning", "Match Winning", "Tournament Prize", matchId);
    }
  }

  await db.ref(`matches/${matchId}`).update({
    results: rows,
    prizesDistributed: true,
    status: "Completed",
  });
  await logAdminAction(adminUid, "distributePrizes", matchId, `Distributed prizes to ${rows.length} entries`);
  return { message: "Virtual tournament prizes distributed." };
});
