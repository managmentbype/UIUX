package com.chatvault.app.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.chatvault.app.data.local.AppDatabase
import com.chatvault.app.data.local.BackupPreferences
import com.chatvault.app.data.local.entity.CaptureSource
import com.chatvault.app.data.local.entity.MessageDirection
import com.chatvault.app.data.repository.ChatRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class WhatsAppAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: ChatRepository

    private var lastDraftText: String = ""
    private var currentChatTitle: String = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        val db = AppDatabase.getInstance(applicationContext)
        val prefs = BackupPreferences(applicationContext)
        repository = ChatRepository(db.chatDao(), prefs)
        VaultForegroundService.start(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg != "com.whatsapp" && pkg != "com.whatsapp.w4b") return

        val root = rootInActiveWindow ?: return

        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> {
                val source = event.source ?: return
                if (source.className?.toString() == "android.widget.EditText") {
                    lastDraftText = source.text?.toString()?.trim().orEmpty()
                }
            }

            AccessibilityEvent.TYPE_VIEW_CLICKED -> {
                val source = event.source ?: return
                val desc = source.contentDescription?.toString()?.lowercase().orEmpty()
                if (desc.contains("send") && lastDraftText.isNotEmpty()) {
                    val title = extractChatTitle(root).ifEmpty { currentChatTitle }
                    val outgoingText = lastDraftText
                    lastDraftText = ""
                    if (title.isNotEmpty()) {
                        saveMessageAsync(
                            pkg = pkg,
                            chatTitle = title,
                            senderName = "Me",
                            direction = MessageDirection.OUTGOING,
                            body = outgoingText
                        )
                    }
                }
            }

            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                val title = extractChatTitle(root)
                if (title.isNotEmpty()) {
                    currentChatTitle = title
                    scanVisibleBubbles(root, pkg, title)
                }
            }
        }
    }

    private fun extractChatTitle(root: AccessibilityNodeInfo): String {
        val titleNodes = root.findAccessibilityNodeInfosByViewId("com.whatsapp:id/conversation_contact_name")
        if (!titleNodes.isNullOrEmpty()) {
            return titleNodes[0].text?.toString()?.trim().orEmpty()
        }
        return ""
    }

    private fun scanVisibleBubbles(root: AccessibilityNodeInfo, pkg: String, chatTitle: String) {
        val screenWidth = resources.displayMetrics.widthPixels
        val messageNodes = root.findAccessibilityNodeInfosByViewId("com.whatsapp:id/message_text")
        if (messageNodes.isNullOrEmpty()) return

        for (node in messageNodes) {
            val body = node.text?.toString()?.trim() ?: continue
            if (body.isEmpty()) continue

            val bounds = Rect()
            node.getBoundsInScreen(bounds)

            // Right-aligned bubbles (centerX > 52% of screen width) are outgoing; left-aligned are incoming
            val isOutgoing = bounds.centerX() > (screenWidth * 0.52f)
            val direction = if (isOutgoing) MessageDirection.OUTGOING else MessageDirection.INCOMING
            val sender = if (isOutgoing) "Me" else chatTitle

            saveMessageAsync(
                pkg = pkg,
                chatTitle = chatTitle,
                senderName = sender,
                direction = direction,
                body = body
            )
        }
    }

    private fun saveMessageAsync(
        pkg: String,
        chatTitle: String,
        senderName: String,
        direction: MessageDirection,
        body: String
    ) {
        val now = System.currentTimeMillis()
        serviceScope.launch {
            repository.saveCapturedMessage(
                appPackage = pkg,
                chatTitle = chatTitle,
                senderName = senderName,
                direction = direction,
                body = body,
                timestamp = now,
                isGroup = false,
                source = CaptureSource.ACCESSIBILITY
            )
        }
    }

    override fun onInterrupt() {
        // Required override
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
