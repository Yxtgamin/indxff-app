# Phase 3A - HTML-style design + Google login + Profile

## Design now follows user.html
- Header: logo + "INDxFF", theme moon, balance pill (blue border), bell, round avatar (opens the side menu from the RIGHT).
- Bottom bar (64dp): Play, Chat, round gradient centre button, Offer, Profile. The centre button was "Add Money" in the HTML;
  Add Money is removed, so it opens the Wallet.
- Home: 200dp banner with segmented progress, blue-bar section title, 16:11 category cards with dark gradient, Rules & Conditions box.
- Match card: image + title + time, 3x2 stat boxes (TOTAL PRIZE, PER KILL, ENTRY FEE, TYPE, GAME MODE, MAP), progress bar,
  Joined/Available, Join / View Joined, Prize List + ROOM ID buttons, live countdown, leaderboard on finished matches.
- Colours, 18dp rounded cards, shadows, blue gradient buttons, light/dark colours copied from the CSS variables.
- Still to match exactly (needs your approval later): themed animated backgrounds, fonts from the store (Phase 3B).

## Google login (new)
1. Firebase Console > Authentication > Sign-in method > Google > Enable.
2. Firebase Console > Project settings > your Android app > add the SHA-1 (and SHA-256) fingerprint.
   Debug SHA-1: run `./gradlew :app-user:signingReport` (or Android Studio > Gradle > signingReport).
3. Download google-services.json again and replace it in app-user/ (it now contains the web client id).
4. Build. The button "Continue with Google" is on the login/register screen. Google users skip email verification.
If the same email already has an email+password account, Firebase links both to the same account.
Open item: Google users have no phone number yet (the HTML asks for one at register). Say if you want a
"complete your profile" screen that asks for the phone after Google login.

## Not built yet (coming in the next steps)
Chat, Offer, Notifications (bell), Daily Tasks screens show a placeholder. Next: 3B offers + notifications + refer & earn +
promotions + settings/contact; 3C chat + groups; 3D theme/font/group stores.
