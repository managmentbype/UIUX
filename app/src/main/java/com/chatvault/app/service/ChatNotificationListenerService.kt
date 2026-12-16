package com.chatvault.app.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.chatvault.app.data.local.AppDatabase
import com.chatvault.app.data.local.BackupPreferences
import com.chatvault.app.data.local.entity.CaptureSource
import com.chatvault.app.data.repository.ChatRepository
import com.chatvault.app.service.parser.ChatParser
import com.chatvault.app.service.parser.WhatsAppNotificationParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ChatNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: ChatRepository
    private val parsers: List<ChatParser> = listOf(WhatsAppNotificationParser())

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(applicationContext)
        val prefs = BackupPreferences(applicationContext)
        repository = ChatRepository(db.chatDao(), prefs)
        VaultForegroundService.start(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val parser = parsers.firstOrNull { sbn.packageName in it.supportedPackages } ?: return

        val parsedMessages = parser.parseNotification(sbn)
        if (parsedMessages.isEmpty()) return

        serviceScope.launch {
            for (msg in parsedMessages) {
                repository.saveCapturedMessage(
                    appPackage = msg.appPackage,
                    chatTitle = msg.chatTitle,
                    senderName = msg.senderName,
                    direction = msg.direction,
                    body = msg.body,
                    timestamp = msg.timestamp,
                    isGroup = msg.isGroup,
                    source = CaptureSource.NLS
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
