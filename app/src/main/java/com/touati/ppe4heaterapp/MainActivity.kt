package com.touati.ppe4heaterapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import com.touati.ppe4heaterapp.data.local.PreferencesManager
import com.touati.ppe4heaterapp.ui.navigation.AppNavigation
import com.touati.ppe4heaterapp.ui.theme.HeaterAppTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var preferencesManager: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HeaterAppTheme {
                val navController = rememberNavController()
                AppNavigation(navController = navController, preferencesManager = preferencesManager)
            }
        }
    }
}