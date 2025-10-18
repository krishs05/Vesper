package com.assistant.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.assistant.data.ai.GGUFModelManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ModelManagementViewModel @Inject constructor(
    private val ggufModelManager: GGUFModelManager
) : ViewModel() {

    private val _state = MutableStateFlow(ModelManagementState())
    val state: StateFlow<ModelManagementState> = _state.asStateFlow()

    init {
        updateState()
    }

    private fun updateState() {
        val downloadedModels = GGUFModelManager.ModelType.values()
            .filter { ggufModelManager.isModelDownloaded(it) }
            .toSet()

        _state.value = _state.value.copy(
            currentModel = ggufModelManager.getCurrentModel(),
            downloadedModels = downloadedModels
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
        ggufModelManager.unloadModel()
        updateState()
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
}

data class ModelManagementState(
    val currentModel: com.assistant.data.ai.GGUFModel? = null,
    val downloadedModels: Set<GGUFModelManager.ModelType> = emptySet(),
    val downloadingModels: Set<GGUFModelManager.ModelType> = emptySet(),
    val downloadProgress: Map<GGUFModelManager.ModelType, Float> = emptyMap(),
    val error: String? = null
)
