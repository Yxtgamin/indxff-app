# INDxFF Android - Phase 1

## What is in this phase
Gradle project (3 modules), version catalog, manifests, `:core` (models, Firebase paths, wallet interface,
theme, navigation skeleton), both app shells, logo + icon tooling.

## Folder tree
IndxffAndroid/
  settings.gradle.kts, build.gradle.kts, gradle.properties, local.properties.example
  gradle/libs.versions.toml, gradle/gradle-wrapper.properties
  scripts/make_icons.py
  core/        models, data/Paths, WalletRepository, theme, nav, util, shared res (logo, launcher icon)
  app-user/    com.indxff.user   (player app)
  app-admin/   com.indxff.admin  (admin app, separate APK)

## Before the first build (required)
1. Put your logo at `core/src/main/res/drawable-nodpi/app_logo.png` (square, 512x512 or more).
   Optional: `admin_logo.png` in the same folder (otherwise the user logo is reused).
2. Run `pip install pillow` then `python3 scripts/make_icons.py`
   (Android Studio alternative: right-click `app-user/res` > New > Image Asset > Launcher Icons (Adaptive)
   > pick the logo. The script is still needed for the notification icon `ic_stat_notify`.)
3. Add `google-services.json` into BOTH `app-user/` and `app-admin/`
   (register `com.indxff.user` and `com.indxff.admin` in your Firebase project `ind-tournament-bb712`).
4. Open in Android Studio (Jdk 17) or run `gradle :app-user:assembleDebug`.
   `gradlew` is not included: Android Studio creates it, or run `gradle wrapper --gradle-version 8.7` once.

## Notification small icon
Android needs a flat white silhouette. The script makes it from the logo's transparency (or from its
bright areas if the logo has no transparency). Output: `drawable-*dpi/ic_stat_notify.png`.

## Change the application ids
Only in `gradle.properties` (`userAppId`, `adminAppId`). Also re-register in Firebase.

## Assumptions
- Money fields use Double; Phase 2 aligns field names with user.html where they differ.
- The splash uses the same logo through the adaptive foreground drawable.
- AdMob: debug = Google test ids; release reads `ADMOB_*` from local.properties. Never tap your own live ads.
- Not compiled here (no Android SDK in my sandbox); versions are pinned to a known-compatible set
  (AGP 8.5.2, Kotlin 1.9.24, Compose compiler 1.5.14, Gradle 8.7).
