# INDxFF Multi-Module Native Android Project

Native Kotlin + Jetpack Compose + Material 3 rewrite of **INDxFF**, connected strictly to Firebase project **`indxff`** (`asia-southeast1`), organized into three Gradle modules plus TypeScript Firebase Cloud Functions.

## Project Structure

- **`:core`** — Shared Firebase Realtime Database / Storage / Messaging / Functions clients, domain models (`UserProfile`, `Match`, `Offer`, `GiftCode`, `DailyTasks`, `RemoteAppConfig`), Material 3 design system (`IndxffColors`, `IndxffTheme`), 6-language localization (`en`, `bn`, `hi`, `ta`, `te`, `mr`), and `ValidationUtils`.
- **`:app-user` (`com.indxff.user`)** — Player app featuring Email + Google Sign-In, tournament brackets, My Matches & Leaderboard (`/leaderboard_public`), non-redeemable Virtual Points Wallet & Gift Cards, Daily Quiz + AdMob Rewarded / Rewarded Interstitial SSV + Google UMP Consent, 1-on-1 & Group/Channel Chat (with voice notes & media), Theme/Font/Group Stores, Offers, Promotions, Refer & Earn, and Moderator tools.
- **`:app-admin` (`com.indxff.admin`)** — Control console gated by Firebase Authentication (`admin == true` custom claim or `users/{uid}/role == "admin"`), managing Users, Virtual Gift Codes, Tournaments & Prize Distribution, Daily Tasks & Salted Quiz Bank, Banners, Offers, Promotions, Groups Moderation, Stores, Rules, Intro Slides, FCM Push, Remote Config (20-version rollback), and RTDB Backup Export.
- **`functions/`** — Firebase Cloud Functions v2 (`asia-southeast1`) implementing atomic transactions, `syncLeaderboardPublic` trigger, `adRewardCallback` AdMob SSV ECDSA verifier, salted quiz grading, gift cards, referrals, and admin config versioning.

---

## Prerequisites

- **JDK 17** & **Android Studio Ladybug+** (Android SDK Platform 35, Build Tools 35.x)
- **Gradle 8.7** (configured in `gradle/gradle-wrapper.properties`)
- **Node.js 20+** & **Firebase CLI** (`npm install -g firebase-tools`)

---

## Local Build & Tests

1. Copy `local.properties.example` to `local.properties` and set `sdk.dir` to your Android SDK path.
2. Debug builds automatically use Google's official sample AdMob App ID & Ad Unit IDs (`ca-app-pub-3940256099942544~3347511713`).
3. Run tests and compile APKs locally:

```bash
# Run Android unit tests
gradle :core:testDebugUnitTest

# Build User & Admin debug APKs
gradle :app-user:assembleDebug :app-admin:assembleDebug

# Build & test Cloud Functions
cd functions && npm install && npm run build && npm test
```

---

## Firebase Deployment (`indxff`)

1. Authenticate and verify project selection:
   ```bash
   firebase login
   firebase use indxff
   ```
2. Deploy Realtime Database Rules, Storage Rules, and Cloud Functions:
   ```bash
   firebase deploy --only database,storage,functions
   ```
3. **Grant First Admin Access**: In Firebase Console -> Realtime Database, set `/users/<ADMIN_UID>/role` to `"admin"` (or assign `{ "admin": true }` custom auth claim via a privileged admin script). Never store passwords or PINs in client code.

---

## AdMob & SSV Production Setup

1. Create your Rewarded (**High Tier**) and Rewarded Interstitial (**Low Tier**) ad units in AdMob Console.
2. Set both ad units' **Server-Side Verification (SSV) Callback URL** to your deployed `adRewardCallback` HTTPS URL in `asia-southeast1`:
   `https://asia-southeast1-indxff.cloudfunctions.net/adRewardCallback`
3. Configure UMP GDPR/privacy consent forms inside AdMob Privacy & Messaging.
4. Supply production AdMob IDs and keystore credentials via `local.properties` or GitHub Actions Secrets (`ADMOB_APP_ID`, `ADMOB_REWARDED_HIGH_ID`, `ADMOB_REWARDED_INTERSTITIAL_LOW_ID`, `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) before building release artifacts:
   ```bash
   gradle :app-user:bundleRelease :app-user:assembleRelease :app-admin:assembleRelease
   ```
   *(User-facing non-redeemable virtual points only; no real-money payments or cashouts.)*
