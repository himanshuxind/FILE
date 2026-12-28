package com.gushu.nativeapp.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AuthSession(val userId: String, val email: String)

class SupabaseAuthRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs by lazy {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            "gushux_secure_session",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    suspend fun signIn(email: String, password: String): AuthSession =
        authenticate("token?grant_type=password", email, password)

    suspend fun signUp(email: String, password: String): AuthSession =
        authenticate("signup", email, password)

    private suspend fun authenticate(path: String, email: String, password: String): AuthSession =
        withContext(Dispatchers.IO) {
            require(SupabaseConfig.isConfigured) { "Supabase configuration is incomplete." }
            require(email.contains("@")) { "Enter your email address. Username sign-in needs a secure server resolver and is not enabled in this native build yet." }
            require(password.length >= 6) { "Password must contain at least 6 characters." }

            val connection = (URL("${SupabaseConfig.SUPABASE_URL}/auth/v1/$path").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 20000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY)
            }
            try {
                val body = JSONObject().put("email", email.trim()).put("password", password)
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = if (response.isBlank()) JSONObject() else JSONObject(response)
                if (status !in 200..299) {
                    val message = json.optString("msg").ifBlank {
                        json.optString("message").ifBlank { json.optString("error_description", "Authentication failed ($status).") }
                    }
                    throw IllegalStateException(message)
                }
                val accessToken = json.optString("access_token")
                val refreshToken = json.optString("refresh_token")
                val user = json.optJSONObject("user") ?: json
                val userId = user.optString("id")
                val resolvedEmail = user.optString("email", email.trim())
                if (accessToken.isBlank() || userId.isBlank()) {
                    throw IllegalStateException("Account created. Check your email for confirmation, then sign in.")
                }
                prefs.edit()
                    .putString("access_token", accessToken)
                    .putString("refresh_token", refreshToken)
                    .putString("user_id", userId)
                    .putString("email", resolvedEmail)
                    .apply()
                AuthSession(userId, resolvedEmail)
            } finally {
                connection.disconnect()
            }
        }

    fun currentSession(): AuthSession? {
        val id = prefs.getString("user_id", null) ?: return null
        val email = prefs.getString("email", null) ?: return null
        val token = prefs.getString("access_token", null) ?: return null
        return if (token.isNotBlank()) AuthSession(id, email) else null
    }

    fun accessToken(): String? = prefs.getString("access_token", null)

    fun signOut() {
        prefs.edit().clear().apply()
    }
}
