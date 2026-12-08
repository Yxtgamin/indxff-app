# Phase 6B (Phase B of the master prompt): Admin app, Tournaments

Admin menu > **Tournaments** (5 tabs) and **Banners**.

## Matches tab
- **+ Create Match**: title, category, map, Solo/Duo/Squad, date and time (phone pickers), entry fee, total prize, per kill, slots, room id and password (optional), rules. Saved exactly like the web (`matches/{key}`: title, entry, total_prize, per_kill, time, timestamp, map, total, joined, status, gameModeName, categoryId, categoryName, type, room_id, room_pass, rules).
- **Edit**: only for Active matches. If players already joined, the entry fee is locked and slots cannot go below joined players.
- **Repeat**: copies a match. Same time moved forward by whole days until it is in the future. Room id and password are cleared.
- **Room**: set room id and password.
- **Moderator**: give the match to a moderator or owner (or take it back).
- **Players**: list of joined players (game name, game UID, email). **Remove** needs a reason, refunds the entry fee, lowers the joined count and sends the player a personal notice.
- **Cancel** / **Delete**: refund the entry fee to every player first, then cancel or delete.

## Results tab (prize distribution)
- Shows open matches. **Declare Result**: for every player enter Rank (optional), Kills and Win prize. Total = kills x per kill + win prize.
- **Safe against paying twice:**
  1. A match already `Finished` is refused.
  2. Each player's prize is paid once (marker `matches/{key}/prize_paid/{uid}`). If a player has several rows (Duo/Squad) the amounts are added and paid once.
  3. If the app stops in the middle, open the same match and press again: only the unpaid players are paid.
- Credits `users/{uid}/winning`, writes a `Match Winnings` transaction for each player, saves `results` (name, ign, uid, rank, kill, kills, win, prize) and sets `status = Finished`.
- Refunds use the same idea (`matches/{key}/refund_done/{uid}`, flag `refunded`).

## Categories, Banners, Rules tabs
- Categories: name + image URL (saved as `name`, `img`), delete.
- Banners: image URL, link, title (saved as `img`, `link`, `title`). Same as the web (it also used URLs, no upload).
- Rules: Home page rules (`home_rules`), page rules (`app_settings/page_rules/...`), and each category's rules (`categories/{key}/rules`). Add, edit, delete.
  The "Add Money" page rule was left out because Add Money is removed.

## Also fixed in the shared code
- The player app now reads rules saved as a list (it used to show `[text]` with brackets).
- The player app now reads results saved by the web admin (`kill`, `win`).

## Assumptions
- Every admin action is written to `admin_log`.
- Entry fee refunds go to Main Balance (`deposit`), like the web admin.
- Wallpaper tools of the web admin (saveWall / useWall) are not in this step. They come in Phase C.

## Build
Same steps as README_PHASE6A.md (Termux: `git add -A`, `git commit -m "phase 6b"`, `git push`, then GitHub > Actions > download `apks`).
