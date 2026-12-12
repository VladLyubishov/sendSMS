package com.example.bulksms.service

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.bulksms.BulkSmsApp
import com.example.bulksms.util.SmsResultCodes
import kotlinx.coroutines.launch

/**
 * Принимает SMS_SENT / SMS_DELIVERED и обновляет статус записи истории
 * по id, переданному в extras.
 */
class SmsStatusReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != ACTION_SMS_SENT && action != ACTION_SMS_DELIVERED) return

        val messageId = intent.getLongExtra(EXTRA_MESSAGE_ID, -1L)
        if (messageId <= 0L) return

        val code = resultCode
        val app = context.applicationContext as? BulkSmsApp ?: return
        val container = app.container
        val pendingResult = goAsync()

        container.applicationScope.launch {
            try {
                when (action) {
                    ACTION_SMS_SENT -> {
                        if (code == Activity.RESULT_OK) {
                            container.historyRepository.markSent(messageId)
                        } else {
                            container.historyRepository.markFailed(
                                messageId,
                                SmsResultCodes.describe(code)
                            )
                        }
                    }
                    ACTION_SMS_DELIVERED -> {
                        if (code == Activity.RESULT_OK) {
                            container.historyRepository.markDelivered(messageId)
                        }
                        // Отчёты о доставке поддерживаются не всеми операторами,
                        // поэтому ошибку доставки не трактуем как ошибку отправки.
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SMS_SENT = "com.example.bulksms.SMS_SENT"
        const val ACTION_SMS_DELIVERED = "com.example.bulksms.SMS_DELIVERED"

        const val EXTRA_MESSAGE_ID = "extra_message_id"
        const val EXTRA_PART_INDEX = "extra_part_index"
        const val EXTRA_PARTS_COUNT = "extra_parts_count"
    }
}
