package com.assistant.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.assistant.domain.model.Message
import com.assistant.domain.model.MessageMetadata
import com.assistant.domain.model.MessageRole

/**
 * Room entity for storing conversation messages
 */
@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey
    val id: String,
    val content: String,
    val role: String,
    val timestamp: Long,
    val hasAction: Boolean = false,
    val actionExecuted: Boolean = false,
    val retrievedContextJson: String? = null,
    val tokensUsed: Int = 0
)

/**
 * Convert entity to domain model
 */
fun ConversationEntity.toDomain(): Message {
    return Message(
        id = id,
        content = content,
        role = MessageRole.valueOf(role),
        timestamp = timestamp,
        metadata = MessageMetadata(
            hasAction = hasAction,
            actionExecuted = actionExecuted,
            tokensUsed = tokensUsed
        )
    )
}

/**
 * Convert domain model to entity
 */
fun Message.toEntity(): ConversationEntity {
    return ConversationEntity(
        id = id,
        content = content,
        role = role.name,
        timestamp = timestamp,
        hasAction = metadata?.hasAction ?: false,
        actionExecuted = metadata?.actionExecuted ?: false,
        tokensUsed = metadata?.tokensUsed ?: 0
    )
}

