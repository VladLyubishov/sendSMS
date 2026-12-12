package com.example.bulksms.ui.screens

import android.Manifest
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bulksms.data.model.DeviceContact
import com.example.bulksms.ui.components.EmptyState
import com.example.bulksms.ui.components.PermissionBanner
import com.example.bulksms.ui.components.rememberPermissionState
import com.example.bulksms.ui.viewmodel.AppViewModelProvider
import com.example.bulksms.ui.viewmodel.ContactsPickerEvent
import com.example.bulksms.ui.viewmodel.ContactsPickerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsPickerScreen(
    onBack: () -> Unit,
    viewModel: ContactsPickerViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val granted = rememberPermissionState(Manifest.permission.READ_CONTACTS)

    LaunchedEffect(granted.value) {
        if (granted.value) viewModel.loadContacts()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ContactsPickerEvent.Finished -> onBack()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Добавить контакты") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        bottomBar = {
            if (granted.value) {
                Surface(tonalElevation = 3.dp) {
                    Box(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(16.dp)
                    ) {
                        Button(
                            onClick = viewModel::addSelected,
                            enabled = state.selectedIds.isNotEmpty() && !state.adding,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (state.adding) {
                                    "Добавление…"
                                } else {
                                    "Добавить (${state.selectedIds.size})"
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            PermissionBanner(
                permission = Manifest.permission.READ_CONTACTS,
                title = "Нужен доступ к контактам",
                description = "Разрешение используется только для чтения телефонной книги " +
                    "и добавления выбранных людей в группу.",
                modifier = Modifier.padding(top = 8.dp)
            )

            if (granted.value) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::setQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    placeholder = { Text("Поиск по имени или номеру") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    singleLine = true
                )

                val error = state.error
                when {
                    state.loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    error != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = error,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                                TextButton(onClick = viewModel::loadContacts) {
                                    Text("Повторить")
                                }
                            }
                        }
                    }

                    state.filteredContacts.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyState(
                                title = "Контакты не найдены",
                                description = if (state.contacts.isEmpty()) {
                                    "Телефонная книга пуста или все контакты уже добавлены в группу."
                                } else {
                                    "По запросу «${state.query}» ничего не найдено."
                                },
                                icon = Icons.Default.Person,
                                actionLabel = "Обновить",
                                onAction = { viewModel.loadContacts() }
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(state.filteredContacts, key = { it.id }) { contact ->
                                ContactPickRow(
                                    contact = contact,
                                    checked = contact.id in state.selectedIds,
                                    onToggle = { viewModel.toggleSelection(contact) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactPickRow(
    contact: DeviceContact,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp)
        ) {
            Text(text = contact.name, style = MaterialTheme.typography.titleSmall)
            Text(
                text = contact.phoneNumber,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
