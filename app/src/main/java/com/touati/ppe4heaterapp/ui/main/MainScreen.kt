package com.touati.ppe4heaterapp.ui.main

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.touati.ppe4heaterapp.ui.deviceinfo.DeviceInfoScreen
import com.touati.ppe4heaterapp.ui.help.HelpScreen
import com.touati.ppe4heaterapp.ui.legal.LegalScreen
import com.touati.ppe4heaterapp.ui.monitor.MonitorScreen
import com.touati.ppe4heaterapp.ui.statistics.StatisticsScreen

enum class MainTab(val route: String, val label: String, val icon: ImageVector) {
    Dashboard("dashboard", "Dashboard", Icons.Default.Home),
    Statistics("statistics", "Statistics", Icons.AutoMirrored.Filled.List),
    Settings("settings", "Settings", Icons.Default.Settings)
}

@Composable
fun MainScreen(onDeviceDisconnected: () -> Unit) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Hide bottom bar on sub-pages
    val showBottomBar = currentRoute in MainTab.entries.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    tonalElevation = 2.dp
                ) {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            if (currentRoute != tab.route) {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
                }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = MainTab.Dashboard.route,
            modifier = Modifier.padding(paddingValues),
            enterTransition = { fadeIn(tween(200)) },
            exitTransition = { fadeOut(tween(200)) }
        ) {
            composable(MainTab.Dashboard.route) {
                MonitorScreen()
            }
            composable(MainTab.Statistics.route) {
                StatisticsScreen()
            }
            composable(MainTab.Settings.route) {
                DeviceInfoScreen(
                    onDeviceDisconnected = onDeviceDisconnected,
                    onNavigateToHelp = { navController.navigate("help") },
                    onNavigateToLegal = { navController.navigate("legal") }
                )
            }
            composable("help") {
                HelpScreen(onBack = { navController.popBackStack() })
            }
            composable("legal") {
                LegalScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
