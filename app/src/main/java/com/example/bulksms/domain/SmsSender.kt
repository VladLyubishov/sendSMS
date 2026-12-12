package com.example.bulksms.domain

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.SmsManager
import com.example.bulksms.data.model.MessageHistory
import com.example.bulksms.service.SmsStatusReceiver

/**
 * Тонкая обёртка над [SmsManager].
 *
 * Для каждого сообщения (и каждой части длинного SMS) создаётся отдельный
 * PendingIntent с уникальным requestCode. В extras передаётся id записи истории,
 * благодаря чему BroadcastReceiver точно знает, к какому сообщению относится отчёт.
 */
class SmsSender(private val context: Context) {

    fun send(message: MessageHistory): SendResult {
        if (message.messageText.isBlank()) {
            return SendResult.Failure("Пустой текст сообщения")
        }
        if (message.phoneNumber.isBlank()) {
            return SendResult.Failure("Пустой номер получателя")
        }

        val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        } ?: return SendResult.Failure("SmsManager недоступен")

        return try {
            val parts = smsManager.divideMessage(message.messageText)
            if (parts.isNullOrEmpty()) {
                return SendResult.Failure("Не удалось разделить сообщение на части")
            }
            if (parts.size > MAX_PARTS) {
                return SendResult.Failure("Сообщение слишком длинное (${parts.size} частей)")
            }

            val sentIntents = ArrayList<PendingIntent>(parts.size)
            val deliveryIntents = ArrayList<PendingIntent>(parts.size)
            parts.forEachIndexed { index, _ ->
                sentIntents += buildPendingIntent(
                    messageId = message.id,
                    partIndex = index,
                    partCount = parts.size,
                    action = SmsStatusReceiver.ACTION_SMS_SENT
                )
                deliveryIntents += buildPendingIntent(
                    messageId = message.id,
                    partIndex = index,
                    partCount = parts.size,
                    action = SmsStatusReceiver.ACTION_SMS_DELIVERED
                )
            }

            if (parts.size == 1) {
                smsManager.sendTextMessage(
                    message.phoneNumber,
                    null,
                    message.messageText,
                    sentIntents[0],
                    deliveryIntents[0]
                )
            } else {
                smsManager.sendMultipartTextMessage(
                    message.phoneNumber,
                    null,
                    parts,
                    sentIntents,
                    deliveryIntents
                )
            }
            SendResult.Success(parts.size)
        } catch (e: SecurityException) {
            SendResult.Failure("Нет разрешения на отправку SMS")
        } catch (e: Exception) {
            SendResult.Failure(e.message ?: "Неизвестная ошибка отправки")
        }
    }

    private fun buildPendingIntent(
        messageId: Long,
        partIndex: Int,
        partCount: Int,
        action: String
    ): PendingIntent {
        val intent = Intent(context, SmsStatusReceiver::class.java).apply {
            this.action = action
            putExtra(SmsStatusReceiver.EXTRA_MESSAGE_ID, messageId)
            putExtra(SmsStatusReceiver.EXTRA_PART_INDEX, partIndex)
            putExtra(SmsStatusReceiver.EXTRA_PARTS_COUNT, partCount)
        }
        // Уникальный requestCode обязателен: PendingIntent сравниваются без учёта extras,
        // и при одинаковом requestCode отчёты разных сообщений «склеились» бы.
        val requestCode = (messageId * 100L + partIndex).toInt()
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    sealed interface SendResult {
        data class Success(val partsCount: Int) : SendResult
        data class Failure(val error: String) : SendResult
    }

    private companion object {
        /** Ограничение защищает от переполнения requestCode при очень длинных сообщениях. */
        const val MAX_PARTS = 90
    }
}
