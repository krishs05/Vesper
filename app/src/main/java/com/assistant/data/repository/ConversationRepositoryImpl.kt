package com.assistant.data.repository

import com.assistant.data.local.dao.ConversationDao
import com.assistant.data.local.entity.toDomain
import com.assistant.data.local.entity.toEntity
import com.assistant.domain.model.Message
import com.assistant.domain.repository.ConversationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of ConversationRepository
 */
@Singleton
class ConversationRepositoryImpl @Inject constructor(
    private val conversationDao: ConversationDao
) : ConversationRepository {
    
    override fun getAllMessages(): Flow<List<Message>> {
        return conversationDao.getAllMessages().map { entities ->
            entities.map { it.toDomain() }
        }
    }
    
    override fun getRecentMessages(limit: Int): Flow<List<Message>> {
        return conversationDao.getRecentMessages(limit).map { entities ->
            entities.map { it.toDomain() }
        }
    }
    
    override suspend fun getMessageById(messageId: String): Message? {
        return conversationDao.getMessageById(messageId)?.toDomain()
    }
    
    override suspend fun saveMessage(message: Message) {
        conversationDao.insertMessage(message.toEntity())
    }
    
    override suspend fun saveMessages(messages: List<Message>) {
        conversationDao.insertMessages(messages.map { it.toEntity() })
    }
    
    override suspend fun updateMessage(message: Message) {
        conversationDao.updateMessage(message.toEntity())
    }
    
    override suspend fun deleteMessage(message: Message) {
        conversationDao.deleteMessage(message.toEntity())
    }
    
    override suspend fun clearAllMessages() {
        conversationDao.deleteAllMessages()
    }
    
    override suspend fun getMessageCount(): Int {
        return conversationDao.getMessageCount()
    }
}

