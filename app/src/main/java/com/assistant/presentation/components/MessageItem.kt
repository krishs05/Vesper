package com.assistant.presentation.chat

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.assistant.domain.model.Message
import com.assistant.domain.model.MessageRole
import com.assistant.presentation.theme.AssistantMessageBubbleDark
import com.assistant.presentation.theme.AssistantMessageBubbleLight
import com.assistant.presentation.theme.BrandAccent
import com.assistant.presentation.theme.BrandPrimary
import com.assistant.presentation.theme.BrandSecondary
import com.assistant.presentation.theme.UserMessageBubble
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Modern message item component with enhanced styling
 */
@Composable
fun MessageItem(
    message: Message,
    onSpeakClick: () -> Unit = {},
    onCopyClick: () -> Unit = {},
    onRetryClick: () -> Unit = {}
) {
    val isUser = message.role == MessageRole.USER
    val isAssistant = message.role == MessageRole.ASSISTANT

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .animateContentSize(
                animationSpec = tween(
                    durationMillis = 300,
                    easing = LinearOutSlowInEasing
                )
            ),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (isAssistant) {
            // AI Avatar
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(BrandPrimary, BrandSecondary)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = "AI",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
        }

        // Message bubble
        Surface(
            color = when {
                isUser -> Color.Transparent
                isAssistant -> if (MaterialTheme.colorScheme.surface.luminance() > 0.5)
                    AssistantMessageBubbleLight
                else
                    AssistantMessageBubbleDark
                else -> MaterialTheme.colorScheme.surfaceVariant
            },
            shape = RoundedCornerShape(
                topStart = if (isUser) 20.dp else 6.dp,
                topEnd = if (isUser) 6.dp else 20.dp,
                bottomStart = 20.dp,
                bottomEnd = 20.dp
            ),
            border = if (!isUser) {
                BorderStroke(
                    width = 1.dp,
                    color = if (MaterialTheme.colorScheme.surface.luminance() > 0.5)
                        Color(0x1F000000)
                    else
                        Color(0x28FFFFFF)
                )
            } else null,
            shadowElevation = if (isUser) 6.dp else 2.dp,
            modifier = Modifier
                .widthIn(max = 290.dp)
                .then(
                    if (isUser) {
                        Modifier.background(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFF6366F1), Color(0xFF7C3AED))
                            ),
                            shape = RoundedCornerShape(
                                topStart = 20.dp,
                                topEnd = 6.dp,
                                bottomStart = 20.dp,
                                bottomEnd = 20.dp
                            )
                        )
                    } else Modifier
                )
        ) {
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                // Header with role and speak button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (message.role) {
                            MessageRole.USER -> "You"
                            MessageRole.ASSISTANT -> "Vesper"
                            MessageRole.SYSTEM -> "System"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isUser -> Color.White.copy(alpha = 0.9f)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onCopyClick,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = "Copy text",
                                modifier = Modifier.size(14.dp),
                                tint = if (isUser) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }

                        if (isAssistant) {
                            IconButton(
                                onClick = onRetryClick,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Retry",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }

                            IconButton(
                                onClick = onSpeakClick,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Speak",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Message content
                FormattedMessageContent(
                    content = message.content,
                    isUser = isUser,
                    onCopyCode = { onCopyClick() }
                )

                // Streaming indicator
                if (message.isStreaming) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp)),
                        color = if (isUser) Color.White.copy(alpha = 0.7f) else BrandPrimary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Timestamp
                Text(
                    text = formatTimestamp(message.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isUser -> Color.White.copy(alpha = 0.7f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    }
                )

                // Action indicator with enhanced styling
                if (message.metadata?.hasAction == true) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = if (message.metadata.actionExecuted)
                            BrandAccent.copy(alpha = 0.15f)
                        else
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (message.metadata.actionExecuted) "✓ Action completed" else "⚡ Action ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (message.metadata.actionExecuted)
                                BrandAccent
                            else
                                MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (isUser) {
            Spacer(modifier = Modifier.width(8.dp))

            // User Avatar
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(BrandPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "You",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// Extension to calculate color luminance
private fun Color.luminance(): Float {
    return (0.299f * red + 0.587f * green + 0.114f * blue)
}

private fun formatTimestamp(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60_000 -> "Just now"
        diff < 3600_000 -> "${diff / 60_000}m ago"
        diff < 86400_000 -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
        else -> SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(timestamp))
    }
}

private sealed class TextPart {
    data class NormalText(val text: String) : TextPart()
    data class CodeBlock(val language: String, val code: String) : TextPart()
}

@Composable
fun FormattedMessageContent(
    content: String,
    isUser: Boolean,
    onCopyCode: () -> Unit = {}
) {
    if (!content.contains("```")) {
        Text(
            text = content,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
        )
        return
    }

    val parts = androidx.compose.runtime.remember(content) { parseMarkdownCodeBlocks(content) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        parts.forEach { part ->
            when (part) {
                is TextPart.NormalText -> {
                    if (part.text.isNotBlank()) {
                        Text(
                            text = part.text.trim(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                is TextPart.CodeBlock -> {
                    CodeBlockCard(
                        language = part.language,
                        code = part.code,
                        onCopyCode = onCopyCode
                    )
                }
            }
        }
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    onCopyCode: () -> Unit
) {
    Surface(
        color = Color(0xFF1E1E2E),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Color(0xFF313244)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF181825))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.ifBlank { "CODE" }.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFCDD6F4),
                    fontFamily = FontFamily.Monospace
                )
                IconButton(
                    onClick = onCopyCode,
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = "Copy code",
                        tint = Color(0xFFA6ADC8),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = code.trim(),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFA6E3A1),
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

private fun parseMarkdownCodeBlocks(content: String): List<TextPart> {
    val parts = mutableListOf<TextPart>()
    val codeRegex = Regex("```(\\w*)\\n?([\\s\\S]*?)```")
    var lastIndex = 0

    for (match in codeRegex.findAll(content)) {
        if (match.range.first > lastIndex) {
            val textBefore = content.substring(lastIndex, match.range.first)
            parts.add(TextPart.NormalText(textBefore))
        }
        val lang = match.groupValues[1].trim()
        val code = match.groupValues[2]
        parts.add(TextPart.CodeBlock(lang, code))
        lastIndex = match.range.last + 1
    }

    if (lastIndex < content.length) {
        parts.add(TextPart.NormalText(content.substring(lastIndex)))
    }

    return parts
}

