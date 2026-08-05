package com.assistant.presentation.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.assistant.data.ai.GGUFModelManager
import kotlinx.coroutines.launch

/**
 * Model Management Screen for GGUF models
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelManagementScreen(
    onNavigateBack: () -> Unit,
    viewModel: ModelManagementViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val threadCount by viewModel.threadCount.collectAsState()
    val contextLength by viewModel.contextLength.collectAsState()
    val gpuLayers by viewModel.gpuLayers.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    var showAddModelDialog by remember { mutableStateOf(false) }

    if (showAddModelDialog) {
        AddCustomModelDialog(
            onDismiss = { showAddModelDialog = false },
            onAdd = { name: String, url: String ->
                viewModel.addCustomModel(name, url)
                showAddModelDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Model Management") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Current model status
            item {
                SettingsSectionHeader("Current Model")
            }

            item {
                val currentModel = state.currentModel
                if (currentModel != null) {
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
                            Column {
                                Text(
                                    text = currentModel.displayName,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Loaded and ready",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { viewModel.unloadModel() }) {
                                Icon(Icons.Default.Close, contentDescription = "Unload model")
                            }
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "No model loaded",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Available models
            item {
                SettingsSectionHeader("Available Models")
            }

            GGUFModelManager.ModelType.values().forEach { modelType ->
                val isActive = state.currentModel?.type == modelType
                item {
                    ModelItem(
                        modelType = modelType,
                        isDownloaded = state.downloadedModels.contains(modelType),
                        isDownloading = state.downloadingModels.contains(modelType),
                        downloadProgress = state.downloadProgress[modelType] ?: 0f,
                        isActive = isActive,
                        onDownload = {
                            coroutineScope.launch {
                                viewModel.downloadModel(modelType)
                            }
                        },
                        onLoad = {
                            coroutineScope.launch {
                                viewModel.loadModel(modelType)
                            }
                        },
                        onDelete = {
                            viewModel.deleteModel(modelType)
                        }
                    )
                }
            }

            // Custom models section
            if (state.customModels.isNotEmpty()) {
                item {
                    SettingsSectionHeader("Custom Models")
                }

                state.customModels.forEach { customModel ->
                    item {
                        CustomModelItem(
                            customModel = customModel,
                            isDownloaded = false, // Will be checked in ViewModel
                            isDownloading = state.downloadingCustomModels.contains(customModel.id),
                            downloadProgress = state.customModelProgress[customModel.id] ?: 0f,
                            onDownload = {
                                coroutineScope.launch {
                                    viewModel.downloadCustomModel(customModel)
                                }
                            },
                            onLoad = {
                                coroutineScope.launch {
                                    viewModel.loadCustomModel(customModel)
                                }
                            },
                            onDelete = {
                                viewModel.removeCustomModel(customModel)
                            }
                        )
                    }
                }
            }

            // Add custom model button
            item {
                Button(
                    onClick = { showAddModelDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Custom Model from HuggingFace")
                }
            }

            // Performance settings
            item {
                SettingsSectionHeader("Performance Settings")
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "CPU Threads: $threadCount",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = threadCount.toFloat(),
                            onValueChange = { viewModel.setThreadCount(it.toInt()) },
                            valueRange = 1f..8f,
                            steps = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "More threads = faster inference but higher battery usage",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Context Length: $contextLength tokens",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = contextLength.toFloat(),
                            onValueChange = { viewModel.setContextLength(it.toInt()) },
                            valueRange = 512f..4096f,
                            steps = 7,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Longer context = more memory but better understanding",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "GPU Offload Layers: $gpuLayers ${if (gpuLayers == 0) "(CPU Only)" else ""}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = gpuLayers.toFloat(),
                            onValueChange = { viewModel.setGpuLayers(it.toInt()) },
                            valueRange = 0f..40f,
                            steps = 39,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Offloads model layers to Vulkan GPU for 2-5x faster inference",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Model info
            item {
                SettingsSectionHeader("About GGUF Models")
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "GGUF (GPT-Generated Unified Format) models run entirely on your device, ensuring privacy and offline functionality.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Models are downloaded once and stored locally. Larger models provide better responses but require more storage and processing power.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ModelItem(
    modelType: GGUFModelManager.ModelType,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    downloadProgress: Float,
    isActive: Boolean = false,
    onDownload: () -> Unit,
    onLoad: () -> Unit,
    onDelete: () -> Unit
) {
    val isRecommended = modelType == GGUFModelManager.ModelType.QWEN_2_5_1_5B || modelType == GGUFModelManager.ModelType.LLAMA_3_2_1B

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = modelType.displayName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (isActive) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        } else if (isRecommended) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "★ Recommended",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${modelType.size} • ${modelType.quantization.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = modelType.quantization.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }

                if (isDownloading) {
                    CircularProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isDownloaded) {
                            FilledTonalIconButton(
                                onClick = onLoad,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = "Load model",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete model",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            FilledTonalButton(onClick = onDownload) {
                                Text("Download")
                            }
                        }
                    }
                }
            }

            if (isDownloading && downloadProgress > 0f) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "${(downloadProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
fun CustomModelItem(
    customModel: GGUFModelManager.CustomModel,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    downloadProgress: Float,
    onDownload: () -> Unit,
    onLoad: () -> Unit,
    onDelete: () -> Unit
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customModel.displayName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${customModel.size} • ${customModel.quantizationDisplay}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = customModel.fileName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }

                if (isDownloading) {
                    CircularProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isDownloaded) {
                            FilledTonalIconButton(
                                onClick = onLoad,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = "Load model",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete model",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            FilledTonalButton(onClick = onDownload) {
                                Text("Download")
                            }
                        }
                    }
                }
            }

            if (isDownloading && downloadProgress > 0f) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "${(downloadProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
fun AddCustomModelDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var modelName by remember { mutableStateOf("") }
    var huggingFaceUrl by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = "Add Custom Model",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text("Model Name") },
                    placeholder = { Text("e.g., My Custom Model") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = huggingFaceUrl,
                    onValueChange = { huggingFaceUrl = it },
                    label = { Text("HuggingFace URL") },
                    placeholder = { Text("https://huggingface.co/.../model.gguf") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Enter the direct download link to a GGUF model from HuggingFace. Example:\nhttps://huggingface.co/user/repo/resolve/main/model.gguf",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (modelName.isNotBlank() && huggingFaceUrl.isNotBlank()) {
                                onAdd(modelName, huggingFaceUrl)
                            }
                        },
                        enabled = modelName.isNotBlank() && huggingFaceUrl.isNotBlank()
                    ) {
                        Text("Add")
                    }
                }
            }
        }
    }
}