package com.example.bulksms.data.model

import kotlin.random.Random

/**
 * Настройки очереди отправки.
 *
 * Android разрешает приложению отправлять не более 30 SMS за 30 минут.
 * Поэтому сообщения отправляются пачками с длинной паузой между ними.
 */
data class SendSettings(
    val randomizeDelay: Boolean = true,
    val minDelaySeconds: Int = DEFAULT_MIN_DELAY_SECONDS,
    val maxDelaySeconds: Int = 12,
    val batchSize: Int = DEFAULT_BATCH_SIZE,
    val batchPauseMinutes: Int = DEFAULT_BATCH_PAUSE_MINUTES
) {
    fun nextDelayMillis(random: Random = Random.Default): Long {
        val min = minDelaySeconds.coerceAtLeast(MIN_DELAY_SECONDS) * 1000L
        val max = maxDelaySeconds.coerceAtLeast(minDelaySeconds).coerceAtLeast(MIN_DELAY_SECONDS) * 1000L
        return if (randomizeDelay && max > min) {
            random.nextLong(min, max + 1)
        } else {
            min
        }
    }

    val batchPauseMillis: Long
        get() = batchPauseMinutes.coerceAtLeast(MIN_BATCH_PAUSE_MINUTES) * 60_000L

    companion object {
        const val MIN_DELAY_SECONDS = 5
        const val MAX_BATCH_SIZE = 30
        const val MIN_BATCH_PAUSE_MINUTES = 30
        const val DEFAULT_MIN_DELAY_SECONDS = 5
        const val DEFAULT_BATCH_SIZE = 30
        const val DEFAULT_BATCH_PAUSE_MINUTES = 31

        val Default = SendSettings()
    }
}
