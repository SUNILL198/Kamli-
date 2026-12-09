package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "assistant"
    val text: String,
    val providerUsed: String,
    val voiceEngineUsed: String = "",
    val languageCode: String = "en-IN",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "offline_notes")
data class OfflineNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface SonaDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int = 12): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE text LIKE '%' || :query || '%' ORDER BY timestamp DESC LIMIT 5")
    suspend fun searchMessages(query: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("UPDATE chat_messages SET text = :text, providerUsed = :providerUsed WHERE id = :id")
    suspend fun updateMessage(id: Long, text: String, providerUsed: String)

    @Query("DELETE FROM chat_messages")
    suspend fun clearMessages()

    @Query("SELECT * FROM offline_notes ORDER BY createdAt DESC")
    fun observeNotes(): Flow<List<OfflineNoteEntity>>

    @Query("SELECT * FROM offline_notes ORDER BY createdAt DESC")
    suspend fun getAllNotes(): List<OfflineNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: OfflineNoteEntity): Long

    @Query("DELETE FROM offline_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)
}
