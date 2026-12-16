package com.chatvault.app.service.parser

import android.app.Notification
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.chatvault.app.data.local.entity.MessageDirection

class WhatsAppNotificationParser : ChatParser {

    override val supportedPackages: Set<String> = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b"
    )

    override fun parseNotification(sbn: StatusBarNotification): List<ParsedMessage> {
        if (sbn.packageName !in supportedPackages) return emptyList()
        val notification = sbn.notification ?: return emptyList()

        // Ignore group summary notifications that don't carry individual messages
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) {
            return emptyList()
        }

        val extras = notification.extras ?: return emptyList()
        val chatTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: return emptyList()

        val isGroup = extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)
        val results = mutableListOf<ParsedMessage>()

        // Prefer MessagingStyle EXTRA_MESSAGES for bundled/multi-message notifications
        val rawMessages = getParcelableArrayCompat(extras, Notification.EXTRA_MESSAGES)
        if (!rawMessages.isNullOrEmpty()) {
            for (parcelable in rawMessages) {
                val bundle = parcelable as? Bundle ?: continue
                val text = bundle.getCharSequence("text")?.toString()?.trim() ?: continue
                if (text.isEmpty()) continue

                val sender = bundle.getCharSequence("sender")?.toString()?.trim()
                    ?: chatTitle
                val time = bundle.getLong("time", sbn.postTime)

                results.add(
                    ParsedMessage(
                        appPackage = sbn.packageName,
                        chatTitle = chatTitle,
                        senderName = sender,
                        body = text,
                        timestamp = time,
                        isGroup = isGroup,
                        direction = MessageDirection.INCOMING
                    )
                )
            }
            return results
        }

        // Fallback to standard EXTRA_TEXT
        val fallbackText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
        if (!fallbackText.isNullOrEmpty()) {
            results.add(
                ParsedMessage(
                    appPackage = sbn.packageName,
                    chatTitle = chatTitle,
                    senderName = chatTitle,
                    body = fallbackText,
                    timestamp = sbn.postTime,
                    isGroup = isGroup,
                    direction = MessageDirection.INCOMING
                )
            )
        }

        return results
    }

    @Suppress("DEPRECATION")
    private fun getParcelableArrayCompat(extras: Bundle, key: String): Array<Parcelable>? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelableArray(key, Parcelable::class.java)
        } else {
            extras.getParcelableArray(key)
        }
    }
}
