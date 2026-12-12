package com.example.bulksms.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bulksms.data.repository.HistoryRepository
import com.example.bulksms.domain.SendCoordinator
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val repository: HistoryRepository,
    private val sendCoordinator: SendCoordinator
) : ViewModel() {

    val history = repository.observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun resend(phoneNumber: String, text: String) {
        viewModelScope.launch {
            when (val result = sendCoordinator.enqueueAndStart(listOf(phoneNumber), text)) {
                is SendCoordinator.EnqueueResult.Started ->
                    _messages.trySend("Повторная отправка запущена")
                is SendCoordinator.EnqueueResult.Error ->
                    _messages.trySend(result.message)
            }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            repository.clear()
            _messages.trySend("История очищена")
        }
    }
}
