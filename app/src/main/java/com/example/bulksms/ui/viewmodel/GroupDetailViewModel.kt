package com.example.bulksms.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bulksms.data.model.GroupContact
import com.example.bulksms.data.repository.GroupRepository
import com.example.bulksms.util.PhoneUtils
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface GroupDetailEvent {
    data object Deleted : GroupDetailEvent
}

class GroupDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: GroupRepository
) : ViewModel() {

    val groupId: Long = savedStateHandle.get<Long>("groupId") ?: -1L

    val group = repository.observeGroup(groupId).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val contacts = repository.observeContacts(groupId).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private val _events = Channel<GroupDetailEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun rename(newName: String) {
        val current = group.value ?: return
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) {
            _messages.trySend("Введите название группы")
            return
        }
        viewModelScope.launch {
            repository.renameGroup(current, trimmed)
            _messages.trySend("Группа переименована")
        }
    }

    fun deleteGroup() {
        val current = group.value ?: return
        viewModelScope.launch {
            repository.deleteGroup(current)
            _events.trySend(GroupDetailEvent.Deleted)
        }
    }

    fun addManualContact(name: String, phone: String) {
        val normalized = PhoneUtils.normalize(phone)
        if (!PhoneUtils.isValid(normalized)) {
            _messages.trySend("Введите корректный номер")
            return
        }
        viewModelScope.launch {
            val added = repository.addContact(groupId, normalized, name)
            _messages.trySend(
                if (added) "Контакт добавлен" else "Этот номер уже есть в группе"
            )
        }
    }

    fun removeContact(contact: GroupContact) {
        viewModelScope.launch {
            repository.removeContact(contact.id)
            _messages.trySend("Контакт удалён")
        }
    }
}
