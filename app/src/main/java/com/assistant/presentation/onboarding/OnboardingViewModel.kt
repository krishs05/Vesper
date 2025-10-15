package com.assistant.presentation.onboarding

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * ViewModel for onboarding screen
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor() : ViewModel() {
    
    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()
    
    fun requestPermissions() {
        // In a real app, this would trigger permission requests
        // For now, we'll just mark onboarding as complete
        _state.value = _state.value.copy(isComplete = true)
    }
    
    fun skipOnboarding() {
        _state.value = _state.value.copy(isComplete = true)
    }
    
    fun showPermissionRationale() {
        _state.value = _state.value.copy(showPermissionRationale = true)
    }
}

data class OnboardingState(
    val isComplete: Boolean = false,
    val showPermissionRationale: Boolean = false
)

