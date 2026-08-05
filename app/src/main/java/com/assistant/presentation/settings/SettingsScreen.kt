package com.assistant.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Note
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.assistant.R

/**
 * Settings screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToModelManagement: () -> Unit,
    onNavigateToApiSettings: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val exportImportState by viewModel.exportImportState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Handle export/import state changes
    LaunchedEffect(exportImportState) {
        when (val currentState = exportImportState) {
            is ExportImportState.ExportSuccess -> {
                // Share the exported file
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    currentState.file
                )
                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = if (currentState.file.extension == "json") "application/json" else "text/markdown"
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(android.content.Intent.createChooser(shareIntent, "Share Conversation"))
                viewModel.clearExportImportState()
            }
            is ExportImportState.ImportSuccess -> {
                snackbarHostState.showSnackbar("Successfully imported ${currentState.messageCount} messages")
                viewModel.clearExportImportState()
            }
            is ExportImportState.Error -> {
                snackbarHostState.showSnackbar("Error: ${currentState.message}")
                viewModel.clearExportImportState()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Voice Settings
            item {
                SettingsSectionHeader(stringResource(R.string.voice_settings))
            }

            item {
                SettingsSlider(
                    title = "Speech Rate",
                    value = state.speechRate,
                    onValueChange = { viewModel.updateSpeechRate(it) },
                    valueRange = 0.5f..2.0f
                )
            }

            item {
                SettingsSwitch(
                    title = "Auto-speak responses",
                    checked = state.autoSpeak,
                    onCheckedChange = { viewModel.toggleAutoSpeak() }
                )
            }

            item {
                SettingsVoiceSelector(
                    selectedVoice = state.selectedVoiceName ?: "Default Engine Voice",
                    onSelectDefault = { viewModel.updateSelectedVoiceName("") }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            // AI Settings
            item {
                SettingsSectionHeader(stringResource(R.string.ai_settings))
            }

            item {
                SettingsSlider(
                    title = "Response Creativity",
                    value = state.temperature,
                    onValueChange = { viewModel.updateTemperature(it) },
                    valueRange = 0f..1f
                )
            }

            item {
                SettingsSlider(
                    title = "Conversation History",
                    value = state.conversationHistorySize.toFloat(),
                    onValueChange = { viewModel.updateConversationHistorySize(it.toInt()) },
                    valueRange = 1f..20f,
                    steps = 18
                )
            }

            item {
                SettingsButton(
                    title = "Cloud AI & API Keys (OpenAI, Anthropic, Gemini)",
                    icon = Icons.Default.Key,
                    onClick = onNavigateToApiSettings
                )
            }

            item {
                SettingsButton(
                    title = "Local GGUF Models",
                    icon = Icons.Default.Memory,
                    onClick = onNavigateToModelManagement
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            // Data Sources
            item {
                SettingsSectionHeader(stringResource(R.string.data_sources))
            }

            item {
                SettingsSwitch(
                    title = "Access Calendar",
                    checked = state.enableCalendar,
                    onCheckedChange = { viewModel.toggleCalendar() },
                    icon = Icons.Default.CalendarToday
                )
            }

            item {
                SettingsSwitch(
                    title = "Access Contacts",
                    checked = state.enableContacts,
                    onCheckedChange = { viewModel.toggleContacts() },
                    icon = Icons.Default.Contacts
                )
            }

            item {
                SettingsSwitch(
                    title = "Access Notes",
                    checked = state.enableNotes,
                    onCheckedChange = { viewModel.toggleNotes() },
                    icon = Icons.AutoMirrored.Filled.Note
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            // Conversation Backup
            item {
                SettingsSectionHeader("Conversation Backup")
            }

            item {
                SettingsButton(
                    title = "Export to JSON",
                    icon = Icons.Default.FileDownload,
                    onClick = { viewModel.exportConversationToJson() },
                    isLoading = exportImportState is ExportImportState.Loading
                )
            }

            item {
                SettingsButton(
                    title = "Export to Markdown",
                    icon = Icons.Default.Download,
                    onClick = { viewModel.exportConversationToMarkdown() },
                    isLoading = exportImportState is ExportImportState.Loading
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            // Actions
            item {
                SettingsSectionHeader("Actions")
            }

            item {
                SettingsButton(
                    title = stringResource(R.string.clear_history),
                    icon = Icons.Default.Delete,
                    onClick = { viewModel.clearHistory() }
                )
            }

            item {
                SettingsButton(
                    title = "Re-index Data",
                    icon = Icons.Default.Sync,
                    onClick = { viewModel.reindexData() }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            // About
            item {
                SettingsSectionHeader("About")
            }

            item {
                SettingsInfoItem(
                    title = "Version",
                    value = "0.065 (alpha)"
                )
            }

            item {
                SettingsButton(
                    title = "Model Management",
                    icon = Icons.Default.Memory,
                    onClick = onNavigateToModelManagement
                )
            }

            item {
                SettingsInfoItem(
                    title = "AI Model",
                    value = "Gemini Nano / GGUF"
                )
            }
        }
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun SettingsSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                icon?.let {
                    Icon(it, contentDescription = null)
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
fun SettingsSlider(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = String.format("%.1f", value),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                steps = steps,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun SettingsButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    isLoading: Boolean = false
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        enabled = !isLoading
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Icon(icon, contentDescription = null)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
fun SettingsInfoItem(
    title: String,
    value: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SettingsVoiceSelector(
    selectedVoice: String,
    onSelectDefault: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Text-to-Speech Voice",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = selectedVoice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            TextButton(onClick = onSelectDefault) {
                Text("Reset Voice")
            }
        }
    }
}

