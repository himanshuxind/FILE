# Supabase configuration

The native app is intended to use the **same Supabase project and existing database** as the Gushux website.

## Fill the placeholders

Open:

`app/src/main/java/com/gushu/nativeapp/data/SupabaseConfig.kt`

Replace:

- `https://YOUR_PROJECT_REF.supabase.co` with the existing project's Project URL.
- `YOUR_SUPABASE_PUBLISHABLE_OR_ANON_KEY` with the project's publishable key (or legacy anon key).

Do not use the `service_role` key in an Android application. Anything embedded in an APK can be extracted.

No database migration is required just to configure the project. The native client must continue to respect the existing Supabase Row Level Security policies.

## Current implementation status

This file only establishes the configuration seam. Authentication, queries, realtime subscriptions, media storage, push delivery, and offline synchronization still need to be implemented and tested against the existing schema. A configured URL/key does not mean those features are already working.
