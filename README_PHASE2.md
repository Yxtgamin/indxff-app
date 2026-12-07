# Phase 2 - user app: auth, onboarding, home, tournaments, wallet, gift card

Replaces the Phase 1 project (extract over it, or use this zip as the new base).

## What works
- Login, register (name, phone, email, password), email verification (check / resend / sign out), forgot password.
- Stage order: maintenance > forced update > login > verify email > language > intro slides > banned > app.
- Home: banner slider (auto-scroll), categories, Daily Tasks card (placeholder screen until Phase 4).
- Tournaments: Play / Result tabs per category, match detail, join dialog (Solo 1, Duo 2, Squad 4 players),
  room id/password only for joined players, joined players list, leaderboard from `results`.
- My Matches: Upcoming, Live, Completed, Won, Lost.
- Wallet: Main Balance + Winning, history (green credit / red debit), withdraw (winning only, min/max/methods from app_settings).
- Gift card: create (deposit first, then winning, split stored), claim (atomic, not your own code), cancel + refund,
  My Codes (only your own codes).
- Light/dark toggle, language chooser (6 languages), side drawer, bottom bar with centre Wallet button.
- Add Money / deposit gateway removed completely.

## Money safety switch
`useCloudFunctions=true|false` in gradle.properties. false = device transactions (works without Functions).
true needs the Phase 6 functions: joinMatch, requestWithdraw, giftCreate, giftClaim, giftCancel.

## Firebase field names used (from your HTML)
matches: id, title, entry, total_prize, per_kill, time, timestamp, map, total, joined, status, gameModeName,
categoryId, type, room_id, room_pass, rules, results. match_participants/{match}/{push}: ign, uid, joinedBy.
transactions/{uid}/{push}: type, method, amount, status, date. app_settings: maintenance{on,message}, app_version,
app_update_notice, app_update_link, payment_methods. Others tolerate several spellings.

## Assumptions / please check
- Withdraw requests are saved as a `Withdraw` transaction with status `Pending` (+ account). If your admin reads a
  different node, tell me the path and I adjust it in Phase 5.
- `results` rows are read as {uid or key, ign/name, rank, kills, prize}; Won = a row with your uid and prize > 0.
- UI text is English for now; Bengali/Hindi/etc. strings come with the strings pass in Phase 3.
- Not compiled here (no Android SDK in my sandbox).
