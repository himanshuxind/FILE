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
    const val SUPABASE_URL = "https://sixmxaxsvtafvrjewitd.supabase.co"
    const val SUPABASE_PUBLISHABLE_KEY = "sb_publishable_bp3AwP-iK3beYY24XiPxwQ_iHET7lDn"

    val isConfigured: Boolean
        get() = SUPABASE_URL.startsWith("https://") &&
            !SUPABASE_URL.contains("sixmxaxsvtafvrjewitd") &&
            SUPABASE_PUBLISHABLE_KEY != "sb_publishable_bp3AwP-iK3beYY24XiPxwQ_iHET7lDn"
}
