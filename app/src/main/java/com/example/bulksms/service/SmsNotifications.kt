package com.example.bulksms.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object SmsNotifications {

    const val CHANNEL_SENDING = "sms_sending"
    const val CHANNEL_RESULTS = "sms_results"

    const val ID_PROGRESS = 1001
    const val ID_RESULT = 1002

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val sending = NotificationChannel(
            CHANNEL_SENDING,
            "Отправка SMS",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Прогресс фоновой отправки сообщений"
            setShowBadge(false)
        }

        val results = NotificationChannel(
            CHANNEL_RESULTS,
            "Результаты отправки",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Итоги пакетной отправки"
            setShowBadge(false)
        }

        manager.createNotificationChannels(listOf(sending, results))
    }
}
