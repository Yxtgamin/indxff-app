# Phase 4 - Daily Tasks (quiz + rewarded ads)

## Player flow (screen "Daily Tasks": drawer, profile, home card)
1. Step 1 Daily Quiz: questions of the day (MCQ, typed, or auto maths), attempts per question, correct / wrong feedback.
2. Step 2 Watch & Earn: ad cards unlock after the quiz is finished. HIGH tier = AdMob Rewarded (full-screen video),
   LOW tier = Rewarded Interstitial (shorter). Intro dialog before every ad, daily limit, cooldown, ads-per-day cap.
   Bonus task ("watch N ads -> bonus") appears as the third card when the admin allows 3 cards.
3. Coins go to Main Balance (transactions "Quiz Reward" / "Ad Reward"), not withdrawable. IST midnight countdown. Today's reward history.
Only onUserEarnedReward of Rewarded / Rewarded Interstitial counts. No banner / native / normal interstitial rewards, no click rewards.

## Two modes (gradle.properties: useCloudFunctions)
- true (production): server picks the quiz and checks answers (getDailyQuiz, submitQuizAnswer), ads use server-side verification:
  the app sends userId + a one-time nonce (ad_nonces/{uid}/{nonce}) to AdMob, Google calls adRewardCallback, the server pays.
  The app never adds coins by itself. These functions come in Phase 6.
- false (testing only): the device checks answers by hash and credits ad rewards itself. NOT safe against cheating.

## Try it before the admin app exists
Firebase Console > Realtime Database: import seed/config.json at node `config`, and seed/quiz_questions.json at node `quiz_questions`.
Edit q5 / q6 answers (marked EDIT THIS ANSWER) later from the admin app. Answers are stored as SHA-256(salt + lowercase answer), never in plain text.
Test mode uses Google's test ad ids (debug builds). Real ids go into local.properties (ADMOB_*). Never tap your own live ads.

## Needs from other phases
Admin screens to edit all numbers, question bank, bulk import, stats, block users (Phase 5); Cloud Functions + database rules (Phase 6).
Players blocked from Daily Tasks: node daily_blocked/{uid} = true. Daily totals for the budget: daily_stats/{date}/coinsPaid, adsWatched.

## Notes
- The ad format per tier is fixed (HIGH = Rewarded, LOW = Rewarded Interstitial); AdMob decides the real ad and its length.
- Consent: Google User Messaging Platform form is shown when required (EEA / UK); ads start after consent allows it.
