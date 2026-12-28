# Gushux Native Android

Native Kotlin + Jetpack Compose rewrite of Gushux, kept separate from the existing website and existing files in this repository.

## Product requirement
Recreate Gushux screen-for-screen and interaction-for-interaction with native Android UI. No WebView, Capacitor wrapper, or remote website loading.

## Current status — work in progress
- [x] Native Android project and Compose entry point
- [x] Initial native authentication, inbox, conversation and settings screen shells
- [x] Source feature inventory / parity checklist
- [x] GitHub Actions debug-APK build workflow
- [ ] Supabase authentication and secure session persistence
- [ ] Live conversations, message history and Supabase Realtime
- [ ] Actual send/receive, receipts, reactions, replies, deletion and media
- [ ] Room cache, durable offline outbox and media cache
- [ ] Full settings, privacy, profile, hidden chats, notes, scheduling and admin
- [ ] Birthday experience and all original assets/animations
- [ ] Device testing and verified feature parity

**Important:** Current conversation rows are preview data and the form currently navigates locally. This is not a usable chat release and must not be represented as authenticated or connected.

## Build
GitHub Actions workflow: `.github/workflows/gushux-native-android.yml`. It compiles the debug APK and uploads it as an Actions artifact. JDK 17 and Android SDK 35 are used.

## Offline contract
The intended app opens offline. Previously cached conversations and downloaded media remain available. Outgoing messages are stored locally and retried after reconnect. Remote content never downloaded to the device cannot be shown offline.

## Security
Only the Supabase URL and publishable/anon key may be included in the client configuration. Never include a Supabase service-role key or any server secret in an APK.
