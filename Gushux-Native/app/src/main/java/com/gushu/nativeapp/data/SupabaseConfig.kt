package com.gushu.nativeapp.data

/**
 * Fill these two values with the same Supabase project used by the Gushux website.
 *
 * SUPABASE_URL: https://YOUR_PROJECT_REF.supabase.co
 * SUPABASE_PUBLISHABLE_KEY: the project's publishable/anon key.
 *
 * Never put a service_role key in an Android app. APK contents can be inspected.
 */
object SupabaseConfig {
    const val SUPABASE_URL = "https://YOUR_PROJECT_REF.supabase.co"
    const val SUPABASE_PUBLISHABLE_KEY = "YOUR_SUPABASE_PUBLISHABLE_OR_ANON_KEY"

    val isConfigured: Boolean
        get() = SUPABASE_URL.startsWith("https://") &&
            !SUPABASE_URL.contains("YOUR_PROJECT_REF") &&
            SUPABASE_PUBLISHABLE_KEY != "YOUR_SUPABASE_PUBLISHABLE_OR_ANON_KEY"
}
