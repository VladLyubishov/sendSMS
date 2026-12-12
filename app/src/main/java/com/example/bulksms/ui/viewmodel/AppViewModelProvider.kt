package com.example.bulksms.ui.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.bulksms.BulkSmsApp

object AppViewModelProvider {

    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val container = app.container
            SendViewModel(
                savedStateHandle = createSavedStateHandle(),
                groupRepository = container.groupRepository,
                templateRepository = container.templateRepository,
                sendCoordinator = container.sendCoordinator,
                contactResolver = container.contactResolver
            )
        }
        initializer {
            GroupsViewModel(app.container.groupRepository)
        }
        initializer {
            GroupDetailViewModel(
                savedStateHandle = createSavedStateHandle(),
                repository = app.container.groupRepository
            )
        }
        initializer {
            ContactsPickerViewModel(
                savedStateHandle = createSavedStateHandle(),
                groupRepository = app.container.groupRepository,
                contactResolver = app.container.contactResolver
            )
        }
        initializer {
            TemplatesViewModel(app.container.templateRepository)
        }
        initializer {
            HistoryViewModel(
                repository = app.container.historyRepository,
                sendCoordinator = app.container.sendCoordinator
            )
        }
        initializer {
            SettingsViewModel(app.container.settingsRepository)
        }
    }
}

private val CreationExtras.app: BulkSmsApp
    get() = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as BulkSmsApp
