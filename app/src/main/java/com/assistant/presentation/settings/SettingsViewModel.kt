package com.assistant.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.assistant.data.worker.DataIndexWorker
import com.assistant.domain.repository.ConversationRepository
import com.assistant.domain.usecase.SpeakTextUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for settings screen
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val conversationRepository: ConversationRepository,
    private val speakTextUseCase: SpeakTextUseCase,
    private val workManager: WorkManager
) : ViewModel() {
    
    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()
    
    fun updateSpeechRate(rate: Float) {
        _state.value = _state.value.copy(speechRate = rate)
        speakTextUseCase.setSpeechRate(rate)
    }
    
    fun updateTemperature(temperature: Float) {
        _state.value = _state.value.copy(temperature = temperature)
    }
    
    fun toggleAutoSpeak() {
        _state.value = _state.value.copy(autoSpeak = !_state.value.autoSpeak)
    }
    
    fun toggleCalendar() {
        _state.value = _state.value.copy(enableCalendar = !_state.value.enableCalendar)
    }
    
    fun toggleContacts() {
        _state.value = _state.value.copy(enableContacts = !_state.value.enableContacts)
    }
    
    fun toggleNotes() {
        _state.value = _state.value.copy(enableNotes = !_state.value.enableNotes)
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
    val enableNotes: Boolean = true
)

