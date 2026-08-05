package com.assistant.data.ai

import android.util.Log
import com.assistant.data.local.SettingsDataStore
import com.assistant.domain.model.AIRequest
import com.assistant.domain.model.ProviderType
import com.assistant.domain.model.RemoteModelInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteAiRouter @Inject constructor(
    private val ggufModelManager: GGUFModelManager,
    private val remoteApiClient: RemoteApiClient,
    private val settingsDataStore: SettingsDataStore
) {
    companion object {
        private const val TAG = "RemoteAiRouter"
    }

    /**
     * Stream response either from loaded GGUF local model or configured cloud AI provider
     */
    fun generateStream(request: AIRequest): Flow<Result<String>> = flow {
        val currentGguf = ggufModelManager.getCurrentModel()
        val selectedCloudModelId = settingsDataStore.getSelectedCloudModelId().first()
        val selectedProviderId = settingsDataStore.getSelectedCloudProviderId().first()

        if (currentGguf != null) {
            Log.d(TAG, "Routing to Local GGUF Model: ${currentGguf.displayName}")
            ggufModelManager.generateStream(request).collect { emit(it) }
        } else if (!selectedCloudModelId.isNullOrBlank() && !selectedProviderId.isNullOrBlank()) {
            val providerType = ProviderType.fromId(selectedProviderId)
            val customBaseUrl = settingsDataStore.getCustomBaseUrl(providerType.id).first()
            val baseUrl = customBaseUrl.takeIf { !it.isNullOrBlank() } ?: providerType.defaultBaseUrl

            Log.d(TAG, "Routing to Remote Cloud AI: ${providerType.displayName} ($selectedCloudModelId) @ $baseUrl")
            remoteApiClient.streamCompletion(
                providerType = providerType,
                modelId = selectedCloudModelId,
                baseUrl = baseUrl,
                request = request
            ).collect { emit(it) }
        } else {
            // Fallback to checking if any local model can be auto-loaded
            val autoLoaded = ggufModelManager.autoLoadLastModel()
            if (autoLoaded && ggufModelManager.getCurrentModel() != null) {
                Log.d(TAG, "Auto-loaded local model for request: ${ggufModelManager.getCurrentModel()?.displayName}")
                ggufModelManager.generateStream(request).collect { emit(it) }
            } else {
                val errorMsg = "No AI model loaded. Please load a local GGUF model or configure a Cloud API Provider in Settings."
                Log.e(TAG, errorMsg)
                emit(Result.failure(Exception(errorMsg)))
            }
        }
    }
}
