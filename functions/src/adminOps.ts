import { onCall, HttpsError } from "firebase-functions/v2/https";
import { db, logAdminAction, messaging, REGION, requireAdmin } from "./common";

export const sendAdminPush = onCall({ region: REGION }, async (req) => {
  const adminUid = await requireAdmin(req.auth);
  const title = String(req.data?.title ?? "INDxFF Update").trim();
  const body = String(req.data?.body ?? "").trim();
  const targetUid = String(req.data?.targetUid ?? "").trim();
  if (!body) throw new HttpsError("invalid-argument", "Notification body is required.");

  const now = Date.now();
  if (targetUid) {
    await db.ref(`user_notifications/${targetUid}`).push({ title, body, ts: now });
    const token = (await db.ref(`users/${targetUid}/fcmToken`).get()).val();
    if (token) {
      await messaging.send({ token: String(token), notification: { title, body } }).catch(() => undefined);
    }
  } else {
    await db.ref("notifications").push({ title, body, ts: now });
    await messaging.send({ topic: "all_users", notification: { title, body } }).catch(() => undefined);
  }

  await logAdminAction(adminUid, "sendAdminPush", targetUid || "all_users", title);
  return { message: "Notification dispatched." };
});

const TEST_ADMOB_PREFIX = "ca-app-pub-3940256099942544";
const APP_ID_REGEX = /^ca-app-pub-\d{16}~\d{10}$/;
const UNIT_ID_REGEX = /^ca-app-pub-\d{16}\/\d{10}$/;

interface ValidatedAdMobIds {
  ADMOB_APP_ID: string;
  ADMOB_REWARDED_HIGH_ID: string;
  ADMOB_REWARDED_INTERSTITIAL_LOW_ID: string;
}

function validateAdMobIds(raw: Record<string, unknown>): ValidatedAdMobIds {
  const appId = String(raw.ADMOB_APP_ID ?? "").trim();
  const highId = String(raw.ADMOB_REWARDED_HIGH_ID ?? "").trim();
  const lowId = String(raw.ADMOB_REWARDED_INTERSTITIAL_LOW_ID ?? "").trim();

  if (!appId || !highId || !lowId) {
    throw new HttpsError("invalid-argument", "All three AdMob IDs are required.");
  }
  if (appId.startsWith(TEST_ADMOB_PREFIX) || highId.startsWith(TEST_ADMOB_PREFIX) || lowId.startsWith(TEST_ADMOB_PREFIX)) {
    throw new HttpsError("invalid-argument", "Google sample test AdMob IDs cannot be published to production.");
  }
  if (!APP_ID_REGEX.test(appId)) {
    throw new HttpsError("invalid-argument", "Invalid ADMOB_APP_ID format (ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY).");
  }
  if (!UNIT_ID_REGEX.test(highId)) {
    throw new HttpsError("invalid-argument", "Invalid ADMOB_REWARDED_HIGH_ID format (ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ).");
  }
  if (!UNIT_ID_REGEX.test(lowId)) {
    throw new HttpsError("invalid-argument", "Invalid ADMOB_REWARDED_INTERSTITIAL_LOW_ID format (ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ).");
  }
  if (highId === lowId) {
    throw new HttpsError("invalid-argument", "High Reward and Low Reward Ad Unit IDs must be distinct.");
  }
  return {
    ADMOB_APP_ID: appId,
    ADMOB_REWARDED_HIGH_ID: highId,
    ADMOB_REWARDED_INTERSTITIAL_LOW_ID: lowId,
  };
}

async function resolveAdminActorName(uid: string, tokenEmail?: unknown): Promise<string> {
  const [nameSnap, emailSnap] = await Promise.all([
    db.ref(`users/${uid}/username`).get(),
    db.ref(`users/${uid}/email`).get(),
  ]);
  const username = String(nameSnap.val() ?? "").trim();
  const email = String(emailSnap.val() ?? tokenEmail ?? "").trim();
  return username && email ? `${username} (${email})` : username || email || uid;
}

export const publishRemoteConfig = onCall({ region: REGION }, async (req) => {
  const adminUid = await requireAdmin(req.auth);
  const config = req.data?.config as Record<string, unknown> | undefined;
  const note = String(req.data?.note ?? "Published update").trim() || "Published update";
  if (!config || typeof config !== "object") {
    throw new HttpsError("invalid-argument", "Valid config object required.");
  }

  const now = Date.now();
  const actorName = await resolveAdminActorName(adminUid, req.auth?.token?.email);
  const rawAdmob = config.admob as Record<string, unknown> | undefined;
  let admobFull: ValidatedAdMobIds | null = null;

  if (rawAdmob && typeof rawAdmob === "object" && (rawAdmob.ADMOB_APP_ID || rawAdmob.ADMOB_REWARDED_HIGH_ID || rawAdmob.ADMOB_REWARDED_INTERSTITIAL_LOW_ID)) {
    admobFull = validateAdMobIds(rawAdmob);
  } else {
    const existingSnap = await db.ref("admob_settings").get();
    if (existingSnap.exists()) {
      const existing = existingSnap.val() as Record<string, unknown>;
      if (existing.ADMOB_APP_ID && existing.ADMOB_REWARDED_HIGH_ID && existing.ADMOB_REWARDED_INTERSTITIAL_LOW_ID) {
        admobFull = validateAdMobIds(existing);
      }
    }
  }

  const { admob: _ignoredClientAdmob, ...restConfig } = config;
  const publicAdmobUnits = admobFull
    ? {
        ADMOB_REWARDED_HIGH_ID: admobFull.ADMOB_REWARDED_HIGH_ID,
        ADMOB_REWARDED_INTERSTITIAL_LOW_ID: admobFull.ADMOB_REWARDED_INTERSTITIAL_LOW_ID,
      }
    : undefined;

  const publicStamped = {
    ...restConfig,
    ...(publicAdmobUnits ? { admob: publicAdmobUnits } : {}),
    publishedAt: now,
    publishedBy: adminUid,
    publishedByName: actorName,
  };
  const historyStamped = {
    ...restConfig,
    ...(admobFull ? { admob: admobFull } : {}),
    publishedAt: now,
    publishedBy: adminUid,
    publishedByName: actorName,
  };

  await db.ref("app_config").set(publicStamped);
  if (admobFull) {
    await db.ref("admob_settings").set({
      ...admobFull,
      pendingApkBuild: true,
      updatedAt: now,
      updatedBy: adminUid,
      updatedByName: actorName,
    });
  }
  await db.ref("app_config_history").push({
    config: historyStamped,
    note,
    publishedAt: now,
    publishedBy: adminUid,
    publishedByName: actorName,
  });

  const histSnap = await db.ref("app_config_history").orderByChild("publishedAt").get();
  if (histSnap.numChildren() > 20) {
    const keys: string[] = [];
    histSnap.forEach((c) => {
      if (c.key) keys.push(c.key);
    });
    const toRemove = keys.slice(0, keys.length - 20);
    await Promise.all(toRemove.map((k) => db.ref(`app_config_history/${k}`).remove()));
  }

  await logAdminAction(adminUid, "publishRemoteConfig", admobFull ? "admob_settings" : "app_config", note);
  return { message: admobFull ? "AdMob & Remote Config published." : "Remote config published." };
});

export const rollbackRemoteConfig = onCall({ region: REGION }, async (req) => {
  const adminUid = await requireAdmin(req.auth);
  const versionId = String(req.data?.versionId ?? "").trim();
  if (!versionId) throw new HttpsError("invalid-argument", "Version ID required.");

  const snap = await db.ref(`app_config_history/${versionId}`).get();
  if (!snap.exists()) throw new HttpsError("not-found", "Config version not found.");
  const entry = snap.val() as { config?: Record<string, unknown> };
  if (!entry.config) throw new HttpsError("failed-precondition", "Missing config payload.");

  const now = Date.now();
  const actorName = await resolveAdminActorName(adminUid, req.auth?.token?.email);
  const { admob: snapAdmobRaw, ...restSnapConfig } = entry.config;
  let restoredAdmob: ValidatedAdMobIds | null = null;
  if (snapAdmobRaw && typeof snapAdmobRaw === "object") {
    const rec = snapAdmobRaw as Record<string, unknown>;
    if (rec.ADMOB_APP_ID && rec.ADMOB_REWARDED_HIGH_ID && rec.ADMOB_REWARDED_INTERSTITIAL_LOW_ID) {
      restoredAdmob = validateAdMobIds(rec);
    }
  } else {
    const currentUnitsSnap = await db.ref("app_config/admob").get();
    if (currentUnitsSnap.exists()) {
      const curUnits = currentUnitsSnap.val() as Record<string, unknown>;
      await db.ref("app_config").set({
        ...restSnapConfig,
        admob: curUnits,
        publishedAt: now,
        publishedBy: adminUid,
        publishedByName: actorName,
      });
      await logAdminAction(adminUid, "rollbackRemoteConfig", versionId, "Rolled back app_config (preserved AdMob units)");
      return { message: "Rolled back remote config (existing AdMob units preserved)." };
    }
  }

  await db.ref("app_config").set({
    ...restSnapConfig,
    ...(restoredAdmob
      ? {
          admob: {
            ADMOB_REWARDED_HIGH_ID: restoredAdmob.ADMOB_REWARDED_HIGH_ID,
            ADMOB_REWARDED_INTERSTITIAL_LOW_ID: restoredAdmob.ADMOB_REWARDED_INTERSTITIAL_LOW_ID,
          },
        }
      : {}),
    publishedAt: now,
    publishedBy: adminUid,
    publishedByName: actorName,
  });

  if (restoredAdmob) {
    await db.ref("admob_settings").set({
      ...restoredAdmob,
      pendingApkBuild: true,
      updatedAt: now,
      updatedBy: adminUid,
      updatedByName: actorName,
    });
  }

  await logAdminAction(adminUid, "rollbackRemoteConfig", versionId, `Rolled back config to ${versionId}`);
  return { message: "Rolled back remote config." };
});
