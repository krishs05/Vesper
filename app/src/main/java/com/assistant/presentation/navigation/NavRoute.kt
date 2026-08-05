package com.assistant.presentation.navigation

sealed class NavRoute(val path: String) {
    object Onboarding : NavRoute("onboarding")
    object Chat : NavRoute("chat")
    object Settings : NavRoute("settings")
    object ModelManagement : NavRoute("models")
    object ApiSettings : NavRoute("api_settings")
}
