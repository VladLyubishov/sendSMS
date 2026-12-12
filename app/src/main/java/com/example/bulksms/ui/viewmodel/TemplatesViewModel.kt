package com.example.bulksms.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bulksms.data.model.MessageTemplate
import com.example.bulksms.data.repository.TemplateRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TemplatesViewModel(private val repository: TemplateRepository) : ViewModel() {

    val templates = repository.observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun save(existing: MessageTemplate?, title: String, content: String) {
        if (title.isBlank() || content.isBlank()) {
            _messages.trySend("Заполните название и текст шаблона")
            return
        }
        viewModelScope.launch {
            if (existing == null) {
                repository.create(title, content)
                _messages.trySend("Шаблон создан")
            } else {
                repository.update(existing, title, content)
                _messages.trySend("Шаблон обновлён")
            }
        }
    }

    fun delete(template: MessageTemplate) {
        viewModelScope.launch {
            repository.delete(template.id)
            _messages.trySend("Шаблон удалён")
        }
    }
}
