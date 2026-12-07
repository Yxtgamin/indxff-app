# Phase 3B - Offers, Notifications, Refer & Earn, Support

## New
- Offers (bottom bar "Offer"): list from app_settings/offers (only live offers), platform colour badge, "Subscribe/Follow/Join Now"
  opens the link, "Submit Screenshot" picks an image, checks the required words on-device (ML Kit), then pays the reward.
  Same locks as the HTML: one reward per offer version (offer_claims), same screenshot never twice (used_utr), proof saved in offer_proofs,
  transaction "Offer Reward". Countdown for offers with an end time. "YOUR PAGE" offers cannot be claimed.
- Notifications (bell): personal (red) + global notifications, red unread badge on the bell.
- Refer & Earn (Profile > Refer & Earn): your code (auto-created if missing), copy/share, progress n/target, claim reward.
  Register screen has an optional "Referral code" field; the friend's +1 counts after the new user verifies the email.
  Target and reward come from app_settings (referral_target, referral_reward; defaults 5 and 20).
- Support rows in Profile: Support (WhatsApp, from whatsapp_number), WhatsApp Channel (support_link), Share App.

## Notes / please check
- Screenshot duplicate check uses SHA-256 of the saved image, the web app used a different hash, so a screenshot used on the
  website is not recognised as a duplicate in the app (and the other way round).
- Offer/referral money is still written from the device (like the HTML). Phase 6 can move it to Cloud Functions.
- The text check needs a clear screenshot with Latin letters (ML Kit Latin model).

## Still to do from the Phase 3 list
Promotions (submit page, preview, status), then Chat + Groups (3C), Theme/Font/Group stores (3D).
