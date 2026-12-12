package com.example.bulksms.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.bulksms.data.model.MessageTemplate
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageTemplateDao {

    @Insert
    suspend fun insert(template: MessageTemplate): Long

    @Update
    suspend fun update(template: MessageTemplate)

    @Query("DELETE FROM message_templates WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM message_templates ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MessageTemplate>>

    @Query("SELECT * FROM message_templates WHERE id = :id")
    suspend fun getById(id: Long): MessageTemplate?
}
