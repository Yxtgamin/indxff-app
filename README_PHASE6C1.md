# Phase 6C1 (first third of Phase C): Settings, Notices, Intro, Logs, Gift codes

## Important bug fixed (gift codes)
The web app and the Android app saved gift codes in DIFFERENT formats, so a code made in one could not be claimed in the other.
Android now uses the web format: `gift_codes/{code} = {code, amount, fromDep, fromWin, creator_uid, creator_name, status: active|claimed|cancelled, created, claimed_by, claimed_name, claimed_at}`,
`gift_idx/{uid}/{code} = {amount, created}`, and transactions `Gift Sent / Gift Received / Gift Refund` with method `Gift Code`, `trxId`, status `Completed`.
Old test codes made by an earlier Android build (flags `claimed` / `cancelled`) are still shown but should be deleted.

## New admin menu items
- **Settings** (one scrolling page, several Save buttons):
  - Maintenance: message + Turn ON / Turn OFF (`app_settings/maintenance`).
  - App, update and links: app name, icon, app version (players below it must update), update link and notice, support link, WhatsApp number, how-to-join video, removed-account link, register / promo help links, app site, share base URL, chat on/off.
  - Referral target and reward, withdraw minimums (first and next), moderator limits (entry, prize, slots, active matches).
  - Contacts list (WhatsApp, call, Telegram, Instagram, YouTube, Facebook, email, other).
  - Withdraw methods: add, edit, show / hide, delete (`app_settings/payment_methods`; both `enabled` and `active` are written).
  - Auto-reply: message + chosen players. It is ON only when there is a message and at least one player.
- **Notifications**: post, edit, delete notices (`notifications`). The push message (FCM) comes in Phase F.
- **App intro**: 6 screens (picture from the phone gallery, title, one line), on/off, "New players only" or "Everyone, once", "Show again to everyone".
- **Activity log**: tab "Admin log" (last 200 admin actions) and tab "Player activity" (time in the app, last 7 days).
- **Gift codes**: read-only list with totals (active, claimed).

## Removed on purpose
Min deposit, auto-pay, UPI QR, deposit report (Add Money is removed).

## Assumptions
- The web "payment methods" were deposit methods (UPI). In the Android apps the same node is used as the list of WITHDRAW methods (name + on/off). Methods made by the old web admin show up too; hide or delete them as you like.
- The player app does not yet use the intro on/off and audience flags, the extra contacts, or the extra links. That is Phase D.

## Still to do in Phase C
- **C2:** Offers (create / edit / repeat / toggle, `rev`, `verify` + `words`, proof review), Promotions (approve / reject, prices).
- **C3:** Theme / Font / Group stores, Backup / restore, user tools (create user, remove user, ghost users, remove photo, reset mail, exemptions, device blocks), moderator management, wallpapers.

## Build
Same steps as before: unzip `IndxffAndroid_phase6c1.zip` in Termux, `git add .`, `git commit -m "phase 6c1"`, `git push`, then GitHub > Actions.

## Update 6c1b: build-error fixes put back into the project
- `HomeScreens.kt`: added `import androidx.compose.foundation.ExperimentalFoundationApi` and one `@OptIn(ExperimentalFoundationApi::class)` on `BannerSlider` (it uses `HorizontalPager`).
- `AuthScreens.kt`: added the import and ONE `@OptIn(ExperimentalFoundationApi::class)` on `IntroScreen` (it uses `HorizontalPager`). No duplicate annotation.
- `ChatScreens.kt` already had its single `@OptIn`.
- No duplicate imports in any Kotlin file (checked all files).
- NOT verified by a build: this workspace has no Android SDK and cannot reach Google Maven, so Gradle could not run here. The GitHub Actions build is the real test.
