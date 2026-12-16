package com.chatvault.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.chatvault.app.data.local.entity.ConversationEntity
import com.chatvault.app.data.local.entity.MessageDirection
import com.chatvault.app.data.local.entity.MessageEntity
import com.chatvault.app.data.local.entity.WhitelistedContactEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {

    @Query("SELECT * FROM conversations ORDER BY last_message_ts DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query(
        "SELECT * FROM conversations WHERE app_package = :appPackage AND normalized_title = :normalizedTitle LIMIT 1"
    )
    suspend fun getConversation(appPackage: String, normalizedTitle: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertConversation(conversation: ConversationEntity): Long

    @Update
    suspend fun updateConversation(conversation: ConversationEntity)

    @Query("SELECT * FROM messages WHERE conversation_id = :conversationId ORDER BY timestamp ASC")
    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Query(
        """
        SELECT * FROM messages 
        WHERE conversation_id = :conversationId 
          AND direction = :direction 
          AND is_deleted_remotely = 0
        ORDER BY timestamp DESC 
        LIMIT 1
        """
    )
    suspend fun getLatestActiveMessage(
        conversationId: Long,
        direction: MessageDirection = MessageDirection.INCOMING
    ): MessageEntity?

    @Query("UPDATE messages SET is_deleted_remotely = 1 WHERE id = :messageId")
    suspend fun markMessageDeletedRemotely(messageId: Long)

    @Query("SELECT COUNT(*) FROM messages")
    suspend fun getTotalMessageCount(): Int

    // Selective Contact Filter
    @Query("SELECT * FROM whitelisted_contacts ORDER BY display_name ASC")
    fun observeWhitelistedContacts(): Flow<List<WhitelistedContactEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM whitelisted_contacts WHERE normalized_name = :normalizedName)")
    suspend fun isContactWhitelisted(normalizedName: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWhitelistedContact(contact: WhitelistedContactEntity): Long

    @Query("DELETE FROM whitelisted_contacts WHERE id = :id")
    suspend fun removeWhitelistedContact(id: Long)
}
