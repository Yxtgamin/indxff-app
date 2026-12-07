# Phase 3C-2 - Chat media, typing, reports, group edit

## Added
- Photos in direct chats and groups: pick, preview, send (compressed to the web app's size limits, same chat_media format,
  photos from the web app show in the app and the other way round). Tap a photo to enlarge.
- Voice notes: tap the mic, speak (max 60 s), tap send or cancel. Play / pause inside the chat (Media3).
  Uses the microphone permission (asked on first use).
- "typing..." indicator and read ticks (✓ sent, ✓✓ seen) in direct chats.
- Long-press a message: Copy, Delete (own, or any message if you are group owner/admin), Report (others) -> mod_reports.
- Group owner can edit name, description and Public/Private.
- Group welcome cards from the web app are shown as small centered text.

## Still not built (planned)
Auto-reply, global channels, moderator panel (match panel / result proofs), group ban screen, message reactions,
push notifications for new messages (needs Cloud Functions + FCM, Phase 6), theme/font/group stores (3D), Promotions.

## Notes
- Voice notes recorded on Android are AAC (m4a). Voice notes from the web app are webm/opus; Android's player plays both.
- Media is stored inside the database like the web app (chat_media). Large media makes the database grow; the admin
  "backup" and "clean-up" tools in Phase 5 should include chat_media.
