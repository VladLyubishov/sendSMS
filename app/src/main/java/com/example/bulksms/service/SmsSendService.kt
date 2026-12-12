package com.example.bulksms.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.bulksms.BulkSmsApp
import com.example.bulksms.R
import com.example.bulksms.data.model.MessageStatus
import com.example.bulksms.data.model.SendSettings
import com.example.bulksms.data.repository.HistoryRepository
import com.example.bulksms.data.repository.SettingsRepository
import com.example.bulksms.domain.SmsSender
import com.example.bulksms.ui.MainActivity
import com.example.bulksms.util.PermissionHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Foreground Service, который последовательно отправляет поставленные в очередь SMS.
 *
 * - Между сообщениями выдерживается пауза (5+ секунд, по настройкам).
 * - Каждые [SendSettings.batchSize] сообщений — длинная пауза, чтобы не превысить
 *   системный лимит Android (30 SMS за 30 минут).
 * - Прогресс виден в постоянном уведомлении, оттуда же отправку можно остановить.
 */
class SmsSendService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val queue = ArrayDeque<LongArray>()
    private var working = false
    private var workerJob: Job? = null
    private var foregroundStarted = false
    private val stopRequested = AtomicBoolean(false)
    private val finished = AtomicBoolean(false)

    private var wakeLock: PowerManager.WakeLock? = null
    private var totalAccepted = 0
    private var totalErrors = 0

    private lateinit var historyRepository: HistoryRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var smsSender: SmsSender
    private lateinit var notificationManager: NotificationManager

    override fun onCreate() {
        super.onCreate()
        val container = (application as BulkSmsApp).container
        historyRepository = container.historyRepository
        settingsRepository = container.settingsRepository
        smsSender = container.smsSender
        notificationManager = getSystemService(NotificationManager::class.java)
        SmsNotifications.createChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            val wasRunning = workerJob?.isActive == true
            stopRequested.set(true)
            synchronized(lock) { queue.clear() }
            workerJob?.cancel()
            if (wasRunning) {
                updateNotification("Остановка…")
            } else {
                stopSelf()
            }
            return START_NOT_STICKY
        }

        val ids = intent?.getLongArrayExtra(EXTRA_IDS)
            ?.filter { it > 0L }
            ?.toLongArray()
            ?: LongArray(0)

        if (ids.isEmpty()) {
            stopSelf()
            return START_NOT_STICKY
        }

        stopRequested.set(false)
        finished.set(false)

        if (!foregroundStarted) {
            startForegroundCompat(buildNotification("В очереди: ${ids.size}"))
            foregroundStarted = true
        }
        acquireWakeLock()

        synchronized(lock) {
            queue.addLast(ids)
            if (!working) {
                working = true
                workerJob = serviceScope.launch { workLoop() }
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun workLoop() {
        try {
            while (true) {
                val batch = synchronized(lock) {
                    if (stopRequested.get()) null else queue.removeFirstOrNull()
                } ?: break
                processBatch(batch)
            }
        } catch (_: CancellationException) {
            // Отправка остановлена пользователем или системой.
        } finally {
            synchronized(lock) { working = false }
            if (stopRequested.get()) {
                // Помечаем как ошибочные все сообщения, которые не успели уйти,
                // включая пачки, ещё стоявшие в очереди.
                withContext(NonCancellable) {
                    historyRepository.failAllPending("Отправка отменена")
                }
            }
            finishOrContinue()
        }
    }

    private suspend fun processBatch(ids: LongArray) {
        val settings = settingsRepository.settings.value
        val batchSize = settings.batchSize.coerceIn(1, SendSettings.MAX_BATCH_SIZE)
        val chunks = ids.toList().chunked(batchSize)
        var processed = 0

        try {
            chunks.forEachIndexed { chunkIndex, chunk ->
                chunk.forEachIndexed { indexInChunk, id ->
                    if (stopRequested.get()) throw CancellationException("Остановлено")

                    val message = historyRepository.getById(id)
                    if (message != null && message.status == MessageStatus.PENDING) {
                        when (val result = smsSender.send(message)) {
                            is SmsSender.SendResult.Success -> totalAccepted++
                            is SmsSender.SendResult.Failure -> {
                                historyRepository.markFailed(id, result.error)
                                totalErrors++
                            }
                        }
                    }

                    processed++
                    if (processed % 5 == 0 || processed == ids.size) {
                        updateNotification("Отправлено $processed из ${ids.size}")
                    }

                    val lastInChunk = indexInChunk == chunk.lastIndex
                    val lastOverall = chunkIndex == chunks.lastIndex && lastInChunk
                    if (!lastOverall) {
                        if (lastInChunk) {
                            updateNotification(
                                "Пауза между пакетами (${settings.batchPauseMinutes} мин)…"
                            )
                            delay(settings.batchPauseMillis)
                        } else {
                            delay(settings.nextDelayMillis())
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) {
                val remaining = ids.drop(processed)
                if (remaining.isNotEmpty()) {
                    historyRepository.failPending(remaining, "Отправка отменена")
                    totalErrors += remaining.size
                }
            }
            throw e
        }
    }

    private fun finishOrContinue() {
        val shouldStop: Boolean
        synchronized(lock) {
            if (queue.isNotEmpty()) {
                shouldStop = false
                if (!working && !stopRequested.get()) {
                    working = true
                    workerJob = serviceScope.launch { workLoop() }
                }
            } else {
                working = false
                shouldStop = finished.compareAndSet(false, true)
            }
        }
        if (shouldStop) stopEverything()
    }

    private fun stopEverything() {
        releaseWakeLock()
        postSummaryNotification()
        stopForeground(STOP_FOREGROUND_REMOVE)
        foregroundStarted = false
        stopSelf()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                SmsNotifications.ID_PROGRESS,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(SmsNotifications.ID_PROGRESS, notification)
        }
    }

    private fun buildNotification(text: String): Notification {
        val builder = Notification.Builder(this, SmsNotifications.CHANNEL_SENDING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Отправка SMS")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent())
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_stop),
                    "Остановить",
                    stopActionIntent()
                ).build()
            )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        return builder.build()
    }

    private fun updateNotification(text: String) {
        if (!foregroundStarted) return
        if (!PermissionHelper.hasNotifications(this)) return
        notificationManager.notify(SmsNotifications.ID_PROGRESS, buildNotification(text))
    }

    private fun postSummaryNotification() {
        if (!PermissionHelper.hasNotifications(this)) return
        if (totalAccepted == 0 && totalErrors == 0) return

        val text = buildString {
            append("Передано оператору: $totalAccepted")
            if (totalErrors > 0) append(", ошибок: $totalErrors")
        }
        val notification = Notification.Builder(this, SmsNotifications.CHANNEL_RESULTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Отправка завершена")
            .setContentText(text)
            .setContentIntent(contentIntent())
            .setAutoCancel(true)
            .build()
        notificationManager.notify(SmsNotifications.ID_RESULT, notification)
    }

    private fun contentIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun stopActionIntent(): PendingIntent {
        val intent = Intent(this, SmsSendService::class.java).setAction(ACTION_STOP)
        return PendingIntent.getService(
            this,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(PowerManager::class.java) ?: return
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "BulkSms:SmsSend"
        ).apply {
            setReferenceCounted(false)
            acquire(WAKE_LOCK_TIMEOUT_MS)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { lock ->
            if (lock.isHeld) lock.release()
        }
        wakeLock = null
    }

    override fun onDestroy() {
        stopRequested.set(true)
        serviceScope.cancel()
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_SEND_BATCH = "com.example.bulksms.action.SEND_BATCH"
        const val ACTION_STOP = "com.example.bulksms.action.STOP"
        const val EXTRA_IDS = "extra_message_ids"

        /** Запас на длинные очереди; блокировка автоматически снимется по таймауту. */
        private const val WAKE_LOCK_TIMEOUT_MS = 12L * 60L * 60L * 1000L

        fun start(context: Context, ids: LongArray) {
            val intent = Intent(context, SmsSendService::class.java).apply {
                action = ACTION_SEND_BATCH
                putExtra(EXTRA_IDS, ids)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
