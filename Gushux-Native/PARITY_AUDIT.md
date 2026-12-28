# Gushux Web-to-Native Parity Audit

Source: pry-himanshu/Gushux, main branch tree inspected 2026-12-28.
Target: himanshuxind/FILE. Existing target files are preserved.

## Source surface inventory

### Routes
- Landing / entry
- Authentication
- Forgot password
- Reset password
- Authenticated application shell
- Conversation list / app index
- Conversation detail
- Settings
- Hidden chats
- Admin
- Birthday / celebration experience (embedded in the existing application flow)

### Major UI components
- Activity indicator, avatar, verified badge, logo
- Chat header and chat settings panel
- Conversation list
- Message bubble, message info dialog, date separator, typing indicator
- Composer, camera capture, voice recorder
- PIN dialog, secret-code dialog
- Private notes drawer, profile view, user search
- Theme toggle, premium dropdown menu, mystery countdown
- UI primitives including dialogs, drawers, menus, tabs, calendar, inputs, switches, etc.

### Domain/service modules
- Authentication and profiles
- Conversations and conversation settings
- Messages, deletion, reactions, drafts
- Presence and remote-viewing presence
- Privacy and hidden chats
- Private notes
- Scheduling
- Notifications and push registration
- Local chat cache and message outbox
- Screenshot handling and realtime utilities
- Admin functions

### Backend assets
- Supabase migrations for chat schema, realtime, message stability, disappearing messages, scheduled messages, push delivery, session presence, conversation creation/locking and related policies.
- Edge functions: send-push and purge-disappearing-messages.
- Existing Supabase project configuration and generated database types.

## Native parity checklist

### Foundation
- [ ] Kotlin/Compose app shell and navigation
- [ ] Design tokens extracted from website CSS (colors, typography, dimensions, shapes)
- [ ] Fonts and image/vector assets migrated
- [ ] Responsive layouts for narrow and large Android screens
- [ ] Light/dark/AMOLED themes and persisted theme preference
- [ ] Accessibility semantics and system back behavior

### Account
- [ ] Sign in / sign up
- [ ] Forgot/reset password
- [ ] Session persistence and secure token storage
- [ ] Profile and verified state
- [ ] Logout and push-token cleanup

### Messaging
- [ ] Conversation list and search
- [ ] Conversation creation and existing shared-lock behavior
- [ ] Message history pagination
- [ ] Text, media, voice messages and camera capture
- [ ] Reply, reactions, message info and deletion
- [ ] Read receipts, unread separator, typing indicator
- [ ] Draft persistence
- [ ] Presence / last seen / remote-viewing presence
- [ ] Private notes
- [ ] Hidden chats and PIN/secret-code protection
- [ ] Disappearing messages and expiry behavior
- [ ] Scheduled messages
- [ ] Push notifications and active-chat suppression
- [ ] Exact message loading, empty, error and retry states

### Native Android capabilities
- [ ] Native media picker/gallery with multi-select
- [ ] Native camera capture and permissions
- [ ] Microphone permission and voice recording
- [ ] Notification channels and deep links
- [ ] Background synchronization
- [ ] Local Room cache for conversations/messages/settings
- [ ] Durable outgoing-message queue with idempotent retries
- [ ] Cached media access offline
- [ ] Offline indicator and reconnect synchronization
- [ ] Secure local storage

### Special experiences
- [ ] Birthday curtain/entrance animation
- [ ] Cake, candles, extinguish interaction, sound and poppers
- [ ] Birthday wish page and navigation back to chat
- [ ] Gift and floating decoration layering
- [ ] Preserve all special copy, timing and animation behavior from source

### Quality gates
- [ ] Feature-by-feature comparison against website
- [ ] Backend contract tests
- [ ] Offline/reconnect tests
- [ ] Android 10 compatibility check
- [ ] Small-screen and large-screen layout checks
- [ ] Build and install debug APK
- [ ] Verify no WebView, Capacitor, or remote website dependency
- [ ] Release signing and release APK only after tests

## Important implementation rule
The checklist is not evidence of completion. Each item must be implemented and tested before being marked complete. No production secrets or service-role keys may be copied into the Android client.
