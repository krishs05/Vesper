package com.assistant.domain.usecase

import com.assistant.domain.model.Message
import com.assistant.domain.model.MessageRole
import com.assistant.domain.repository.ConversationRepository
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject

class ImportConversationUseCase @Inject constructor(
    private val conversationRepository: ConversationRepository
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun importFromJson(file: File, clearExisting: Boolean = false): Result<Int> {
        return try {
            // Read and parse JSON
            val jsonString = file.readText()
            val export = json.decodeFromString<ConversationExport>(jsonString)

            // Clear existing messages if requested
            if (clearExisting) {
                // This would need to be implemented in repository
                // conversationRepository.clearAllMessages()
            }

            // Convert and save messages
            var importedCount = 0
            export.messages.forEach { exportedMessage ->
                val message = Message(
                    id = exportedMessage.id,
                    content = exportedMessage.content,
                    role = MessageRole.valueOf(exportedMessage.role),
                    timestamp = exportedMessage.timestamp
                )

                conversationRepository.saveMessage(message)
                importedCount++
            }

            Result.success(importedCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
