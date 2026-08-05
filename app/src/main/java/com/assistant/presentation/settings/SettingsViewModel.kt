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
import com.assistant.domain.usecase.ExportConversationUseCase
import com.assistant.domain.usecase.ImportConversationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val conversationRepository: ConversationRepository,
    private val speakTextUseCase: SpeakTextUseCase,
    private val workManager: WorkManager,
    private val settingsDataStore: SettingsDataStore,
    private val exportConversationUseCase: ExportConversationUseCase,
    private val importConversationUseCase: ImportConversationUseCase
) : ViewModel() {

    private val _exportImportState = MutableStateFlow<ExportImportState>(ExportImportState.Idle)
    val exportImportState: StateFlow<ExportImportState> = _exportImportState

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
        settingsDataStore.getConversationHistorySize(),
        settingsDataStore.getSelectedVoiceName()
    ) { notes, history, voice ->
        Part2(notes, history, voice)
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
            conversationHistorySize = p2.conversationHistorySize,
            selectedVoiceName = p2.selectedVoiceName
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

    fun updateSelectedVoiceName(voiceName: String) {
        viewModelScope.launch {
            settingsDataStore.setSelectedVoiceName(voiceName)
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

    fun exportConversationToJson() {
        viewModelScope.launch {
            _exportImportState.update { ExportImportState.Loading }
            exportConversationUseCase.exportToJson()
                .onSuccess { file ->
                    _exportImportState.update { ExportImportState.ExportSuccess(file) }
                }
                .onFailure { error ->
                    _exportImportState.update { ExportImportState.Error(error.message ?: "Export failed") }
                }
        }
    }

    fun exportConversationToMarkdown() {
        viewModelScope.launch {
            _exportImportState.update { ExportImportState.Loading }
            exportConversationUseCase.exportToMarkdown()
                .onSuccess { file ->
                    _exportImportState.update { ExportImportState.ExportSuccess(file) }
                }
                .onFailure { error ->
                    _exportImportState.update { ExportImportState.Error(error.message ?: "Export failed") }
                }
        }
    }

    fun importConversation(file: File, clearExisting: Boolean = false) {
        viewModelScope.launch {
            _exportImportState.update { ExportImportState.Loading }
            importConversationUseCase.importFromJson(file, clearExisting)
                .onSuccess { count ->
                    _exportImportState.update { ExportImportState.ImportSuccess(count) }
                }
                .onFailure { error ->
                    _exportImportState.update { ExportImportState.Error(error.message ?: "Import failed") }
                }
        }
    }

    fun clearExportImportState() {
        _exportImportState.update { ExportImportState.Idle }
    }

    fun getOnboardingCompleted() = settingsDataStore.getOnboardingCompleted()
}

data class SettingsState(
    val isLoading: Boolean = true,
    val speechRate: Float = 1.0f,
    val temperature: Float = 0.7f,
    val autoSpeak: Boolean = true,
    val enableCalendar: Boolean = true,
    val enableContacts: Boolean = true,
    val enableNotes: Boolean = true,
    val conversationHistorySize: Int = 10,
    val selectedVoiceName: String? = null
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
    val conversationHistorySize: Int,
    val selectedVoiceName: String?
)

sealed class ExportImportState {
    data object Idle : ExportImportState()
    data object Loading : ExportImportState()
    data class ExportSuccess(val file: File) : ExportImportState()
    data class ImportSuccess(val messageCount: Int) : ExportImportState()
    data class Error(val message: String) : ExportImportState()
}
