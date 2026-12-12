package com.example.bulksms.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bulksms.data.model.DeviceContact
import com.example.bulksms.data.model.GroupWithCount
import com.example.bulksms.ui.components.ConfirmSendDialog
import com.example.bulksms.ui.components.PermissionBanner
import com.example.bulksms.ui.components.SnackbarMessageCollector
import com.example.bulksms.ui.components.TemplatePickerDialog
import com.example.bulksms.ui.components.rememberPermissionState
import com.example.bulksms.ui.viewmodel.AppViewModelProvider
import com.example.bulksms.ui.viewmodel.RecipientMode
import com.example.bulksms.ui.viewmodel.SendUiState
import com.example.bulksms.ui.viewmodel.SendViewModel
import com.example.bulksms.util.SmsUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendScreen(
    viewModel: SendViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showConfirm by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    var showGroupPicker by remember { mutableStateOf(false) }
    var showContactPicker by remember { mutableStateOf(false) }
    val smsGranted = rememberPermissionState(Manifest.permission.SEND_SMS)

    SnackbarMessageCollector(viewModel.messages, snackbarHostState)

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Отправить SMS") })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PermissionBanner(
                permission = Manifest.permission.SEND_SMS,
                title = "Нет разрешения на отправку SMS",
                description = "Без разрешения SEND_SMS приложение не сможет отправить сообщения. " +
                    "Разрешение используется только для отправки SMS по вашей команде."
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionBanner(
                    permission = Manifest.permission.POST_NOTIFICATIONS,
                    title = "Уведомления отключены",
                    description = "В уведомлении отображается прогресс фоновой отправки и кнопка остановки. " +
                        "Без него отправка тоже будет работать."
                )
            }

            RecipientsCard(
                state = state,
                onModeChange = viewModel::setMode,
                onManualInput = viewModel::updateManualInput,
                onSingleNumberChange = viewModel::updateSingleNumber,
                onChooseContact = { showContactPicker = true },
                onChooseGroup = { showGroupPicker = true }
            )

            MessageCard(
                text = state.messageText,
                onTextChange = viewModel::updateMessageText,
                onOpenTemplates = { showTemplates = true }
            )

            val canSend = smsGranted.value &&
                !state.isSending &&
                state.recipients.isNotEmpty() &&
                state.messageText.isNotBlank()

            Button(
                onClick = { showConfirm = true },
                enabled = canSend,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (state.isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Запуск…")
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (state.recipients.isNotEmpty()) {
                                "Отправить (${state.recipients.size})"
                            } else {
                                "Отправить"
                            }
                        )
                    }
                }
            }

            Text(
                text = "Сообщения отправляются через мобильную сеть. Между ними " +
                    "выдерживается пауза не менее 5 секунд, а крупные списки делятся " +
                    "на пакеты — это защищает от блокировки со стороны системы и оператора.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showConfirm) {
        ConfirmSendDialog(
            recipients = state.recipients,
            messageText = state.messageText,
            sending = state.isSending,
            onConfirm = {
                showConfirm = false
                viewModel.send()
            },
            onDismiss = { showConfirm = false }
        )
    }

    if (showTemplates) {
        TemplatePickerDialog(
            templates = state.templates,
            onPick = { template ->
                viewModel.applyTemplate(template.content)
                showTemplates = false
            },
            onDismiss = { showTemplates = false }
        )
    }

    if (showGroupPicker) {
        GroupPickerDialog(
            groups = state.groups,
            onSelect = { groupId ->
                viewModel.selectGroup(groupId)
                showGroupPicker = false
            },
            onDismiss = { showGroupPicker = false }
        )
    }

    if (showContactPicker) {
        SingleContactPickerDialog(
            state = state,
            onRetry = { viewModel.loadDeviceContacts(force = true) },
            onSelect = { contact ->
                viewModel.selectSingleContact(contact)
                showContactPicker = false
            },
            onDismiss = { showContactPicker = false }
        )
    }
}

@Composable
private fun RecipientsCard(
    state: SendUiState,
    onModeChange: (RecipientMode) -> Unit,
    onManualInput: (String) -> Unit,
    onSingleNumberChange: (String) -> Unit,
    onChooseContact: () -> Unit,
    onChooseGroup: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Получатели", style = MaterialTheme.typography.titleMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.mode == RecipientMode.MANUAL,
                    onClick = { onModeChange(RecipientMode.MANUAL) },
                    label = { Text("Вручную") }
                )
                FilterChip(
                    selected = state.mode == RecipientMode.SINGLE,
                    onClick = { onModeChange(RecipientMode.SINGLE) },
                    label = { Text("Контакт") }
                )
                FilterChip(
                    selected = state.mode == RecipientMode.GROUP,
                    onClick = { onModeChange(RecipientMode.GROUP) },
                    label = { Text("Из группы") }
                )
            }

            when (state.mode) {
                RecipientMode.MANUAL -> {
                    OutlinedTextField(
                        value = state.manualInput,
                        onValueChange = onManualInput,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Номера телефонов") },
                        placeholder = { Text("+7 900 000-00-00, +7 900 111-11-11") },
                        supportingText = {
                            Text("Разделяйте номера запятой или новой строкой")
                        },
                        minLines = 3,
                        maxLines = 6
                    )
                }

                RecipientMode.SINGLE -> {
                    OutlinedTextField(
                        value = state.singleNumber,
                        onValueChange = onSingleNumberChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Номер телефона") },
                        supportingText = {
                            Text(
                                state.singleContactName?.let { "Контакт: $it" }
                                    ?: "Введите один номер или выберите из контактов"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true
                    )
                    OutlinedButton(
                        onClick = onChooseContact,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Выбрать из контактов")
                    }
                }

                RecipientMode.GROUP -> {
                    OutlinedButton(
                        onClick = onChooseGroup,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(state.selectedGroup?.name ?: "Выбрать группу")
                    }
                    if (state.selectedGroup != null) {
                        Text(
                            text = "Контактов в группе: ${state.groupContacts.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (state.selectedGroup != null && state.groupContacts.isEmpty()) {
                        Text(
                            text = "В этой группе нет контактов — добавьте их на вкладке «Группы».",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "Получателей: ${state.recipients.size}",
                style = MaterialTheme.typography.titleSmall,
                color = if (state.recipients.isEmpty()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}

@Composable
private fun MessageCard(
    text: String,
    onTextChange: (String) -> Unit,
    onOpenTemplates: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Сообщение", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onOpenTemplates) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Шаблон")
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Введите текст SMS…") },
                minLines = 5,
                maxLines = 10
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${text.length} символов",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (text.isNotEmpty()) {
                    Text(
                        text = "≈ ${SmsUtils.estimateParts(text)} SMS",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupPickerDialog(
    groups: List<GroupWithCount>,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Выберите группу") },
        text = {
            if (groups.isEmpty()) {
                Text("Группы ещё не созданы. Перейдите на вкладку «Группы».")
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(groups, key = { it.group.id }) { item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(item.group.id) }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = item.group.name,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Контактов: ${item.contactCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@Composable
private fun SingleContactPickerDialog(
    state: SendUiState,
    onRetry: () -> Unit,
    onSelect: (DeviceContact) -> Unit,
    onDismiss: () -> Unit
) {
    val granted = rememberPermissionState(Manifest.permission.READ_CONTACTS)
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(granted.value) {
        if (granted.value) onRetry()
    }

    val filteredContacts = remember(state.deviceContacts, query) {
        if (query.isBlank()) {
            state.deviceContacts
        } else {
            state.deviceContacts.filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.phoneNumber.contains(query)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Выбрать контакт") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!granted.value) {
                    Text(
                        text = "Чтобы выбрать контакт из телефонной книги, " +
                            "разрешите доступ к контактам.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = {
                            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    ) {
                        Text("Разрешить")
                    }
                } else {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Имя или номер") },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null)
                        },
                        singleLine = true
                    )

                    val error = state.contactsError
                    when {
                        state.contactsLoading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        error != null -> {
                            Column {
                                Text(
                                    text = error,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                TextButton(onClick = onRetry) {
                                    Text("Повторить")
                                }
                            }
                        }

                        filteredContacts.isEmpty() -> {
                            Text(
                                text = if (state.deviceContacts.isEmpty()) {
                                    "Телефонная книга пуста."
                                } else {
                                    "Ничего не найдено."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 340.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                items(filteredContacts, key = { it.id }) { contact ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelect(contact) }
                                            .padding(vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = contact.name,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = contact.phoneNumber,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
