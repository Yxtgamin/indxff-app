import * as admin from "firebase-admin";
import { HttpsError } from "firebase-functions/v2/https";

if (!admin.apps.length) {
  admin.initializeApp();
}

export const db = admin.database();
export const messaging = admin.messaging();
export const REGION = "asia-southeast1";

export function requireAuth(auth?: { uid?: string; token?: Record<string, unknown> }): string {
  if (!auth?.uid) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }
  return auth.uid;
}

export async function requireAdmin(auth?: { uid?: string; token?: Record<string, unknown> }): Promise<string> {
  const uid = requireAuth(auth);
  if (auth?.token?.admin === true) return uid;
  const roleSnap = await db.ref(`users/${uid}/role`).get();
  if (roleSnap.val() === "admin") return uid;
  throw new HttpsError("permission-denied", "Admin privileges required.");
}

export function istDateKey(date = new Date()): string {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Kolkata",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(date);
  const map = Object.fromEntries(parts.map((p) => [p.type, p.value]));
  return `${map.year}-${map.month}-${map.day}`;
}

export async function debitVirtualPoints(
  uid: string,
  amount: number,
  txType: string,
  method: string,
  trxId = ""
): Promise<{ fromDep: number; fromWin: number }> {
  if (amount <= 0) throw new HttpsError("invalid-argument", "Amount must be positive.");
  let fromDep = 0;
  let fromWin = 0;
  const txResult = await db.ref(`users/${uid}`).transaction((user: Record<string, unknown> | null) => {
    if (!user) return user;
    const dep = Number(user.deposit ?? user.balance ?? 0);
    const win = Number(user.winning ?? 0);
    if (dep + win < amount) {
      return undefined; // Abort transaction cleanly
    }
    const useDep = Math.min(dep, amount);
    const useWin = amount - useDep;
    fromDep = useDep;
    fromWin = useWin;
    user.deposit = dep - useDep;
    user.balance = dep - useDep;
    user.winning = win - useWin;
    return user;
  });

  if (!txResult.committed) {
    throw new HttpsError("failed-precondition", "Insufficient virtual points.");
  }

  await db.ref(`transactions/${uid}`).push({
    type: txType,
    method,
    amount,
    status: "Completed",
    date: istDateKey(),
    trxId,
    createdAt: Date.now(),
  });
  return { fromDep, fromWin };
}

export async function creditVirtualPoints(
  uid: string,
  amount: number,
  bucket: "deposit" | "winning",
  txType: string,
  method: string,
  trxId = ""
): Promise<void> {
  if (amount <= 0) return;
  await db.ref(`users/${uid}`).transaction((user: Record<string, unknown> | null) => {
    if (!user) return user;
    if (bucket === "winning") {
      user.winning = Number(user.winning ?? 0) + amount;
    } else {
      const next = Number(user.deposit ?? user.balance ?? 0) + amount;
      user.deposit = next;
      user.balance = next;
    }
    return user;
  });

  await db.ref(`transactions/${uid}`).push({
    type: txType,
    method,
    amount,
    status: "Completed",
    date: istDateKey(),
    trxId,
    createdAt: Date.now(),
  });
}

export async function logAdminAction(actorUid: string, action: string, target: string, details: string): Promise<void> {
  const actorNameSnap = await db.ref(`users/${actorUid}/username`).get();
  await db.ref("admin_activity_log").push({
    actorUid,
    actorName: String(actorNameSnap.val() ?? "Admin"),
    action,
    target,
    details,
    createdAt: Date.now(),
  });
}
