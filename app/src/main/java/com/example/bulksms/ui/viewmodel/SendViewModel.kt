package com.example.bulksms.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bulksms.data.model.ContactGroup
import com.example.bulksms.data.model.DeviceContact
import com.example.bulksms.data.model.GroupContact
import com.example.bulksms.data.model.GroupWithCount
import com.example.bulksms.data.model.MessageTemplate
import com.example.bulksms.data.repository.GroupRepository
import com.example.bulksms.data.repository.TemplateRepository
import com.example.bulksms.domain.ContactResolver
import com.example.bulksms.domain.SendCoordinator
import com.example.bulksms.util.PhoneUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RecipientMode { MANUAL, SINGLE, GROUP }

data class DeviceContactsState(
    val loading: Boolean = false,
    val contacts: List<DeviceContact> = emptyList(),
    val error: String? = null,
    val loaded: Boolean = false
)

data class SendUiState(
    val mode: RecipientMode = RecipientMode.MANUAL,
    val groups: List<GroupWithCount> = emptyList(),
    val templates: List<MessageTemplate> = emptyList(),
    val selectedGroup: ContactGroup? = null,
    val groupContacts: List<GroupContact> = emptyList(),
    val manualInput: String = "",
    val singleNumber: String = "",
    val singleContactName: String? = null,
    val deviceContacts: List<DeviceContact> = emptyList(),
    val contactsLoading: Boolean = false,
    val contactsError: String? = null,
    val messageText: String = "",
    val recipients: List<String> = emptyList(),
    val isSending: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class SendViewModel(
    savedStateHandle: SavedStateHandle,
    groupRepository: GroupRepository,
    templateRepository: TemplateRepository,
    private val sendCoordinator: SendCoordinator,
    private val contactResolver: ContactResolver
) : ViewModel() {

    private data class Form(
        val mode: RecipientMode = RecipientMode.MANUAL,
        val groupId: Long? = null,
        val manualInput: String = "",
        val singleNumber: String = "",
        val singleContactName: String? = null,
        val messageText: String = "",
        val isSending: Boolean = false
    )

    private val initialGroupId = savedStateHandle.get<Long>("groupId")?.takeIf { it > 0L }

    private val form = MutableStateFlow(
        Form(
            mode = if (initialGroupId != null) RecipientMode.GROUP else RecipientMode.MANUAL,
            groupId = initialGroupId
        )
    )

    private val groupContactsFlow = form
        .map { it.groupId }
        .distinctUntilChanged()
        .flatMapLatest { groupId ->
            if (groupId == null) flowOf(emptyList()) else groupRepository.observeContacts(groupId)
        }

    private val contactsState = MutableStateFlow(DeviceContactsState())

    val uiState: StateFlow<SendUiState> = combine(
        groupRepository.observeGroupsWithCounts(),
        templateRepository.observeAll(),
        form,
        groupContactsFlow,
        contactsState
    ) { groups, templates, currentForm, groupContacts, contactsState ->
        val recipients = when (currentForm.mode) {
            RecipientMode.MANUAL -> PhoneUtils.parseList(currentForm.manualInput)
            RecipientMode.SINGLE -> {
                val normalized = PhoneUtils.normalize(currentForm.singleNumber)
                if (PhoneUtils.isValid(normalized)) listOf(normalized) else emptyList()
            }
            RecipientMode.GROUP -> groupContacts
                .map { PhoneUtils.normalize(it.phoneNumber) }
                .filter { PhoneUtils.isValid(it) }
                .distinct()
        }

        SendUiState(
            mode = currentForm.mode,
            groups = groups,
            templates = templates,
            selectedGroup = groups.firstOrNull { it.group.id == currentForm.groupId }?.group,
            groupContacts = groupContacts,
            manualInput = currentForm.manualInput,
            singleNumber = currentForm.singleNumber,
            singleContactName = currentForm.singleContactName,
            deviceContacts = contactsState.contacts,
            contactsLoading = contactsState.loading,
            contactsError = contactsState.error,
            messageText = currentForm.messageText,
            recipients = recipients,
            isSending = currentForm.isSending
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SendUiState()
    )

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun setMode(mode: RecipientMode) {
        form.update { it.copy(mode = mode) }
    }

    fun selectGroup(groupId: Long) {
        form.update { it.copy(mode = RecipientMode.GROUP, groupId = groupId) }
    }

    fun updateManualInput(value: String) {
        form.update { it.copy(manualInput = value) }
    }

    fun updateSingleNumber(value: String) {
        form.update { it.copy(singleNumber = value, singleContactName = null) }
    }

    fun selectSingleContact(contact: DeviceContact) {
        form.update {
            it.copy(
                mode = RecipientMode.SINGLE,
                singleNumber = contact.phoneNumber,
                singleContactName = contact.name
            )
        }
    }

    /** Загружает телефонную книгу для диалога выбора одного контакта. */
    fun loadDeviceContacts(force: Boolean = false) {
        val current = contactsState.value
        if (current.loading) return
        if (!force && current.loaded) return

        contactsState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val contacts = contactResolver.loadContacts()
                contactsState.value = DeviceContactsState(
                    contacts = contacts,
                    loaded = true
                )
            } catch (_: SecurityException) {
                contactsState.value = DeviceContactsState(
                    error = "Нет разрешения на чтение контактов"
                )
            } catch (e: Exception) {
                contactsState.value = DeviceContactsState(
                    error = e.message ?: "Не удалось прочитать контакты"
                )
            }
        }
    }

    fun updateMessageText(value: String) {
        form.update { it.copy(messageText = value) }
    }

    fun applyTemplate(content: String) {
        form.update { it.copy(messageText = content) }
    }

    fun send() {
        val state = uiState.value
        if (state.isSending) return
        if (state.messageText.isBlank()) {
            _messages.trySend("Введите текст сообщения")
            return
        }
        if (state.recipients.isEmpty()) {
            _messages.trySend("Добавьте хотя бы одного получателя")
            return
        }

        viewModelScope.launch {
            form.update { it.copy(isSending = true) }
            when (val result = sendCoordinator.enqueueAndStart(state.recipients, state.messageText)) {
                is SendCoordinator.EnqueueResult.Started -> {
                    form.update { it.copy(isSending = false, messageText = "") }
                    _messages.trySend("Отправка запущена: ${result.count} сообщ.")
                }
                is SendCoordinator.EnqueueResult.Error -> {
                    form.update { it.copy(isSending = false) }
                    _messages.trySend(result.message)
                }
            }
        }
    }
}
