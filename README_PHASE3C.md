# Phase 3C - Chat and Groups (text)

## Done
- Chat tab (bottom bar) with Players / Groups tabs and search.
- Players: conversation list (last message, time, unread badge), search players by name, one-to-one chat room:
  online / last seen, send text, delete own message (tap it), Mute, Clear chat, Block / Unblock, unread counters,
  read marker. Same Firebase paths as the web app (user_chats, chats/{cid}/messages, chat_blocks, chat_read).
- Groups & channels: create (Group = everyone chats, Channel = only owner/admins post; Public or Private, max 5 per owner),
  discover, join public, request to join private (owner accepts / declines), group chat room, member list,
  make/remove admin, remove member, mute, leave, owner delete (removes everything).
- Chat badge on the Chat tab, online / last seen tracking (users/{uid}/online, lastSeen).
- Profile pictures saved by the web app (data: images) now show in the app.
- FIX: the app now saves the player name as `username` and the photo as `profile_pic` (the web app's field names).

## Needs a database rule (Phase 6 adds it): ".indexOn": ["username", "referralCode"] on /users.

## Not built yet (next: 3C-2)
Photos / files, voice notes, typing indicator, auto-reply, global channels, moderation / reports, group ban,
group edit (name, picture), group requests notifications, push for new messages.
