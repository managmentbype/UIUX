package com.chatvault.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "conversations",
    indices = [
        Index(value = ["app_package", "normalized_title"], unique = true)
    ]
)
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "app_package")
    val appPackage: String,

    @ColumnInfo(name = "chat_title")
    val chatTitle: String,

    @ColumnInfo(name = "normalized_title")
    val normalizedTitle: String,

    @ColumnInfo(name = "is_group")
    val isGroup: Boolean = false,

    @ColumnInfo(name = "last_message_preview")
    val lastMessagePreview: String = "",

    @ColumnInfo(name = "last_message_ts")
    val lastMessageTimestamp: Long = 0L
)
