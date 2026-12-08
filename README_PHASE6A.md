# Phase 6A (Phase A of the master prompt): fixes

## What changed
1. Bottom bar: round centre button is now drawn above the bar (56 dp, raised about 10 dp, white ring). Nothing is cut off. It respects the phone navigation bar.
2. Edit Profile (Profile tab: tap the top card, or side menu > Edit Profile): photo from gallery (centre square crop, 256 px JPEG, under about 60 000 characters, saved to users/{uid}/profile_pic as data:image/jpeg;base64,...), name (2 to 30 letters), phone (Indian rules, same as the web), email read only. Phone is saved as +91xxxxxxxxxx and phone_index/{number} = uid (same as the web).
3. Google users without a phone get a one-time "Complete your profile" screen.
4. Profile card shows name, email and phone. If the name is missing it shows the part of the email before @.
5. Google login: "Sign in with Google" button flow (Credential Manager). If it says "no credentials", the older Google window opens automatically. Clear Bengali + English errors.
6. First screen: logo, big white "Continue with Google" button (official G), "or", "Register with email", "Login with email".
7. Admin app login: password only. Behind the scenes the email is ADMIN_LOGIN_EMAIL from gradle.properties (default admin@indxff.app). Role must be owner. After 5 wrong tries the button locks for 30 seconds. New menu item "Change password".

## Google login: exact steps (SHA-1)
The fixed debug key is in `ci/ci-debug.store`. You need its SHA-1 in Firebase.
1. In Termux, in the project folder, type:
   `keytool -list -v -keystore ci/ci-debug.store -storepass android -alias androiddebugkey`
   (If Termux has no keytool: `pkg install openjdk-17` first.)
2. Copy the line that starts with `SHA1:`.
3. Open Firebase Console > your project `ind-tournament-bb712` > the gear icon > Project settings > scroll to "Your apps" > the Android app `com.indxff.user` > "Add fingerprint" > paste the SHA-1 > Save.
4. Firebase Console > Authentication > Sign-in method > Google must be Enabled.
5. Project settings again > on the same Android app tap "google-services.json" download. Replace `app-user/google-services.json` with the new file. Open it: it must contain `"client_type": 3`. If not, step 3 or 4 was missed.
6. Push to GitHub and build again (steps below).
7. On the phone: Settings > Accounts > add a Google account.
If the SHA-1 is wrong the app now says "Google login is not ready. ..." (error code 10 in the older window).

## Admin app: first setup (once)
1. Firebase Console > Authentication > Users > "Add user".
2. Email: `admin@indxff.app`  Password: `Indxff@Admin2026`  > Add user.
3. Copy the new user's UID (User UID column).
4. Firebase Console > Realtime Database > Data. Open `users`. Add a child named with that UID. Inside add `role` = `owner` and `username` = `Admin`.
5. Install the admin APK, type the password only. After login open the menu > "Change password" and set your own password. Do it now.
6. If you want another email, change ADMIN_LOGIN_EMAIL in gradle.properties and create the user with that email.
Do not use `app_settings/admin_pin` any more. Delete it from the database: anyone could read it.

## Build from the phone (Termux + GitHub)
1. Unzip the project in Termux (`unzip IndxffAndroid_phase6a.zip`) and `cd IndxffAndroid`.
2. Put your files back if they are not in the zip: `core/src/main/res/drawable-nodpi/app_logo.png`, `app-user/google-services.json`, `app-admin/google-services.json`.
3. Type: `git add -A`
4. Type: `git commit -m "phase 6a"`
5. Type: `git push`
6. Open github.com > your repository > Actions > "Build Android APKs" (it starts by itself; or tap Run workflow).
7. When it is green, open the run > Artifacts > download `apks`. Install the two APKs.
