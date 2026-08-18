package dev.androidagent.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ChatDao {
    @Insert
    fun insert(chat: ChatEntity)

    @Query("SELECT * FROM chat_messages WHERE phone_number = :phoneNumber ORDER BY timestamp ASC")
    fun getHistoryForNumber(phoneNumber: String): List<ChatEntity>

    @Query("DELETE FROM chat_messages WHERE phone_number = :phoneNumber")
    fun clearHistoryForNumber(phoneNumber: String)
    
    @Query("SELECT DISTINCT phone_number FROM chat_messages")
    fun getAllNumbers(): List<String>
}
