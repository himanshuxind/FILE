package com.gushu.nativeapp.data

/**
 * Supabase project URL and publishable key. The publishable key is designed
 * for client apps; database access must still be protected by correct RLS policies.
 * Never place a service_role or secret key in this APK.
 */
object SupabaseConfig {
    const val SUPABASE_URL = "https://sixmxaxsvtafvrjewitd.supabase.co"
    const val SUPABASE_PUBLISHABLE_KEY = "sb_publishable_bp3AwP-iK3beYY24XiPxwQ_iHET7lDn"

    val isConfigured: Boolean
        get() = SUPABASE_URL.startsWith("https://") &&
            !SUPABASE_URL.contains("YOUR_PROJECT_REF") &&
            !SUPABASE_PUBLISHABLE_KEY.contains("YOUR_SUPABASE")
}
