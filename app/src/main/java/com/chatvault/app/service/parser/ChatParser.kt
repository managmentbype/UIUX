package com.chatvault.app.service.parser

import android.service.notification.StatusBarNotification
import com.chatvault.app.data.local.entity.MessageDirection

data class ParsedMessage(
    val appPackage: String,
    val chatTitle: String,
    val senderName: String,
    val body: String,
    val timestamp: Long,
    val isGroup: Boolean,
    val direction: MessageDirection
)

/**
 * Modular parser interface. Phase 1 implements WhatsApp;
 * future phases can plug in Instagram and Snapchat parsers.
 */
interface ChatParser {
    val supportedPackages: Set<String>
    fun parseNotification(sbn: StatusBarNotification): List<ParsedMessage>
}
