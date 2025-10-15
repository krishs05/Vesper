package com.assistant.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.assistant.data.local.SettingsDataStore
import com.assistant.data.worker.DataIndexWorker
import com.assistant.domain.repository.ConversationRepository
import com.assistant.domain.usecase.SpeakTextUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for settings screen
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val conversationRepository: ConversationRepository,
    private val speakTextUseCase: SpeakTextUseCase,
    private val workManager: WorkManager,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                settingsDataStore.getSpeechRate(),
                settingsDataStore.getTemperature(),
                settingsDataStore.getAutoSpeak(),
                settingsDataStore.getEnableCalendar(),
                settingsDataStore.getEnableContacts(),
                settingsDataStore.getEnableNotes(),
                settingsDataStore.getConversationHistorySize()
            ) { values ->
                val speechRate = values[0] as Float
                val temperature = values[1] as Float
                val autoSpeak = values[2] as Boolean
                val enableCalendar = values[3] as Boolean
                val enableContacts = values[4] as Boolean
                val enableNotes = values[5] as Boolean
                val conversationHistorySize = values[6] as Int

                SettingsState(
                    speechRate = speechRate,
                    temperature = temperature,
                    autoSpeak = autoSpeak,
                    enableCalendar = enableCalendar,
                    enableContacts = enableContacts,
                    enableNotes = enableNotes,
                    conversationHistorySize = conversationHistorySize
                )
            }.collect {
                _state.value = it
            }
        }
    }

    fun updateSpeechRate(rate: Float) {
        viewModelScope.launch {
            settingsDataStore.setSpeechRate(rate)
            speakTextUseCase.setSpeechRate(rate)
        }
    }

    fun updateTemperature(temperature: Float) {
        viewModelScope.launch {
            settingsDataStore.setTemperature(temperature)
        }
    }

    fun updateConversationHistorySize(size: Int) {
        viewModelScope.launch {
            settingsDataStore.setConversationHistorySize(size)
        }
    }

    fun toggleAutoSpeak() {
        viewModelScope.launch {
            settingsDataStore.setAutoSpeak(!_state.value.autoSpeak)
        }
    }

    fun toggleCalendar() {
        viewModelScope.launch {
            settingsDataStore.setEnableCalendar(!_state.value.enableCalendar)
        }
    }

    fun toggleContacts() {
        viewModelScope.launch {
            settingsDataStore.setEnableContacts(!_state.value.enableContacts)
        }
    }

    fun toggleNotes() {
        viewModelScope.launch {
            settingsDataStore.setEnableNotes(!_state.value.enableNotes)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            conversationRepository.clearAllMessages()
        }
    }

    fun reindexData() {
        val workRequest = OneTimeWorkRequestBuilder<DataIndexWorker>()
            .setInputData(workDataOf("index_type" to "all"))
            .build()

        workManager.enqueue(workRequest)
    }
}

data class SettingsState(
    val speechRate: Float = 1.0f,
    val temperature: Float = 0.7f,
    val autoSpeak: Boolean = true,
    val enableCalendar: Boolean = true,
    val enableContacts: Boolean = true,
    val enableNotes: Boolean = true,
    val conversationHistorySize: Int = 10
)
