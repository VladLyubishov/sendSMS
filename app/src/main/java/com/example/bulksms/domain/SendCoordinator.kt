package com.example.bulksms.domain

import android.content.Context
import com.example.bulksms.data.repository.HistoryRepository
import com.example.bulksms.service.SmsSendService
import com.example.bulksms.util.PermissionHelper
import com.example.bulksms.util.PhoneUtils

/**
 * Создаёт записи в истории (PENDING) и запускает Foreground Service,
 * который последовательно их отправляет.
 */
class SendCoordinator(
    private val context: Context,
    private val historyRepository: HistoryRepository
) {

    suspend fun enqueueAndStart(recipients: List<String>, text: String): EnqueueResult {
        val normalized = recipients
            .map { PhoneUtils.normalize(it) }
            .filter { PhoneUtils.isValid(it) }
            .distinct()

        if (normalized.isEmpty()) {
            return EnqueueResult.Error("Нет корректных номеров получателей")
        }
        if (text.isBlank()) {
            return EnqueueResult.Error("Текст сообщения пуст")
        }
        if (!PermissionHelper.hasSendSms(context)) {
            return EnqueueResult.Error("Нет разрешения на отправку SMS")
        }

        val ids = historyRepository.insertPending(normalized, text)
        return try {
            SmsSendService.start(context, ids.toLongArray())
            EnqueueResult.Started(ids.size)
        } catch (e: Exception) {
            historyRepository.failPending(
                ids,
                "Не удалось запустить отправку: ${e.message ?: "неизвестная ошибка"}"
            )
            EnqueueResult.Error("Не удалось запустить отправку")
        }
    }

    sealed interface EnqueueResult {
        data class Started(val count: Int) : EnqueueResult
        data class Error(val message: String) : EnqueueResult
    }
}
