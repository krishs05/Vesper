package com.assistant.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.assistant.data.ai.GGUFModelManager
import com.assistant.data.preferences.ModelPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ModelManagementViewModel @Inject constructor(
    private val ggufModelManager: GGUFModelManager,
    private val modelPreferences: ModelPreferences
) : ViewModel() {

    private val _state = MutableStateFlow(ModelManagementState())
    val state: StateFlow<ModelManagementState> = _state.asStateFlow()

    val threadCount: StateFlow<Int> = modelPreferences.threadCount.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ModelPreferences.DEFAULT_THREAD_COUNT
    )

    val contextLength: StateFlow<Int> = modelPreferences.contextLength.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ModelPreferences.DEFAULT_CONTEXT_LENGTH
    )

    val gpuLayers: StateFlow<Int> = modelPreferences.gpuLayers.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ModelPreferences.DEFAULT_GPU_LAYERS
    )

    init {
        updateState()
    }

    private fun updateState() {
        val downloadedModels = GGUFModelManager.ModelType.values()
            .filter { ggufModelManager.isModelDownloaded(it) }
            .toSet()

        _state.value = _state.value.copy(
            currentModel = ggufModelManager.getCurrentModel(),
            downloadedModels = downloadedModels,
            customModels = ggufModelManager.getCustomModels()
        )
    }

    fun downloadModel(modelType: GGUFModelManager.ModelType) {
        if (_state.value.downloadingModels.contains(modelType)) return

        _state.value = _state.value.copy(
            downloadingModels = _state.value.downloadingModels + modelType,
            downloadProgress = _state.value.downloadProgress + (modelType to 0f)
        )

        viewModelScope.launch {
            ggufModelManager.downloadModel(modelType) { progress ->
                _state.value = _state.value.copy(
                    downloadProgress = _state.value.downloadProgress + (modelType to progress)
                )
            }.collect { result ->
                result.fold(
                    onSuccess = { progress ->
                        _state.value = _state.value.copy(
                            downloadProgress = _state.value.downloadProgress + (modelType to progress)
                        )

                        // When download completes (progress == 1.0)
                        if (progress >= 1.0f) {
                            _state.value = _state.value.copy(
                                downloadingModels = _state.value.downloadingModels - modelType,
                                downloadProgress = _state.value.downloadProgress - modelType
                            )
                            updateState()
                        }
                    },
                    onFailure = { error ->
                        _state.value = _state.value.copy(
                            downloadingModels = _state.value.downloadingModels - modelType,
                            downloadProgress = _state.value.downloadProgress - modelType,
                            error = error.message
                        )
                    }
                )
            }
        }
    }

    fun loadModel(modelType: GGUFModelManager.ModelType) {
        viewModelScope.launch {
            ggufModelManager.loadModel(modelType).fold(
                onSuccess = {
                    updateState()
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(error = error.message)
                }
            )
        }
    }

    fun unloadModel() {
        viewModelScope.launch {
            ggufModelManager.unloadModel()
            updateState()
        }
    }

    fun deleteModel(modelType: GGUFModelManager.ModelType) {
        viewModelScope.launch {
            ggufModelManager.deleteModel(modelType).fold(
                onSuccess = {
                    updateState()
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(error = error.message)
                }
            )
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    fun setThreadCount(count: Int) {
        viewModelScope.launch {
            modelPreferences.setThreadCount(count)
        }
    }

    fun setContextLength(length: Int) {
        viewModelScope.launch {
            modelPreferences.setContextLength(length)
        }
    }

    fun setGpuLayers(count: Int) {
        viewModelScope.launch {
            modelPreferences.setGpuLayers(count)
        }
    }

    fun addCustomModel(displayName: String, huggingFaceUrl: String) {
        ggufModelManager.addCustomModel(displayName, huggingFaceUrl).fold(
            onSuccess = {
                updateState()
            },
            onFailure = { error ->
                _state.value = _state.value.copy(error = error.message)
            }
        )
    }

    fun downloadCustomModel(customModel: GGUFModelManager.CustomModel) {
        if (_state.value.downloadingCustomModels.contains(customModel.id)) return

        _state.value = _state.value.copy(
            downloadingCustomModels = _state.value.downloadingCustomModels + customModel.id,
            customModelProgress = _state.value.customModelProgress + (customModel.id to 0f)
        )

        viewModelScope.launch {
            ggufModelManager.downloadCustomModel(customModel) { progress ->
                _state.value = _state.value.copy(
                    customModelProgress = _state.value.customModelProgress + (customModel.id to progress)
                )
            }.collect { result ->
                result.fold(
                    onSuccess = { progress ->
                        _state.value = _state.value.copy(
                            customModelProgress = _state.value.customModelProgress + (customModel.id to progress)
                        )

                        if (progress >= 1.0f) {
                            _state.value = _state.value.copy(
                                downloadingCustomModels = _state.value.downloadingCustomModels - customModel.id,
                                customModelProgress = _state.value.customModelProgress - customModel.id
                            )
                            updateState()
                        }
                    },
                    onFailure = { error ->
                        _state.value = _state.value.copy(
                            downloadingCustomModels = _state.value.downloadingCustomModels - customModel.id,
                            customModelProgress = _state.value.customModelProgress - customModel.id,
                            error = error.message
                        )
                    }
                )
            }
        }
    }

    fun loadCustomModel(customModel: GGUFModelManager.CustomModel) {
        viewModelScope.launch {
            ggufModelManager.loadCustomModel(customModel).fold(
                onSuccess = {
                    updateState()
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(error = error.message)
                }
            )
        }
    }

    fun removeCustomModel(customModel: GGUFModelManager.CustomModel) {
        viewModelScope.launch {
            ggufModelManager.removeCustomModel(customModel).fold(
                onSuccess = {
                    updateState()
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(error = error.message)
                }
            )
        }
    }
}

data class ModelManagementState(
    val currentModel: com.assistant.data.ai.GGUFModel? = null,
    val downloadedModels: Set<GGUFModelManager.ModelType> = emptySet(),
    val downloadingModels: Set<GGUFModelManager.ModelType> = emptySet(),
    val downloadProgress: Map<GGUFModelManager.ModelType, Float> = emptyMap(),
    val customModels: List<GGUFModelManager.CustomModel> = emptyList(),
    val downloadingCustomModels: Set<String> = emptySet(),
    val customModelProgress: Map<String, Float> = emptyMap(),
    val error: String? = null
)
