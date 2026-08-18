package dev.androidagent.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class ChatMessage(
    val id: Long = 0,
    val sender: String,
    val role: String, // "user" or "assistant"
    val content: String,
    val timestamp: Long
)

class ConversationDatabase(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "conversations.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_MESSAGES = "messages"
        private const val COLUMN_ID = "id"
        private const val COLUMN_SENDER = "sender"
        private const val COLUMN_ROLE = "role"
        private const val COLUMN_CONTENT = "content"
        private const val COLUMN_TIMESTAMP = "timestamp"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE $TABLE_MESSAGES (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_SENDER TEXT NOT NULL,
                $COLUMN_ROLE TEXT NOT NULL,
                $COLUMN_CONTENT TEXT NOT NULL,
                $COLUMN_TIMESTAMP INTEGER NOT NULL
            )
        """.trimIndent()
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_MESSAGES")
        onCreate(db)
    }

    fun addMessage(sender: String, role: String, content: String) {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_SENDER, sender)
            put(COLUMN_ROLE, role)
            put(COLUMN_CONTENT, content)
            put(COLUMN_TIMESTAMP, System.currentTimeMillis())
        }
        db.insert(TABLE_MESSAGES, null, values)
        db.close()
    }

    fun getRecentMessages(sender: String, limit: Int = 10): List<ChatMessage> {
        val messages = mutableListOf<ChatMessage>()
        val db = this.readableDatabase
        
        // Fetch ordered by time descending to get the most recent, then we will reverse it to get chronological order
        val cursor = db.query(
            TABLE_MESSAGES,
            null,
            "$COLUMN_SENDER = ?",
            arrayOf(sender),
            null,
            null,
            "$COLUMN_TIMESTAMP DESC",
            limit.toString()
        )

        if (cursor.moveToFirst()) {
            do {
                messages.add(
                    ChatMessage(
                        id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                        sender = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SENDER)),
                        role = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ROLE)),
                        content = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CONTENT)),
                        timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP))
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return messages.reversed()
    }
    
    fun clearHistory(sender: String) {
        val db = this.writableDatabase
        db.delete(TABLE_MESSAGES, "$COLUMN_SENDER = ?", arrayOf(sender))
        db.close()
    }
}
