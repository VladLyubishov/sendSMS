package com.example.bulksms.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.bulksms.data.model.MessageHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageHistoryDao {

    @Insert
    suspend fun insert(item: MessageHistory): Long

    @Insert
    suspend fun insertAll(items: List<MessageHistory>): List<Long>

    @Query("SELECT * FROM message_history ORDER BY sentAt DESC, id DESC")
    fun observeAll(): Flow<List<MessageHistory>>

    @Query("SELECT * FROM message_history WHERE id = :id")
    suspend fun getById(id: Long): MessageHistory?

    @Query("SELECT * FROM message_history WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<MessageHistory>

    @Query("UPDATE message_history SET status = 'SENT' WHERE id = :id AND status = 'PENDING'")
    suspend fun markSent(id: Long)

    @Query("UPDATE message_history SET status = 'DELIVERED' WHERE id = :id AND status != 'FAILED'")
    suspend fun markDelivered(id: Long)

    @Query(
        "UPDATE message_history SET status = 'FAILED', errorMessage = :error " +
            "WHERE id = :id AND status != 'DELIVERED'"
    )
    suspend fun markFailed(id: Long, error: String)

    @Query(
        "UPDATE message_history SET status = 'FAILED', errorMessage = :error " +
            "WHERE id IN (:ids) AND status = 'PENDING'"
    )
    suspend fun failPending(ids: List<Long>, error: String)

    @Query(
        "UPDATE message_history SET status = 'FAILED', errorMessage = :error " +
            "WHERE status = 'PENDING'"
    )
    suspend fun failAllPending(error: String)

    @Query("DELETE FROM message_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM message_history")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM message_history WHERE status = 'PENDING'")
    suspend fun pendingCount(): Int
}
