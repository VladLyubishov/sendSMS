package com.example.bulksms

import android.app.Application
import android.content.Context
import com.example.bulksms.data.db.AppDatabase
import com.example.bulksms.data.repository.GroupRepository
import com.example.bulksms.data.repository.HistoryRepository
import com.example.bulksms.data.repository.SettingsRepository
import com.example.bulksms.data.repository.TemplateRepository
import com.example.bulksms.domain.ContactResolver
import com.example.bulksms.domain.SendCoordinator
import com.example.bulksms.domain.SmsSender
import com.example.bulksms.service.SmsNotifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class BulkSmsApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        SmsNotifications.createChannels(this)
    }
}

/** Простой ручной DI-контейнер — приложению не нужен фреймворк вроде Hilt. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val database = AppDatabase.get(appContext)

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val groupRepository = GroupRepository(
        groupDao = database.contactGroupDao(),
        contactDao = database.groupContactDao()
    )
    val templateRepository = TemplateRepository(database.messageTemplateDao())
    val historyRepository = HistoryRepository(database.messageHistoryDao())
    val settingsRepository = SettingsRepository(appContext)

    val smsSender = SmsSender(appContext)
    val contactResolver = ContactResolver(appContext)
    val sendCoordinator = SendCoordinator(appContext, historyRepository)
}
