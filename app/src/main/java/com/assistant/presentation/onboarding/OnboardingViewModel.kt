package com.assistant.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.assistant.data.local.SettingsDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for onboarding screen
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    fun onPermissionsGranted() {
        viewModelScope.launch {
            // Save onboarding completion to persistent storage
            settingsDataStore.setOnboardingCompleted(true)
            _state.value = _state.value.copy(isComplete = true)
        }
    }

    fun skipOnboarding() {
        viewModelScope.launch {
            // Save onboarding completion even when skipped
            settingsDataStore.setOnboardingCompleted(true)
            _state.value = _state.value.copy(isComplete = true)
        }
    }

    fun showPermissionRationale() {
        _state.value = _state.value.copy(showPermissionRationale = true)
    }

    fun setPermissionsRequested(requested: Boolean) {
        _state.value = _state.value.copy(permissionsRequested = requested)
    }
}

data class OnboardingState(
    val isComplete: Boolean = false,
    val showPermissionRationale: Boolean = false,
    val permissionsRequested: Boolean = false
)
