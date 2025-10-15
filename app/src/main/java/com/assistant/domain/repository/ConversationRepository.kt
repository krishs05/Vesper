package com.assistant.domain.repository

import com.assistant.domain.model.Message
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for conversation management
 */
interface ConversationRepository {
    fun getAllMessages(): Flow<List<Message>>
    fun getRecentMessages(limit: Int): Flow<List<Message>>
    suspend fun getMessageById(messageId: String): Message?
    suspend fun saveMessage(message: Message)
    suspend fun saveMessages(messages: List<Message>)
    suspend fun updateMessage(message: Message)
    suspend fun deleteMessage(message: Message)
    suspend fun clearAllMessages()
    suspend fun getMessageCount(): Int
}

