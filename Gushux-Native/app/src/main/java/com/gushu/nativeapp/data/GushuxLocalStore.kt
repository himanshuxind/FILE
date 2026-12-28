package com.gushu.nativeapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class NativeMessage(
    val id: String, val conversationId: String, val senderId: String,
    val body: String?, val createdAt: Long, val deliveryState: String,
    val replyToId: String? = null, val deleted: Boolean = false, val seenAt: String? = null
)

data class PendingTextMessage(
    val id: String, val conversationId: String, val body: String,
    val createdAt: Long, val attempts: Int
)

/** Account-scoped persistent cache and transactional text-message outbox. */
class GushuxLocalStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE conversations (
            id TEXT PRIMARY KEY NOT NULL, account_id TEXT NOT NULL DEFAULT '',
            title TEXT NOT NULL, avatar_url TEXT, last_message TEXT, last_message_at INTEGER,
            unread_count INTEGER NOT NULL DEFAULT 0, is_hidden INTEGER NOT NULL DEFAULT 0,
            updated_at INTEGER NOT NULL)""")
        db.execSQL("""CREATE TABLE messages (
            id TEXT PRIMARY KEY NOT NULL, account_id TEXT NOT NULL DEFAULT '',
            conversation_id TEXT NOT NULL, sender_id TEXT NOT NULL, body TEXT,
            kind TEXT NOT NULL DEFAULT 'text', media_uri TEXT, created_at INTEGER NOT NULL,
            delivery_state TEXT NOT NULL DEFAULT 'sent', reply_to_id TEXT, seen_at TEXT,
            is_deleted INTEGER NOT NULL DEFAULT 0,
            FOREIGN KEY(conversation_id) REFERENCES conversations(id) ON DELETE CASCADE)""")
        db.execSQL("CREATE INDEX idx_messages_conversation_time ON messages(account_id, conversation_id, created_at, id)")
        db.execSQL("""CREATE TABLE drafts (
            conversation_id TEXT PRIMARY KEY NOT NULL, body TEXT NOT NULL, updated_at INTEGER NOT NULL)""")
        db.execSQL("""CREATE TABLE outbox (
            local_id TEXT PRIMARY KEY NOT NULL, account_id TEXT NOT NULL DEFAULT '',
            conversation_id TEXT NOT NULL, body TEXT, kind TEXT NOT NULL DEFAULT 'text',
            media_uri TEXT, created_at INTEGER NOT NULL, attempt_count INTEGER NOT NULL DEFAULT 0,
            last_error TEXT)""")
        db.execSQL("CREATE INDEX idx_outbox_created ON outbox(account_id, created_at ASC)")
        db.execSQL("""CREATE TABLE cached_files (
            uri TEXT PRIMARY KEY NOT NULL, mime_type TEXT, display_name TEXT,
            cached_path TEXT, downloaded_at INTEGER NOT NULL)""")
        db.execSQL("""CREATE TABLE sync_state (
            account_id TEXT NOT NULL, conversation_id TEXT NOT NULL,
            last_created_at TEXT, last_message_id TEXT, updated_at INTEGER NOT NULL,
            PRIMARY KEY(account_id, conversation_id))""")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("""CREATE TABLE IF NOT EXISTS cached_files (
            uri TEXT PRIMARY KEY NOT NULL, mime_type TEXT, display_name TEXT,
            cached_path TEXT, downloaded_at INTEGER NOT NULL)""")
        if (oldVersion < 4) db.execSQL("ALTER TABLE messages ADD COLUMN seen_at TEXT")
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE conversations ADD COLUMN account_id TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE messages ADD COLUMN account_id TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE outbox ADD COLUMN account_id TEXT NOT NULL DEFAULT ''")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_messages_conversation_time ON messages(account_id, conversation_id, created_at, id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_outbox_created ON outbox(account_id, created_at ASC)")
            db.execSQL("""CREATE TABLE IF NOT EXISTS sync_state (
                account_id TEXT NOT NULL, conversation_id TEXT NOT NULL,
                last_created_at TEXT, last_message_id TEXT, updated_at INTEGER NOT NULL,
                PRIMARY KEY(account_id, conversation_id))""")
        }
    }


    fun saveConversation(accountId: String, id: String, title: String, avatarUrl: String?, lastMessage: String?, lastMessageAt: Long?, unread: Int, hidden: Boolean) {
        writableDatabase.insertWithOnConflict("conversations", null, ContentValues().apply {
            put("id", id); put("account_id", accountId); put("title", title)
            put("avatar_url", avatarUrl); put("last_message", lastMessage)
            if (lastMessageAt == null) putNull("last_message_at") else put("last_message_at", lastMessageAt)
            put("unread_count", unread); put("is_hidden", if (hidden) 1 else 0)
            put("updated_at", System.currentTimeMillis())
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    data class CachedConversation(val id: String, val title: String, val avatarUrl: String?, val lastMessage: String?, val lastMessageAt: Long?, val unread: Int, val hidden: Boolean)
    fun conversations(accountId: String): List<CachedConversation> =
        readableDatabase.rawQuery(
            "SELECT id,title,avatar_url,last_message,last_message_at,unread_count,is_hidden FROM conversations WHERE account_id=? ORDER BY COALESCE(last_message_at,updated_at) DESC",
            arrayOf(accountId)
        ).use { c -> buildList { while (c.moveToNext()) add(CachedConversation(
            c.getString(0), c.getString(1), c.getString(2), c.getString(3),
            if (c.isNull(4)) null else c.getLong(4), c.getInt(5), c.getInt(6) != 0
        )) } }

    fun saveDraft(conversationId: String, body: String) {
        writableDatabase.insertWithOnConflict("drafts", null, ContentValues().apply {
            put("conversation_id", conversationId); put("body", body)
            put("updated_at", System.currentTimeMillis())
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun getDraft(conversationId: String): String? = readableDatabase.rawQuery(
        "SELECT body FROM drafts WHERE conversation_id = ? LIMIT 1", arrayOf(conversationId)
    ).use { if (it.moveToFirst()) it.getString(0) else null }
    fun clearDraft(conversationId: String) {
        writableDatabase.delete("drafts", "conversation_id = ?", arrayOf(conversationId))
    }

    /** The local row and outbox record commit together, so a crash cannot lose a visible send. */
    fun insertOptimistic(accountId: String, message: NativeMessage) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.insertWithOnConflict("messages", null, messageValues(accountId, message), SQLiteDatabase.CONFLICT_REPLACE)
            db.insertWithOnConflict("outbox", null, ContentValues().apply {
                put("local_id", message.id); put("account_id", accountId)
                put("conversation_id", message.conversationId); put("body", message.body)
                put("kind", "text"); put("created_at", message.createdAt)
            }, SQLiteDatabase.CONFLICT_REPLACE)
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun upsertMessage(accountId: String, message: NativeMessage) {
        writableDatabase.insertWithOnConflict("messages", null, messageValues(accountId, message), SQLiteDatabase.CONFLICT_REPLACE)
    }
    private fun messageValues(accountId: String, m: NativeMessage) = ContentValues().apply {
        put("id", m.id); put("account_id", accountId); put("conversation_id", m.conversationId)
        put("sender_id", m.senderId); put("body", m.body); put("kind", "text")
        put("created_at", m.createdAt); put("delivery_state", m.deliveryState)
        put("reply_to_id", m.replyToId); put("seen_at", m.seenAt); put("is_deleted", if (m.deleted) 1 else 0)
    }

    fun messages(accountId: String, conversationId: String): List<NativeMessage> =
        readableDatabase.rawQuery(
            """SELECT id, conversation_id, sender_id, body, created_at, delivery_state, reply_to_id, is_deleted, seen_at
               FROM messages WHERE account_id=? AND conversation_id=? AND is_deleted=0
               ORDER BY created_at ASC, id ASC""", arrayOf(accountId, conversationId)
        ).use { c ->
            buildList { while (c.moveToNext()) add(NativeMessage(
                c.getString(0), c.getString(1), c.getString(2), c.getString(3),
                c.getLong(4), c.getString(5), c.getString(6), c.getInt(7) != 0, c.getString(8)
            )) }
        }

    fun markSeen(accountId: String, ids: List<String>, seenAt: String) {
        if (ids.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            ids.chunked(80).forEach { chunk ->
                val marks = chunk.joinToString(",") { "?" }
                val args = arrayOf(seenAt, accountId, *chunk.toTypedArray())
                db.execSQL("UPDATE messages SET seen_at=? WHERE account_id=? AND id IN (" + marks + ")", args)
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun pendingMessages(accountId: String): List<PendingTextMessage> =
        readableDatabase.rawQuery(
            "SELECT local_id, conversation_id, body, created_at, attempt_count FROM outbox WHERE account_id=? ORDER BY created_at ASC",
            arrayOf(accountId)
        ).use { c -> buildList { while (c.moveToNext()) add(PendingTextMessage(
            c.getString(0), c.getString(1), c.getString(2).orEmpty(), c.getLong(3), c.getInt(4)
        )) } }

    fun markSent(accountId: String, id: String) {
        writableDatabase.beginTransaction()
        try {
            writableDatabase.delete("outbox", "local_id=? AND account_id=?", arrayOf(id, accountId))
            writableDatabase.execSQL("UPDATE messages SET delivery_state='sent' WHERE id=? AND account_id=?", arrayOf(id, accountId))
            writableDatabase.setTransactionSuccessful()
        } finally { writableDatabase.endTransaction() }
    }
    fun markFailedAttempt(accountId: String, id: String, error: String?) {
        writableDatabase.execSQL(
            "UPDATE outbox SET attempt_count=attempt_count+1, last_error=? WHERE local_id=? AND account_id=?",
            arrayOf(error, id, accountId)
        )
    }
    fun pendingOutboxCount(accountId: String): Int = readableDatabase.rawQuery(
        "SELECT COUNT(*) FROM outbox WHERE account_id=?", arrayOf(accountId)
    ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

    fun saveSyncCursor(accountId: String, conversationId: String, createdAt: String, messageId: String) {
        writableDatabase.insertWithOnConflict("sync_state", null, ContentValues().apply {
            put("account_id", accountId); put("conversation_id", conversationId)
            put("last_created_at", createdAt); put("last_message_id", messageId)
            put("updated_at", System.currentTimeMillis())
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun syncCursor(accountId: String, conversationId: String): Pair<String, String>? =
        readableDatabase.rawQuery(
            "SELECT last_created_at,last_message_id FROM sync_state WHERE account_id=? AND conversation_id=?",
            arrayOf(accountId, conversationId)
        ).use { if (it.moveToFirst()) it.getString(0) to it.getString(1) else null }

    fun clearAccount(accountId: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("messages", "account_id=?", arrayOf(accountId))
            db.delete("outbox", "account_id=?", arrayOf(accountId))
            db.delete("conversations", "account_id=?", arrayOf(accountId))
            db.delete("sync_state", "account_id=?", arrayOf(accountId))
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    companion object {
        private const val DATABASE_NAME = "gushux_native.db"
        private const val DATABASE_VERSION = 4
    }
}
