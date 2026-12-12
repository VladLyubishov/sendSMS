package com.example.bulksms.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bulksms.data.model.DeviceContact
import com.example.bulksms.data.repository.GroupRepository
import com.example.bulksms.domain.ContactResolver
import com.example.bulksms.util.PhoneUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContactsPickerState(
    val loading: Boolean = true,
    val contacts: List<DeviceContact> = emptyList(),
    val query: String = "",
    val selectedIds: Set<Long> = emptySet(),
    val error: String? = null,
    val adding: Boolean = false
) {
    val filteredContacts: List<DeviceContact>
        get() = if (query.isBlank()) {
            contacts
        } else {
            contacts.filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.phoneNumber.contains(query)
            }
        }
}

sealed interface ContactsPickerEvent {
    data class Finished(val added: Int) : ContactsPickerEvent
}

class ContactsPickerViewModel(
    savedStateHandle: SavedStateHandle,
    private val groupRepository: GroupRepository,
    private val contactResolver: ContactResolver
) : ViewModel() {

    private val groupId: Long = savedStateHandle.get<Long>("groupId") ?: -1L

    private val _state = MutableStateFlow(ContactsPickerState())
    val state = _state.asStateFlow()

    private val _events = Channel<ContactsPickerEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        loadContacts()
    }

    fun loadContacts() {
        if (loadJob?.isActive == true) return
        _state.update { it.copy(loading = true, error = null) }
        loadJob = viewModelScope.launch {
            try {
                val existing = groupRepository.getNumbers(groupId)
                    .map { PhoneUtils.normalize(it) }
                    .toSet()
                val contacts = contactResolver.loadContacts()
                    .filterNot { it.phoneNumber in existing }
                _state.update { it.copy(loading = false, contacts = contacts) }
            } catch (_: SecurityException) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = "Нет разрешения на чтение контактов"
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.message ?: "Не удалось прочитать контакты"
                    )
                }
            }
        }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun toggleSelection(contact: DeviceContact) {
        _state.update { current ->
            val selected = if (contact.id in current.selectedIds) {
                current.selectedIds - contact.id
            } else {
                current.selectedIds + contact.id
            }
            current.copy(selectedIds = selected)
        }
    }

    fun addSelected() {
        val current = _state.value
        if (current.adding) return
        val selected = current.contacts.filter { it.id in current.selectedIds }
        if (selected.isEmpty()) return

        _state.update { it.copy(adding = true) }
        viewModelScope.launch {
            try {
                val added = groupRepository.addContacts(groupId, selected)
                _state.update { it.copy(adding = false) }
                if (added > 0) {
                    _events.trySend(ContactsPickerEvent.Finished(added))
                } else {
                    _state.update { it.copy(error = "Не удалось добавить контакты") }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(adding = false, error = e.message ?: "Ошибка добавления")
                }
            }
        }
    }
}
