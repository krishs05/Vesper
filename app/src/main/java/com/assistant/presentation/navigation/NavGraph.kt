package com.assistant.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.assistant.presentation.chat.ChatScreen
import com.assistant.presentation.onboarding.OnboardingScreen
import com.assistant.presentation.settings.ModelManagementScreen
import com.assistant.presentation.settings.SettingsScreen

@Composable
fun NavGraph(startDestination: String = NavRoute.Onboarding.path) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(NavRoute.Onboarding.path) {
            OnboardingScreen(onComplete = { 
                navController.navigate(NavRoute.Chat.path) {
                    popUpTo(NavRoute.Onboarding.path) { inclusive = true }
                }
            })
        }
        composable(NavRoute.Chat.path) {
            ChatScreen(
                onNavigateToSettings = { navController.navigate(NavRoute.Settings.path) },
                onNavigateToModelManagement = {
                    navController.navigate(NavRoute.ModelManagement.path)
                }
            )
        }
        composable(NavRoute.Settings.path) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToModelManagement = {
                    navController.navigate(NavRoute.ModelManagement.path)
                },
                onNavigateToApiSettings = {
                    navController.navigate(NavRoute.ApiSettings.path)
                }
            )
        }
        composable(NavRoute.ModelManagement.path) {
            ModelManagementScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(NavRoute.ApiSettings.path) {
            com.assistant.presentation.settings.ApiSettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
