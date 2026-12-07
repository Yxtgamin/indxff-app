# Phase 5A - Admin app (first part)

Build: `./gradlew :app-admin:assembleDebug`  (needs its own google-services.json for com.indxff.admin).

## Login
Firebase email + password, and the account must have `users/{uid}/role = "owner"`.
The web admin used a PIN stored in app_settings/admin_pin (readable by anyone). The new app does NOT use it.
Make your own account an owner once in the Firebase Console (users > your uid > role = owner), then delete app_settings/admin_pin.

## Screens in this step
- Dashboard: users, matches, pending withdraws (count + amount), total balances, banned users.
- Users: search, filters, details. Manual balance (add / take away, Main or Winning), clear balances, role (User / Moderator / Owner),
  ban (permanent or temporary with reason and evidence, same data as the web admin) and unban.
- Withdraws: Pending and History. Pay / Reject. NEW-APP requests have the money reserved at request time (reserved=true):
  Pay only marks it paid, Reject refunds Winning. OLD web requests are not reserved: Pay takes the money (same as the web admin).
  Do not pay new-app requests from the old web admin (it would take the money a second time).
- Daily Tasks Manager: Rewards (two ad tiers, global rules, bonus tasks, live earnings preview), Questions (bank, search, categories,
  add / edit / preview / enable / delete, bulk import, 10 sample questions, per-question stats), Quiz settings, Live (ads, coins, budget
  left, per-player log with FLAGGED), Block (block players from Daily Tasks).
- Remote Config & Content: feature switches (withdraw, gift card, chat, daily tasks), raw JSON editor with validation and preview,
  content pages (HTML / Markdown), history of the last 20 versions with rollback, every change in admin_log.
  (A native app cannot run new code, so there is no code editor.)

## Not built yet (shown as "next" in the menu)
Tournaments (categories, matches, room, results, prizes), banners, offers, promotions, notifications + push, theme / font / group stores,
rules pages + app intro, settings (maintenance, contacts, version), backup / restore, activity log viewer, gift code list.
The user app does not show the content pages yet (next step).

## Assumptions
- Withdraw payment methods are read from app_settings/payment_methods; the admin editor comes with Settings.
- Withdraw minimums: first request 10, next 100 (like the web). Override with app_settings/withdraw_first_min and withdraw_next_min.
- Question answers are stored only as SHA-256(salt + lowercase answer); editing a question with an empty answer field keeps the old answer.


# Phase 5B additions
- Admin menu "AdMob IDs": Test mode switch (ON by default), AdMob App ID (reference), several Rewarded ids and several
  Rewarded Interstitial ids (tried in order), format check, Save. The player app follows config/admob live.
- The AdMob App ID itself must be inside the APK: build setting ADMOB_APP_ID (local.properties or the GitHub variable ADMOB_APP_ID).
  Default is Google's sample id (test ads only).
- .github/workflows/android.yml builds both debug APKs in the cloud (needs app_logo.png, both google-services.json, optional ci/ci-debug.store).
