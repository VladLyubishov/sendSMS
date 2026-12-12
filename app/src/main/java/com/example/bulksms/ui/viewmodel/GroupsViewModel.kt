package com.example.bulksms.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bulksms.data.model.ContactGroup
import com.example.bulksms.data.repository.GroupRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GroupsViewModel(private val repository: GroupRepository) : ViewModel() {

    val groups = repository.observeGroupsWithCounts().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun createGroup(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            _messages.trySend("Введите название группы")
            return
        }
        viewModelScope.launch {
            repository.createGroup(trimmed)
            _messages.trySend("Группа «$trimmed» создана")
        }
    }

    fun renameGroup(group: ContactGroup, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            _messages.trySend("Введите название группы")
            return
        }
        viewModelScope.launch {
            repository.renameGroup(group, trimmed)
            _messages.trySend("Группа переименована")
        }
    }

    fun deleteGroup(group: ContactGroup) {
        viewModelScope.launch {
            repository.deleteGroup(group)
            _messages.trySend("Группа «${group.name}» удалена")
        }
    }
}
