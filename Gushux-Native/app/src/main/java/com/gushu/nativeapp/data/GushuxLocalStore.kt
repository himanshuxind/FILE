package com.gushu.nativeapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Offline-first local store. This database contains only data already synced by
 * the signed-in account. It does not pretend to make uncached server data available offline.
 */
class GushuxLocalStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE conversations (
                id TEXT PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                avatar_url TEXT,
                last_message TEXT,
                last_message_at INTEGER,
                unread_count INTEGER NOT NULL DEFAULT 0,
                is_hidden INTEGER NOT NULL DEFAULT 0,
                updated_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE messages (
                id TEXT PRIMARY KEY NOT NULL,
                conversation_id TEXT NOT NULL,
                sender_id TEXT NOT NULL,
                body TEXT,
                kind TEXT NOT NULL DEFAULT 'text',
                media_uri TEXT,
                created_at INTEGER NOT NULL,
                delivery_state TEXT NOT NULL DEFAULT 'sent',
                reply_to_id TEXT,
                is_deleted INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(conversation_id) REFERENCES conversations(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX idx_messages_conversation_time ON messages(conversation_id, created_at DESC)")
        db.execSQL("""
            CREATE TABLE drafts (
                conversation_id TEXT PRIMARY KEY NOT NULL,
                body TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE outbox (
                local_id TEXT PRIMARY KEY NOT NULL,
                conversation_id TEXT NOT NULL,
                body TEXT,
                kind TEXT NOT NULL DEFAULT 'text',
                media_uri TEXT,
                created_at INTEGER NOT NULL,
                attempt_count INTEGER NOT NULL DEFAULT 0,
                last_error TEXT
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX idx_outbox_created ON outbox(created_at ASC)")
        db.execSQL("""
            CREATE TABLE cached_files (
                uri TEXT PRIMARY KEY NOT NULL,
                mime_type TEXT,
                display_name TEXT,
                cached_path TEXT,
                downloaded_at INTEGER NOT NULL
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Additive migrations only. Never drop user chat data during an upgrade.
        if (oldVersion < 2) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS cached_files (
                    uri TEXT PRIMARY KEY NOT NULL,
                    mime_type TEXT,
                    display_name TEXT,
                    cached_path TEXT,
                    downloaded_at INTEGER NOT NULL
                )
            """.trimIndent())
        }
    }

    fun saveDraft(conversationId: String, body: String) {
        writableDatabase.insertWithOnConflict(
            "drafts",
            null,
            ContentValues().apply {
                put("conversation_id", conversationId)
                put("body", body)
                put("updated_at", System.currentTimeMillis())
            },
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getDraft(conversationId: String): String? =
        readableDatabase.rawQuery(
            "SELECT body FROM drafts WHERE conversation_id = ? LIMIT 1",
            arrayOf(conversationId)
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

    fun clearDraft(conversationId: String) {
        writableDatabase.delete("drafts", "conversation_id = ?", arrayOf(conversationId))
    }

    fun enqueueTextMessage(
        localId: String,
        conversationId: String,
        body: String,
        createdAt: Long = System.currentTimeMillis()
    ) {
        writableDatabase.insertWithOnConflict(
            "outbox",
            null,
            ContentValues().apply {
                put("local_id", localId)
                put("conversation_id", conversationId)
                put("body", body)
                put("kind", "text")
                put("created_at", createdAt)
            },
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun removeFromOutbox(localId: String) {
        writableDatabase.delete("outbox", "local_id = ?", arrayOf(localId))
    }

    fun incrementOutboxAttempt(localId: String, error: String?) {
        writableDatabase.execSQL(
            "UPDATE outbox SET attempt_count = attempt_count + 1, last_error = ? WHERE local_id = ?",
            arrayOf(error, localId)
        )
    }

    fun pendingOutboxCount(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM outbox", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }

    companion object {
        private const val DATABASE_NAME = "gushux_native.db"
        private const val DATABASE_VERSION = 2
    }
}
