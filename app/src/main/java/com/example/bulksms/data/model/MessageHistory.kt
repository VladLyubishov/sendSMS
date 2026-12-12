package com.example.bulksms.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "message_history")
data class MessageHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val phoneNumber: String,
    val messageText: String,
    val status: MessageStatus = MessageStatus.PENDING,
    val sentAt: Long = System.currentTimeMillis(),
    val errorMessage: String? = null
)
