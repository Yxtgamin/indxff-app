# FEATURE CHECKLIST (updated after Phase C1)

Source: function and screen names found in update_user.html and update_admin.html, compared with the Android code.
Status: DONE / PARTIAL / MISSING / REMOVED. A line-by-line re-check against the HTML is done again in Phase G.

## Player app
| # | Feature (HTML name) | Status | Note |
|---|---|---|---|
| 1 | Email register / login / verify mail / forgot password (emailRegister, emailLogin, verify*) | DONE | phone rules + phone_index added in Phase A |
| 2 | Google login | DONE (Phase A) | new first screen + fallback; needs SHA-1 in Firebase |
| 3 | Language chooser (langOpen, langChoose) | PARTIAL | chooser works; UI texts still English (Phase D) |
| 4 | Intro slides (introFinish, goToSlide) | DONE | |
| 5 | Maintenance, forced update, banned, temporary ban | DONE | suspended / removed / device-block variants: Phase D |
| 6 | Home banners, categories, rules (openCategory, renderPageRules) | DONE | content pages from app_config/pages: Phase D |
| 7 | Match list, card, join Solo/Duo/Squad, ROOM ID, prize list, leaderboard (openJoinModal, confirmJoin, checkRoomDetails, openMatchResult) | DONE | |
| 8 | My Matches tabs (openJoinedView, switchMyMatchTab) | DONE | |
| 9 | Wallet, history, withdraw (submitWithdraw) | DONE | |
| 10 | Gift cards (giftCreate/Claim/Cancel/Copy/Share) | DONE (Phase C1: fixed to the web data format) | |
| 11 | Offers + proof (renderOffers, loadMyOfferClaims) | DONE | |
| 12 | Notifications (toggleNotification, notifNagCheck) | DONE | push (FCM) in Phase F |
| 13 | Refer & Earn (claimReferralReward, copyReferral) | DONE | |
| 14 | Support, WhatsApp channel, share app (openSupport, openChannel, shareApp) | DONE | extra contacts (renderExtraContacts): MISSING, Phase D |
| 15 | Light / dark (toggleUserTheme) | DONE | |
| 16 | Edit profile: photo, name, phone (openEditProfileModal, saveProfile, pickProfileImage, removeProfilePhoto) | DONE (Phase A) | |
| 17 | Complete profile for Google users (phone) | DONE (Phase A) | |
| 18 | Chat DM text/photo/voice, typing, read, block, mute, report (chat*, voice*, mediaPick) | DONE | auto-reply, reactions, welcome cards: Phase E |
| 19 | Groups and channels (group*) | DONE | group ban screen, global channels: Phase E |
| 20 | Online / last seen (startActivityTracking) | DONE | |
| 21 | Daily Tasks (quiz, ads, bonus) | DONE | server check in Phase F |
| 22 | Theme store + animated themes (themeBuy/Apply/Preview/Remove, showThemesTab) | MISSING | Phase D |
| 23 | Font store (fontBuy/Apply/Remove) | MISSING | Phase D |
| 24 | Group store (groupStore) | MISSING | Phase D |
| 25 | Promotions (promoOpen, promoPick, promoPreview, promoSubmit) | MISSING | Phase D |
| 26 | Moderator panel (modOpen, modTabGo) | MISSING | Phase E |
| 27 | Deep links (navigate, shareLink) | PARTIAL | manifest filter only, Phase D |
| 28 | Delete account / removed notice (showRemovedNotice, suspendedSignOut) | MISSING | Phase D |
| 29 | Device-block screen (closeDeviceBlock) | MISSING | Phase D |
| 30 | Add Money, gateway, UTR, FamGateway (fg*, verifyPayment, requestAutoPayment, selectPayMethod...) | REMOVED | on purpose |

## Admin app
| # | Feature (HTML name) | Status | Note |
|---|---|---|---|
| A1 | Login (HTML used PIN) | DONE (Phase A) | password only + fixed owner email, 30 s lock after 5 wrong tries |
| A2 | Change PIN (openChangePinModal, saveNewPin) | DONE (Phase A) | "Change password" screen |
| A3 | Dashboard | DONE | |
| A4 | Users: search, ban/unban, role, manual balance, clear balance (toggleBan, saveRole, submitManualDeposit, clearSpecificBalance) | DONE | |
| A5 | Users: create user, remove user, ghost users, remove photo, reset mail, exemptions (adminCreateUser, removeUser, deleteGhostUsers, removeUserPhoto, sendResetMail, adminExemptExisting) | MISSING | Phase C |
| A6 | Withdraws (processTx, history) | DONE | |
| A7 | Daily Tasks Manager, AdMob IDs, Remote Config | DONE | replaces old Code Editor |
| A8 | Tournaments: categories, add/edit/duplicate/cancel/delete match, room manager, assign moderator, remove player, results, prize distribution (saveMatch, duplicateMatch, cancelMatch, deleteMatch, openRoomManager, saveRoomDetails, saveAssign, removePlayerFromMatch, openResultModal, distributePrizes, saveCategory...) | DONE (Phase B) | Tournaments menu: Matches, Results, Categories, Rules tabs. Prizes paid once only |
| A9 | Banners (saveBanner) | DONE (Phase B) | image URL + link, same as web |
| A9b | Wallpapers (saveWall, useWall, removeWall) | MISSING | Phase C (look at what the web uses it for) |
| A10 | Offers (saveOffer, editOffer, repeatOffer, toggleOffer, viewOfferProof, proofDone, proofDelete) | MISSING | Phase C |
| A11 | Promotions (approvePromo, rejectPromo, savePromoPrices) | MISSING | Phase C |
| A12 | Notifications (saveNotification, editNotification, deleteNotification) | DONE (Phase C1) | OneSignal push (openPushModal, sendOneSignalPush) replaced by FCM: Phase F |
| A13 | Settings: maintenance, version/update, links, contacts, referral, withdraw minimums, chat on/off, auto-reply, moderator limits, withdraw methods (saveSettings, setMaintenance, saveContacts, saveAutoReply) | DONE (Phase C1) | deposit/UPI/auto-pay settings removed; player app does not yet read the extra contacts and links (Phase D) |
| A14 | Rules pages + app intro (addCategoryRule, introSave...) | DONE (Phase C1) | rules in Tournaments > Rules; intro in menu "App intro" |
| A15 | Theme store, font store, group store admin (storeTabs, uploadFont, gsGrant*, gsPick*) | MISSING | Phase C |
| A16 | Backup / restore (createBackup, restoreBackup, deleteBackup) | MISSING | Phase C |
| A17 | Activity log + player activity (loadActivity, admin_log) | DONE (Phase C1) | |
| A18 | Gift codes list (read-only) | DONE (Phase C1) | moderator management, mod reports: Phase C3 / E |
| A19 | Deposit report, manual deposit, Add Money tools (loadDepositReport, prefillManualDeposit) | REMOVED | Add Money is removed |
| A20 | Old code editor (loadUserCode, saveUserCode, quickPasteCode) | REMOVED | replaced by Remote Config |
