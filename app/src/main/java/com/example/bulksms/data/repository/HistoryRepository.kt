package com.example.bulksms.data.repository

import com.example.bulksms.data.db.MessageHistoryDao
import com.example.bulksms.data.model.MessageHistory
import com.example.bulksms.data.model.MessageStatus
import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val dao: MessageHistoryDao) {

    fun observeAll(): Flow<List<MessageHistory>> = dao.observeAll()

    suspend fun insertPending(recipients: List<String>, text: String): List<Long> {
        val now = System.currentTimeMillis()
        val items = recipients.map { phone ->
            MessageHistory(
                phoneNumber = phone,
                messageText = text,
                status = MessageStatus.PENDING,
                sentAt = now
            )
        }
        return dao.insertAll(items)
    }

    suspend fun getById(id: Long): MessageHistory? = dao.getById(id)

    suspend fun markSent(id: Long) = dao.markSent(id)

    suspend fun markDelivered(id: Long) = dao.markDelivered(id)

    suspend fun markFailed(id: Long, error: String) = dao.markFailed(id, error)

    suspend fun failPending(ids: List<Long>, error: String) = dao.failPending(ids, error)

    suspend fun failAllPending(error: String) = dao.failAllPending(error)

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun clear() = dao.clearAll()

    suspend fun pendingCount(): Int = dao.pendingCount()
}
