package com.example.bulksms.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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
import com.example.bulksms.data.model.SendSettings
import com.example.bulksms.ui.components.SnackbarMessageCollector
import com.example.bulksms.ui.viewmodel.AppViewModelProvider
import com.example.bulksms.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var randomize by remember(settings) { mutableStateOf(settings.randomizeDelay) }
    var minDelay by remember(settings) { mutableStateOf(settings.minDelaySeconds.toString()) }
    var maxDelay by remember(settings) { mutableStateOf(settings.maxDelaySeconds.toString()) }
    var batchSize by remember(settings) { mutableStateOf(settings.batchSize.toString()) }
    var batchPause by remember(settings) { mutableStateOf(settings.batchPauseMinutes.toString()) }

    SnackbarMessageCollector(viewModel.messages, snackbarHostState)

    val minDelayValue = minDelay.toIntOrNull()
    val maxDelayValue = maxDelay.toIntOrNull()
    val batchSizeValue = batchSize.toIntOrNull()
    val batchPauseValue = batchPause.toIntOrNull()

    val minValid = minDelayValue != null && minDelayValue in 5..600
    val maxValid = maxDelayValue != null &&
        minDelayValue != null &&
        maxDelayValue in minDelayValue..900
    val batchSizeValid = batchSizeValue != null && batchSizeValue in 1..SendSettings.MAX_BATCH_SIZE
    val batchPauseValid = batchPauseValue != null && batchPauseValue in 30..1440
    val formValid = minValid && maxValid && batchSizeValid && batchPauseValid

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Настройки") })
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
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Задержка между сообщениями", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Случайная задержка",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Пауза будет меняться в заданном диапазоне — " +
                                    "это выглядит естественнее для оператора.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.padding(start = 12.dp))
                        Switch(checked = randomize, onCheckedChange = { randomize = it })
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = minDelay,
                            onValueChange = { minDelay = it.filter(Char::isDigit).take(4) },
                            label = { Text("Мин., сек") },
                            singleLine = true,
                            isError = minDelay.isNotEmpty() && !minValid,
                            supportingText = { Text("от 5") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxDelay,
                            onValueChange = { maxDelay = it.filter(Char::isDigit).take(4) },
                            label = { Text("Макс., сек") },
                            singleLine = true,
                            isError = maxDelay.isNotEmpty() && !maxValid,
                            supportingText = { Text("до 900") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Пакетная отправка", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Android разрешает приложению не более 30 SMS за 30 минут. " +
                            "Приложение отправит пакет сообщений, затем выдержит паузу.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = batchSize,
                            onValueChange = { batchSize = it.filter(Char::isDigit).take(2) },
                            label = { Text("Пакет, SMS") },
                            singleLine = true,
                            isError = batchSize.isNotEmpty() && !batchSizeValid,
                            supportingText = { Text("1–30") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = batchPause,
                            onValueChange = { batchPause = it.filter(Char::isDigit).take(4) },
                            label = { Text("Пауза, мин") },
                            singleLine = true,
                            isError = batchPause.isNotEmpty() && !batchPauseValid,
                            supportingText = { Text("от 30") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "Пример: для 60 получателей при пакете 30 и паузе 31 минута " +
                            "отправка займёт около 35 минут.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Почему нужны задержки",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "• Система ограничивает отправку 30 SMS за 30 минут — " +
                            "при превышении появляется диалог подтверждения на каждое сообщение.\n" +
                            "• Операторы настороженно относятся к частым однотипным рассылкам. " +
                            "Пауза и рандомизация снижают риск временной блокировки.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Button(
                onClick = {
                    viewModel.save(
                        SendSettings(
                            randomizeDelay = randomize,
                            minDelaySeconds = minDelayValue ?: SendSettings.DEFAULT_MIN_DELAY_SECONDS,
                            maxDelaySeconds = maxDelayValue ?: 12,
                            batchSize = batchSizeValue ?: SendSettings.DEFAULT_BATCH_SIZE,
                            batchPauseMinutes = batchPauseValue
                                ?: SendSettings.DEFAULT_BATCH_PAUSE_MINUTES
                        )
                    )
                },
                enabled = formValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Сохранить")
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("О приложении", style = MaterialTheme.typography.titleMedium)
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Text(
                        text = "SMS Рассылка 1.1 — локальное приложение для отправки SMS " +
                            "по группам контактов. Данные хранятся только на устройстве.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Отчёты о доставке поддерживаются не всеми операторами. " +
                            "Статус «Отправлено» означает, что сообщение передано оператору.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
