package com.assistant.domain.usecase

import android.content.Context
import com.assistant.domain.model.Message
import com.assistant.domain.repository.ConversationRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@Serializable
data class ConversationExport(
    val version: String = "1.0",
    val exportDate: String,
    val messageCount: Int,
    val messages: List<ExportedMessage>
)

@Serializable
data class ExportedMessage(
    val id: String,
    val content: String,
    val role: String,
    val timestamp: Long
)

class ExportConversationUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val conversationRepository: ConversationRepository
) {
    private val json = Json { prettyPrint = true }

    suspend fun exportToJson(): Result<File> {
        return try {
            // Get all messages
            val messages = conversationRepository.getAllMessages().first()

            // Convert to exportable format
            val exportedMessages = messages.map { message ->
                ExportedMessage(
                    id = message.id,
                    content = message.content,
                    role = message.role.name,
                    timestamp = message.timestamp
                )
            }

            // Create export object
            val export = ConversationExport(
                exportDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    .format(Date()),
                messageCount = messages.size,
                messages = exportedMessages
            )

            // Serialize to JSON
            val jsonString = json.encodeToString(export)

            // Save to file
            val fileName = "vesper_conversation_${System.currentTimeMillis()}.json"
            val file = File(context.getExternalFilesDir(null), fileName)
            file.writeText(jsonString)

            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportToMarkdown(): Result<File> {
        return try {
            // Get all messages
            val messages = conversationRepository.getAllMessages().first()

            // Build markdown
            val markdown = buildString {
                appendLine("# Vesper Conversation Export")
                appendLine()
                appendLine("**Exported:** ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}")
                appendLine("**Messages:** ${messages.size}")
                appendLine()
                appendLine("---")
                appendLine()

                messages.forEach { message ->
                    val role = when (message.role.name) {
                        "USER" -> "You"
                        "ASSISTANT" -> "Vesper"
                        else -> message.role.name
                    }

                    val timestamp = SimpleDateFormat("HH:mm", Locale.getDefault())
                        .format(Date(message.timestamp))

                    appendLine("### $role ($timestamp)")
                    appendLine()
                    appendLine(message.content)
                    appendLine()
                    appendLine("---")
                    appendLine()
                }
            }

            // Save to file
            val fileName = "vesper_conversation_${System.currentTimeMillis()}.md"
            val file = File(context.getExternalFilesDir(null), fileName)
            file.writeText(markdown)

            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
