package com.gushu.nativeapp.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.util.UUID

/**
 * REST data layer for the native client. It uses only the public publishable key
 * and the signed-in user's JWT; database RLS remains the authorization boundary.
 */
class NativeChatRepository(context: Context) {
    private val app = context.applicationContext
    private val auth = SupabaseAuthRepository(app)
    private val cache = GushuxLocalStore(app)

    private fun request(path: String, method: String = "GET", body: JSONObject? = null): Pair<Int, String> {
        val token = auth.accessToken() ?: error("Your session has expired. Sign in again.")
        val conn = (URL("${SupabaseConfig.SUPABASE_URL}/rest/v1/$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12000
            readTimeout = 20000
            setRequestProperty("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Prefer", "return=representation")
            }
        }
        try {
            if (body != null) conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            return status to (stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } finally { conn.disconnect() }
    }


    data class ConversationSummary(
        val id: String, val title: String, val avatarUrl: String?,
        val lastMessage: String?, val lastMessageAt: Long?, val unread: Int, val hidden: Boolean
    )

    /** The website's authenticated RPC applies participant visibility and per-user settings. */
    suspend fun loadConversations(): List<ConversationSummary> = withContext(Dispatchers.IO) {
        val account = auth.currentSession()?.userId ?: error("Sign in required.")
        val (status, raw) = request("rpc/list_my_conversations", "POST", JSONObject())
        if (status !in 200..299) error("Could not load conversations ($status): ${errorText(raw)}")
        val rows = JSONArray(raw)
        val result = ArrayList<ConversationSummary>(rows.length())
        for (i in 0 until rows.length()) {
            val row = rows.getJSONObject(i)
            val other = row.optJSONObject("other")
            val last = row.optJSONObject("last")
            val title = other?.optString("display_name").orEmpty()
                .ifBlank { other?.optString("username").orEmpty() }
                .ifBlank { "Conversation" }
            val lastAt = row.optString("last_message_at").takeUnless { it.isBlank() || it == "null" }
                ?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
            val item = ConversationSummary(
                row.getString("id"), title,
                other?.optString("avatar_url")?.takeUnless { it.isBlank() || it == "null" },
                last?.optString("content")?.takeUnless { it.isBlank() || it == "null" }
                    ?: last?.optString("message_type")?.takeUnless { it == "text" || it == "null" }?.let { "Sent a $it" },
                lastAt, row.optInt("unread", 0), row.optBoolean("hidden", false)
            )
            cache.saveConversation(account, item.id, item.title, item.avatarUrl, item.lastMessage, item.lastMessageAt, item.unread, item.hidden)
            result += item
        }
        result
    }

    fun cachedConversations(): List<ConversationSummary> {
        val account = auth.currentSession()?.userId ?: return emptyList()
        return cache.conversations(account).map { ConversationSummary(it.id, it.title, it.avatarUrl, it.lastMessage, it.lastMessageAt, it.unread, it.hidden) }
    }

    /** Loads one server page only when explicitly requested; all returned rows are persisted. */
    suspend fun loadLatestMessages(conversationId: String, pageSize: Int = 100): List<NativeMessage> =
        withContext(Dispatchers.IO) {
            require(pageSize in 1..300)
            val account = auth.currentSession()?.userId ?: error("Sign in required.")
            val q = "messages?select=id,conversation_id,sender_id,content,created_at,reply_to,deleted_for_all,deleted_for_everyone_at,expires_at" +
                "&conversation_id=eq.${enc(conversationId)}&deleted_for_all=eq.false&deleted_for_everyone_at=is.null" +
                "&or=(expires_at.is.null,expires_at.gt.${enc(Instant.now().toString())})" +
                "&order=created_at.desc,id.desc&limit=$pageSize"
            val (status, raw) = request(q)
            if (status !in 200..299) error("Could not load messages ($status): ${errorText(raw)}")
            val rows = JSONArray(raw)
            val parsed = ArrayList<NativeMessage>(rows.length())
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                val created = runCatching { Instant.parse(row.getString("created_at")).toEpochMilli() }.getOrDefault(0L)
                parsed += NativeMessage(
                    row.getString("id"), row.getString("conversation_id"), row.getString("sender_id"),
                    row.optString("content").takeUnless { it == "null" }, created, "sent",
                    row.optString("reply_to").takeUnless { it == "null" }, false
                )
            }
            parsed.reverse()
            parsed.forEach { cache.upsertMessage(account, it) }
            parsed.lastOrNull()?.let { cache.saveSyncCursor(account, conversationId, Instant.ofEpochMilli(it.createdAt).toString(), it.id) }
            parsed
        }

    /** Optimistic send: persist message + outbox first, then attempt network delivery. */
    suspend fun sendText(conversationId: String, text: String): NativeMessage =
        withContext(Dispatchers.IO) {
            val clean = text.trim()
            require(clean.isNotEmpty()) { "Message cannot be empty." }
            val account = auth.currentSession()?.userId ?: error("Sign in required.")
            val message = NativeMessage(
                UUID.randomUUID().toString(), conversationId, account, clean,
                System.currentTimeMillis(), "sending"
            )
            cache.insertOptimistic(account, message)
            // Return immediately after durable local insert. The caller schedules flushOutbox()
            // separately so the composer never waits for a network round trip.
            message
        }

    /** Retries queued rows; transient errors remain queued for a later retry. */
    suspend fun flushOutbox(): Int = withContext(Dispatchers.IO) {
        val account = auth.currentSession()?.userId ?: return@withContext 0
        var delivered = 0
        for (pending in cache.pendingMessages(account)) {
            try {
                deliverOne(account, pending)
                delivered++
            } catch (_: Throwable) {
                cache.markFailedAttempt(account, pending.id, "Delivery pending; will retry when connected.")
                break
            }
        }
        delivered
    }

    private fun deliverOne(account: String, pending: PendingTextMessage) {
        val body = JSONObject()
            .put("id", pending.id)
            .put("conversation_id", pending.conversationId)
            .put("sender_id", account)
            .put("content", pending.body)
            .put("message_type", "text")
        val (status, raw) = request("messages?on_conflict=id", "POST", body)
        if (status in 200..299) {
            cache.markSent(account, pending.id)
            return
        }
        // Idempotency: a previous request may have reached the server even if its
        // response was lost. Confirm the exact message ID before deciding to retry.
        if (status == 409 || raw.contains("23505") || raw.contains("duplicate key", true)) {
            val (checkStatus, existing) = request(
                "messages?select=id& id=eq.${enc(pending.id)}&sender_id=eq.${enc(account)}&limit=1".replace(" ", "")
            )
            if (checkStatus in 200..299 && runCatching { JSONArray(existing).length() > 0 }.getOrDefault(false)) {
                cache.markSent(account, pending.id)
                return
            }
        }
        error("Message delivery pending ($status): ${errorText(raw)}")
    }

    fun cachedMessages(conversationId: String): List<NativeMessage> {
        val account = auth.currentSession()?.userId ?: return emptyList()
        return cache.messages(account, conversationId)
    }

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")
    private fun errorText(raw: String): String = runCatching {
        val json = JSONObject(raw)
        json.optString("message").ifBlank { json.optString("hint") }
    }.getOrDefault("").take(180)
}
