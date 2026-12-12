package com.example.bulksms.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.bulksms.data.model.SendSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<SendSettings> = _settings.asStateFlow()

    fun update(newSettings: SendSettings) {
        prefs.edit()
            .putBoolean(KEY_RANDOMIZE, newSettings.randomizeDelay)
            .putInt(KEY_MIN_DELAY, newSettings.minDelaySeconds)
            .putInt(KEY_MAX_DELAY, newSettings.maxDelaySeconds)
            .putInt(KEY_BATCH_SIZE, newSettings.batchSize)
            .putInt(KEY_BATCH_PAUSE, newSettings.batchPauseMinutes)
            .apply()
        _settings.value = newSettings
    }

    private fun read(): SendSettings = SendSettings(
        randomizeDelay = prefs.getBoolean(KEY_RANDOMIZE, true),
        minDelaySeconds = prefs.getInt(KEY_MIN_DELAY, SendSettings.DEFAULT_MIN_DELAY_SECONDS),
        maxDelaySeconds = prefs.getInt(KEY_MAX_DELAY, 12),
        batchSize = prefs.getInt(KEY_BATCH_SIZE, SendSettings.DEFAULT_BATCH_SIZE),
        batchPauseMinutes = prefs.getInt(
            KEY_BATCH_PAUSE,
            SendSettings.DEFAULT_BATCH_PAUSE_MINUTES
        )
    )

    private companion object {
        const val PREFS_NAME = "bulk_sms_settings"
        const val KEY_RANDOMIZE = "randomize_delay"
        const val KEY_MIN_DELAY = "min_delay"
        const val KEY_MAX_DELAY = "max_delay"
        const val KEY_BATCH_SIZE = "batch_size"
        const val KEY_BATCH_PAUSE = "batch_pause"
    }
}
