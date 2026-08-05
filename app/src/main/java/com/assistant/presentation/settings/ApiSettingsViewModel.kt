package com.assistant.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.assistant.data.local.EncryptedKeyStorage
import com.assistant.data.local.SettingsDataStore
import com.assistant.domain.model.ProviderType
import com.assistant.domain.model.RemoteModelInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ApiSettingsState(
    val selectedProvider: ProviderType = ProviderType.OPENAI,
    val apiKeys: Map<String, String> = emptyMap(),
    val customBaseUrls: Map<String, String> = emptyMap(),
    val selectedCloudModelId: String? = null,
    val selectedCloudProviderId: String? = null,
    val testStatus: String? = null,
    val isTesting: Boolean = false
)

@HiltViewModel
class ApiSettingsViewModel @Inject constructor(
    private val encryptedKeyStorage: EncryptedKeyStorage,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _state = MutableStateFlow(ApiSettingsState())
    val state: StateFlow<ApiSettingsState> = _state.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            val keyMap = mutableMapOf<String, String>()
            val urlMap = mutableMapOf<String, String>()

            ProviderType.values().forEach { provider ->
                encryptedKeyStorage.getApiKey(provider.id)?.let { keyMap[provider.id] = it }
                settingsDataStore.getCustomBaseUrl(provider.id).first()?.let { urlMap[provider.id] = it }
            }

            val activeModelId = settingsDataStore.getSelectedCloudModelId().first()
            val activeProviderId = settingsDataStore.getSelectedCloudProviderId().first()

            _state.value = _state.value.copy(
                apiKeys = keyMap,
                customBaseUrls = urlMap,
                selectedCloudModelId = activeModelId,
                selectedCloudProviderId = activeProviderId
            )
        }
    }

    fun selectProvider(providerType: ProviderType) {
        _state.value = _state.value.copy(selectedProvider = providerType, testStatus = null)
    }

    fun updateApiKey(providerType: ProviderType, key: String) {
        encryptedKeyStorage.saveApiKey(providerType.id, key)
        val updatedMap = _state.value.apiKeys.toMutableMap()
        updatedMap[providerType.id] = key
        _state.value = _state.value.copy(apiKeys = updatedMap)
    }

    fun updateCustomBaseUrl(providerType: ProviderType, url: String) {
        viewModelScope.launch {
            settingsDataStore.setCustomBaseUrl(providerType.id, url)
            val updatedMap = _state.value.customBaseUrls.toMutableMap()
            updatedMap[providerType.id] = url
            _state.value = _state.value.copy(customBaseUrls = updatedMap)
        }
    }

    fun selectActiveModel(modelInfo: RemoteModelInfo) {
        viewModelScope.launch {
            settingsDataStore.setSelectedCloudModel(modelInfo.providerType.id, modelInfo.modelId)
            _state.value = _state.value.copy(
                selectedCloudProviderId = modelInfo.providerType.id,
                selectedCloudModelId = modelInfo.modelId
            )
        }
    }

    fun clearActiveCloudModel() {
        viewModelScope.launch {
            settingsDataStore.setSelectedCloudModel(null, null)
            _state.value = _state.value.copy(
                selectedCloudProviderId = null,
                selectedCloudModelId = null
            )
        }
    }
}
