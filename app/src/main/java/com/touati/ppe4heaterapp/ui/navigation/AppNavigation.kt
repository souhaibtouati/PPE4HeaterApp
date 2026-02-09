package com.touati.ppe4heaterapp.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.touati.ppe4heaterapp.data.local.PreferencesManager
import com.touati.ppe4heaterapp.ui.discovery.DiscoveryScreen
import com.touati.ppe4heaterapp.ui.main.MainScreen
import com.touati.ppe4heaterapp.ui.onboarding.OnboardingScreen

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")
    object Discovery : Screen("discovery")
    object Main : Screen("main")
}

@Composable
fun AppNavigation(navController: NavHostController, preferencesManager: PreferencesManager) {
    val startDestination = if (preferencesManager.isOnboardingCompleted()) {
        Screen.Discovery.route
    } else {
        Screen.Onboarding.route
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(
            route = Screen.Onboarding.route,
            exitTransition = { fadeOut(tween(300)) }
        ) {
            OnboardingScreen(
                onFinished = {
                    preferencesManager.setOnboardingCompleted()
                    navController.navigate(Screen.Discovery.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.Discovery.route,
            exitTransition = {
                fadeOut(tween(300)) + slideOutHorizontally(tween(400)) { -it / 5 }
            },
            popEnterTransition = {
                fadeIn(tween(300)) + slideInHorizontally(tween(400)) { -it / 5 }
            }
        ) {
            DiscoveryScreen(
                onDeviceConnected = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Discovery.route) { inclusive = false }
                    }
                }
            )
        }

        composable(
            route = Screen.Main.route,
            enterTransition = {
                fadeIn(tween(300)) + slideInHorizontally(tween(400)) { it / 5 }
            },
            popExitTransition = {
                fadeOut(tween(300)) + slideOutHorizontally(tween(400)) { it / 5 }
            }
        ) {
            MainScreen(
                onDeviceDisconnected = {
                    navController.navigate(Screen.Discovery.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
