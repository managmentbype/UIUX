package com.chatvault.app.data.repository

import com.chatvault.app.data.local.BackupPreferences
import com.chatvault.app.data.local.dao.ChatDao
import com.chatvault.app.data.local.entity.CaptureSource
import com.chatvault.app.data.local.entity.ConversationEntity
import com.chatvault.app.data.local.entity.MessageDirection
import com.chatvault.app.data.local.entity.MessageEntity
import com.chatvault.app.data.local.entity.WhitelistedContactEntity
import java.security.MessageDigest

class ChatRepository(
    private val chatDao: ChatDao,
    private val prefs: BackupPreferences
) {

    suspend fun saveCapturedMessage(
        appPackage: String,
        chatTitle: String,
        senderName: String,
        direction: MessageDirection,
        body: String,
        timestamp: Long,
        isGroup: Boolean,
        source: CaptureSource
    ) {
        val cleanTitle = chatTitle.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isEmpty() || cleanBody.isEmpty()) return

        val normalizedTitle = normalize(cleanTitle)

        // Selective Contact Filter check
        if (!prefs.backupAllChats && !chatDao.isContactWhitelisted(normalizedTitle)) {
            return
        }

        val conversationId = getOrCreateConversation(
            appPackage = appPackage,
            chatTitle = cleanTitle,
            normalizedTitle = normalizedTitle,
            isGroup = isGroup,
            preview = cleanBody,
            timestamp = timestamp
        )

        // Delete Protection: Never overwrite saved text with "This message was deleted"
        if (isDeletedPlaceholder(cleanBody)) {
            val latest = chatDao.getLatestActiveMessage(conversationId, MessageDirection.INCOMING)
            if (latest != null) {
                chatDao.markMessageDeletedRemotely(latest.id)
            }
            return
        }

        val hash = computeMessageHash(
            appPackage = appPackage,
            normalizedTitle = normalizedTitle,
            direction = direction,
            normalizedBody = normalize(cleanBody),
            timestamp = timestamp
        )

        val entity = MessageEntity(
            conversationId = conversationId,
            senderName = senderName.trim().ifEmpty { cleanTitle },
            direction = direction,
            body = cleanBody,
            timestamp = timestamp,
            isDeletedRemotely = false,
            source = source,
            messageHash = hash
        )

        chatDao.insertMessage(entity)
    }

    suspend fun addWhitelistedContact(displayName: String) {
        val clean = displayName.trim()
        if (clean.isEmpty()) return
        chatDao.insertWhitelistedContact(
            WhitelistedContactEntity(
                displayName = clean,
                normalizedName = normalize(clean)
            )
        )
    }

    private suspend fun getOrCreateConversation(
        appPackage: String,
        chatTitle: String,
        normalizedTitle: String,
        isGroup: Boolean,
        preview: String,
        timestamp: Long
    ): Long {
        val existing = chatDao.getConversation(appPackage, normalizedTitle)
        if (existing != null) {
            if (timestamp >= existing.lastMessageTimestamp) {
                chatDao.updateConversation(
                    existing.copy(
                        lastMessagePreview = preview.take(120),
                        lastMessageTimestamp = timestamp
                    )
                )
            }
            return existing.id
        }

        val insertedId = chatDao.insertConversation(
            ConversationEntity(
                appPackage = appPackage,
                chatTitle = chatTitle,
                normalizedTitle = normalizedTitle,
                isGroup = isGroup,
                lastMessagePreview = preview.take(120),
                lastMessageTimestamp = timestamp
            )
        )

        return if (insertedId != -1L) {
            insertedId
        } else {
            chatDao.getConversation(appPackage, normalizedTitle)?.id ?: 0L
        }
    }

    private fun isDeletedPlaceholder(text: String): Boolean {
        val lower = text.lowercase()
        return lower == "this message was deleted" ||
            lower == "you deleted this message" ||
            lower == "this message was deleted."
    }

    private fun computeMessageHash(
        appPackage: String,
        normalizedTitle: String,
        direction: MessageDirection,
        normalizedBody: String,
        timestamp: Long
    ): String {
        val timeBucket = timestamp / 10_000L // 10-second deduplication window
        val raw = "$appPackage|$normalizedTitle|${direction.name}|$normalizedBody|$timeBucket"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun normalize(input: String): String {
        return input.trim().lowercase().replace(Regex("\\s+"), " ")
    }
}
