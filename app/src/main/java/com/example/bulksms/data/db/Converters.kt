package com.example.bulksms.data.db

import androidx.room.TypeConverter
import com.example.bulksms.data.model.MessageStatus

class Converters {

    @TypeConverter
    fun fromMessageStatus(status: MessageStatus?): String? = status?.name

    @TypeConverter
    fun toMessageStatus(value: String?): MessageStatus? =
        value?.let { stored ->
            runCatching { MessageStatus.valueOf(stored) }.getOrDefault(MessageStatus.FAILED)
        }
}
