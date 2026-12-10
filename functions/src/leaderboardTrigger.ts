import { onValueWritten } from "firebase-functions/v2/database";
import { db, REGION } from "./common";

/**
 * Projects safe public leaderboard fields from /users/{uid} to /leaderboard_public/{uid}
 * so the User app never needs read access to private user records (email, phone, device/token).
 */
export const syncLeaderboardPublic = onValueWritten(
  { ref: "/users/{uid}", region: REGION, instance: "indxff-default-rtdb" },
  async (event) => {
    const uid = event.params.uid;
    const afterVal = event.data.after.val() as Record<string, unknown> | null;
    if (!afterVal) {
      await db.ref(`leaderboard_public/${uid}`).remove();
      return;
    }
    await db.ref(`leaderboard_public/${uid}`).set({
      uid,
      username: String(afterVal.username ?? afterVal.name ?? "Player"),
      profile_pic: String(afterVal.profile_pic ?? ""),
      winning: Number(afterVal.winning ?? 0),
      matches: Number(afterVal.matches ?? 0),
      banned: Boolean(afterVal.banned ?? false),
    });
  }
);
