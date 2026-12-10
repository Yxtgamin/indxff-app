import test from "node:test";
import assert from "node:assert/strict";
import crypto from "node:crypto";

function istDateKey(date) {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Kolkata",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(date);
  const map = Object.fromEntries(parts.map((p) => [p.type, p.value]));
  return `${map.year}-${map.month}-${map.day}`;
}

function hashAnswer(answer, salt) {
  return crypto.createHash("sha256").update(`${salt}:${answer.trim().toLowerCase()}`).digest("hex");
}

function extractSignedSsvQuery(rawQuery) {
  const sigIndex = rawQuery.indexOf("&signature=");
  return sigIndex >= 0 ? rawQuery.slice(0, sigIndex) : rawQuery;
}

test("istDateKey computes Asia/Kolkata calendar date correctly across UTC midnight", () => {
  // 2026-12-08T19:00:00Z is 2026-12-09 00:30:00 IST
  const key = istDateKey(new Date("2026-12-08T19:00:00.000Z"));
  assert.equal(key, "2026-12-09");
});

test("salted SHA-256 quiz answer hashing is deterministic and case/whitespace insensitive", () => {
  const salt = "abc123salt";
  assert.equal(hashAnswer(" Bermuda ", salt), hashAnswer("bermuda", salt));
  assert.notEqual(hashAnswer("bermuda", salt), hashAnswer("purgatory", salt));
});

test("AdMob SSV verifier extracts content strictly prior to &signature=", () => {
  const raw = "ad_network=5450213213286189855&custom_data=high%3Anonce123&reward_amount=1&user_id=u1&signature=MEUCIQ&key_id=1234";
  assert.equal(
    extractSignedSsvQuery(raw),
    "ad_network=5450213213286189855&custom_data=high%3Anonce123&reward_amount=1&user_id=u1"
  );
});

test("ECDSA SHA-256 signature verification succeeds for SSV signed payload", () => {
  const { publicKey, privateKey } = crypto.generateKeyPairSync("ec", { namedCurve: "prime256v1" });
  const pem = publicKey.export({ type: "spki", format: "pem" });
  const payload = "ad_network=1&custom_data=high:abc&user_id=u1";
  const sign = crypto.createSign("SHA256").update(payload).sign(privateKey, "base64");

  const verifier = crypto.createVerify("SHA256").update(payload);
  assert.equal(verifier.verify(pem, Buffer.from(sign, "base64")), true);
});

test("AdMob production ID validation accepts valid IDs and rejects Google test or malformed IDs", () => {
  const TEST_PREFIX = "ca-app-pub-3940256099942544";
  const APP_RE = /^ca-app-pub-\d{16}~\d{10}$/;
  const UNIT_RE = /^ca-app-pub-\d{16}\/\d{10}$/;
  const validate = (appId, highId, lowId) => {
    if (!appId || !highId || !lowId) return false;
    if ([appId, highId, lowId].some((v) => v.startsWith(TEST_PREFIX))) return false;
    return APP_RE.test(appId) && UNIT_RE.test(highId) && UNIT_RE.test(lowId) && highId !== lowId;
  };
  assert.equal(validate("ca-app-pub-1234567890123456~1234567890", "ca-app-pub-1234567890123456/1111111111", "ca-app-pub-1234567890123456/2222222222"), true);
  assert.equal(validate("ca-app-pub-3940256099942544~3347511713", "ca-app-pub-1234567890123456/1111111111", "ca-app-pub-1234567890123456/2222222222"), false);
  assert.equal(validate("ca-app-pub-1234567890123456/1111111111", "ca-app-pub-1234567890123456/1111111111", "ca-app-pub-1234567890123456/2222222222"), false);
  assert.equal(validate("ca-app-pub-1234567890123456~1234567890", "ca-app-pub-1234567890123456/1111111111", "ca-app-pub-1234567890123456/1111111111"), false);
});
