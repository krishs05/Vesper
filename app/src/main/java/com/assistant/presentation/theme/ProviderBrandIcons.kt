package com.assistant.presentation.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.assistant.domain.model.ProviderType

/**
 * Custom SVG Vector Brand Icons for Anthropic, OpenAI, Gemini, Moonshot, DeepSeek, Meta, and Local GGUF.
 */
object ProviderBrandIcons {

    // Anthropic Starburst Vector SVG
    val AnthropicIcon: ImageVector by lazy {
        ImageVector.Builder(
            name = "AnthropicIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color(0xFFD97706))) { // Terracotta / Amber
                moveTo(12f, 2f)
                lineTo(13.8f, 9.2f)
                lineTo(21f, 7.5f)
                lineTo(15.5f, 12f)
                lineTo(21f, 16.5f)
                lineTo(13.8f, 14.8f)
                lineTo(12f, 22f)
                lineTo(10.2f, 14.8f)
                lineTo(3f, 16.5f)
                lineTo(8.5f, 12f)
                lineTo(3f, 7.5f)
                lineTo(10.2f, 9.2f)
                close()
            }
        }.build()
    }

    // OpenAI Spiral Gear Vector SVG
    val OpenAiIcon: ImageVector by lazy {
        ImageVector.Builder(
            name = "OpenAiIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color(0xFF10A37F))) { // OpenAI Emerald
                moveTo(12f, 3f)
                curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
                curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
                curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
                curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
                close()
                moveTo(12f, 5f)
                curveTo(15.87f, 5f, 19f, 8.13f, 19f, 12f)
                curveTo(19f, 15.87f, 15.87f, 19f, 12f, 19f)
                curveTo(8.13f, 19f, 5f, 15.87f, 5f, 12f)
                curveTo(5f, 8.13f, 8.13f, 5f, 12f, 5f)
                close()
                moveTo(12f, 8f)
                curveTo(9.79f, 8f, 8f, 9.79f, 8f, 12f)
                curveTo(8f, 14.21f, 9.79f, 16f, 12f, 16f)
                curveTo(14.21f, 16f, 16f, 14.21f, 16f, 12f)
                curveTo(16f, 9.79f, 14.21f, 8f, 12f, 8f)
                close()
            }
        }.build()
    }

    // Google Gemini Sparkle Vector SVG
    val GeminiIcon: ImageVector by lazy {
        ImageVector.Builder(
            name = "GeminiIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color(0xFF4285F4))) { // Google Blue
                moveTo(12f, 2f)
                curveTo(12f, 7.52f, 16.48f, 12f, 22f, 12f)
                curveTo(16.48f, 12f, 12f, 16.48f, 12f, 22f)
                curveTo(12f, 16.48f, 7.52f, 12f, 2f, 12f)
                curveTo(7.52f, 12f, 12f, 7.52f, 12f, 2f)
                close()
            }
        }.build()
    }

    // Moonshot Kimi Hex Vector SVG
    val MoonshotIcon: ImageVector by lazy {
        ImageVector.Builder(
            name = "MoonshotIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color(0xFF6366F1))) { // Moonshot Purple
                moveTo(12f, 2f)
                lineTo(20.66f, 7f)
                lineTo(20.66f, 17f)
                lineTo(12f, 22f)
                lineTo(3.34f, 17f)
                lineTo(3.34f, 7f)
                close()
                moveTo(12f, 6f)
                lineTo(6.5f, 9.5f)
                lineTo(6.5f, 14.5f)
                lineTo(12f, 18f)
                lineTo(17.5f, 14.5f)
                lineTo(17.5f, 9.5f)
                close()
            }
        }.build()
    }
}

@Composable
fun ProviderIcon(
    providerType: ProviderType?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified
) {
    val icon = when (providerType) {
        ProviderType.ANTHROPIC -> ProviderBrandIcons.AnthropicIcon
        ProviderType.OPENAI -> ProviderBrandIcons.OpenAiIcon
        ProviderType.GEMINI -> ProviderBrandIcons.GeminiIcon
        ProviderType.MOONSHOT -> ProviderBrandIcons.MoonshotIcon
        else -> Icons.Default.SmartToy
    }

    Icon(
        imageVector = icon,
        contentDescription = providerType?.displayName ?: "AI Model",
        modifier = modifier,
        tint = if (providerType == null) Color.White else Color.Unspecified
    )
}
