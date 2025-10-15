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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val conversationRepository: ConversationRepository,
    private val speakTextUseCase: SpeakTextUseCase,
    private val workManager: WorkManager,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val part1Flow = combine(
        settingsDataStore.getSpeechRate(),
        settingsDataStore.getTemperature(),
        settingsDataStore.getAutoSpeak(),
        settingsDataStore.getEnableCalendar(),
        settingsDataStore.getEnableContacts(),
    ) { rate, temp, auto, cal, con ->
        Part1(rate, temp, auto, cal, con)
    }

    private val part2Flow = combine(
        settingsDataStore.getEnableNotes(),
        settingsDataStore.getConversationHistorySize()
    ) { notes, history ->
        Part2(notes, history)
    }

    val state: StateFlow<SettingsState> = combine(part1Flow, part2Flow) { p1, p2 ->
        SettingsState(
            isLoading = false, // Data has been loaded
            speechRate = p1.speechRate,
            temperature = p1.temperature,
            autoSpeak = p1.autoSpeak,
            enableCalendar = p1.enableCalendar,
            enableContacts = p1.enableContacts,
            enableNotes = p2.enableNotes,
            conversationHistorySize = p2.conversationHistorySize
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsState() // isLoading is true by default
    )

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
            settingsDataStore.setAutoSpeak(!state.value.autoSpeak)
        }
    }

    fun toggleCalendar() {
        viewModelScope.launch {
            settingsDataStore.setEnableCalendar(!state.value.enableCalendar)
        }
    }

    fun toggleContacts() {
        viewModelScope.launch {
            settingsDataStore.setEnableContacts(!state.value.enableContacts)
        }
    }

    fun toggleNotes() {
        viewModelScope.launch {
            settingsDataStore.setEnableNotes(!state.value.enableNotes)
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
    val isLoading: Boolean = true,
    val speechRate: Float = 1.0f,
    val temperature: Float = 0.7f,
    val autoSpeak: Boolean = true,
    val enableCalendar: Boolean = true,
    val enableContacts: Boolean = true,
    val enableNotes: Boolean = true,
    val conversationHistorySize: Int = 10
)

private data class Part1(
    val speechRate: Float,
    val temperature: Float,
    val autoSpeak: Boolean,
    val enableCalendar: Boolean,
    val enableContacts: Boolean
)

private data class Part2(
    val enableNotes: Boolean,
    val conversationHistorySize: Int
)
