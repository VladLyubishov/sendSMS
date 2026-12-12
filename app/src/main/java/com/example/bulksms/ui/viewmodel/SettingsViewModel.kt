package com.example.bulksms.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bulksms.data.model.SendSettings
import com.example.bulksms.data.repository.SettingsRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn

class SettingsViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val settings = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SendSettings()
    )

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun save(newSettings: SendSettings) {
        val minDelay = newSettings.minDelaySeconds.coerceIn(5, 600)
        val sanitized = newSettings.copy(
            minDelaySeconds = minDelay,
            maxDelaySeconds = newSettings.maxDelaySeconds.coerceIn(minDelay, 900),
            batchSize = newSettings.batchSize.coerceIn(1, SendSettings.MAX_BATCH_SIZE),
            batchPauseMinutes = newSettings.batchPauseMinutes.coerceIn(30, 1440)
        )
        settingsRepository.update(sanitized)
        _messages.trySend("Настройки сохранены")
    }
}
