package com.gushu.nativeapp.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AuthSession(val userId: String, val email: String)

class SupabaseAuthRepository(context: Context) {
    private val appContext = context.applicationContext
    private val refreshMutex = Mutex()
    private val prefs by lazy {
        val masterKey = MasterKey.Builder(appContext).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(appContext, "gushux_secure_session", masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
    }

    suspend fun signIn(email: String, password: String): AuthSession = authenticate("token?grant_type=password", email, password)
    suspend fun signUp(email: String, password: String): AuthSession = authenticate("signup", email, password)

    private suspend fun authenticate(path: String, email: String, password: String): AuthSession = withContext(Dispatchers.IO) {
        require(SupabaseConfig.isConfigured) { "Supabase configuration is incomplete." }
        require(email.contains("@")) { "Enter your email address. Username sign-in needs a secure server resolver and is not enabled yet." }
        require(password.length >= 6) { "Password must contain at least 6 characters." }
        val json = authRequest(path, JSONObject().put("email", email.trim()).put("password", password))
        val user = json.optJSONObject("user") ?: json
        val access = json.optString("access_token")
        val refresh = json.optString("refresh_token")
        val id = user.optString("id")
        val resolvedEmail = user.optString("email", email.trim())
        if (access.isBlank() || refresh.isBlank() || id.isBlank()) throw IllegalStateException("Account created. Confirm your email, then sign in.")
        saveSession(access, refresh, id, resolvedEmail, json.optLong("expires_in", 3600))
        AuthSession(id, resolvedEmail)
    }

    suspend fun freshAccessToken(): String = refreshMutex.withLock {
        val access = prefs.getString("access_token", null) ?: error("Sign in required.")
        val expiry = prefs.getLong("expires_at", 0L)
        if (System.currentTimeMillis() < expiry - 60_000L) return@withLock access
        val refresh = prefs.getString("refresh_token", null) ?: run { signOut(); error("Session expired. Sign in again.") }
        try {
            val json = withContext(Dispatchers.IO) {
                authRequest("token?grant_type=refresh_token", JSONObject().put("refresh_token", refresh))
            }
            val nextAccess = json.optString("access_token")
            val nextRefresh = json.optString("refresh_token", refresh)
            if (nextAccess.isBlank()) error("Session refresh returned no access token.")
            saveSession(nextAccess, nextRefresh, prefs.getString("user_id", "").orEmpty(),
                prefs.getString("email", "").orEmpty(), json.optLong("expires_in", 3600))
            nextAccess
        } catch (t: Throwable) {
            if (t.message.orEmpty().contains("invalid", true) || t.message.orEmpty().contains("refresh token", true)) signOut()
            throw t
        }
    }

    private fun saveSession(access: String, refresh: String, id: String, email: String, expiresIn: Long) {
        prefs.edit().putString("access_token", access).putString("refresh_token", refresh)
            .putString("user_id", id).putString("email", email)
            .putLong("expires_at", System.currentTimeMillis() + expiresIn.coerceAtLeast(60) * 1000L).apply()
    }

    private fun authRequest(path: String, body: JSONObject): JSONObject {
        val conn = (URL("${SupabaseConfig.SUPABASE_URL}/auth/v1/$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 15000; readTimeout = 20000; doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY)
        }
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
            if (status !in 200..299) throw IllegalStateException(
                json.optString("msg").ifBlank { json.optString("message").ifBlank { json.optString("error_description", "Authentication failed ($status).") } })
            return json
        } finally { conn.disconnect() }
    }

    fun currentSession(): AuthSession? {
        val id = prefs.getString("user_id", null) ?: return null
        val email = prefs.getString("email", null) ?: return null
        return if (!prefs.getString("access_token", null).isNullOrBlank()) AuthSession(id, email) else null
    }
    fun signOut() { prefs.edit().clear().apply() }
}
