# Supabase configuration

The native app uses the same Supabase project and database as the Gushux website.

## Client configuration

The existing project URL and Supabase publishable key are configured in:

`app/src/main/java/com/gushu/nativeapp/data/SupabaseConfig.kt`

The publishable key is intended for client applications. All database access must still be protected by correct Row Level Security (RLS) policies. Never place a `service_role` key or any server secret in the APK.

## Implemented in this stage

- Native email/password sign-in calls Supabase Auth.
- Native email/password sign-up calls Supabase Auth.
- Access and refresh tokens are stored using AndroidX encrypted shared preferences.
- Network calls run off the main thread.
- Username-based sign-in is not implemented: the website resolves usernames to emails through a server-only admin function. The Android client must not reproduce that privileged lookup with an embedded secret.
- If email confirmation is enabled in the Supabase project, a newly registered user must confirm their email and then sign in.

## Still pending

Live conversation queries, message history and sending, realtime subscriptions, refresh-token rotation, sign-out/revocation, media storage, push delivery, and offline synchronization are not yet connected. A successful authentication request does not mean chat features are complete.
