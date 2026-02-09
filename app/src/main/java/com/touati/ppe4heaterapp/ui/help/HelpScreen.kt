package com.touati.ppe4heaterapp.ui.help

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.touati.ppe4heaterapp.ui.theme.HeaterBlue
import com.touati.ppe4heaterapp.ui.theme.HeaterOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("How to Use") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // ─── Getting Started ───
            SectionTitle("Getting Started")
            Spacer(modifier = Modifier.height(8.dp))
            HelpCard {
                HelpItem(
                    icon = Icons.Default.Home,
                    title = "Connect to Your Heater",
                    description = "Make sure your phone is connected to the same WiFi network as your Kospel PPE4.M heater. The app automatically listens for the heater's broadcast signal on port 20001."
                )
                HelpDivider()
                HelpItem(
                    icon = Icons.Default.Search,
                    title = "Device Discovery",
                    description = "Tap \"Scan for Devices\" on the discovery screen. The app will listen for up to 12 seconds to detect your heater's broadcast. Once found, tap the device to connect."
                )
                HelpDivider()
                HelpItem(
                    icon = Icons.Default.Edit,
                    title = "Manual Connection",
                    description = "If auto-discovery doesn't find your heater, tap \"Enter IP Manually\" and type in the heater's IP address (e.g. 10.0.1.11)."
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ─── Dashboard ───
            SectionTitle("Dashboard")
            Spacer(modifier = Modifier.height(8.dp))
            HelpCard {
                HelpItem(
                    icon = Icons.Default.Place,
                    title = "Temperature Display",
                    description = "The main gauge shows the current water temperature. The target temperature is shown alongside it. When the heater is active, the display turns orange."
                )
                HelpDivider()
                HelpItem(
                    icon = Icons.Default.PlayArrow,
                    title = "Live Data Cards",
                    description = "Below the gauge you'll find real-time data: water flow rate (L/min), current power consumption (kW), and heating stage (power level)."
                )
                HelpDivider()
                HelpItem(
                    icon = Icons.Default.Settings,
                    title = "Temperature Profiles",
                    description = "Profiles let you quickly switch between preset temperatures. Tap a profile chip to apply it. Long press a profile to edit its target temperature."
                )
                HelpDivider()
                HelpItem(
                    icon = Icons.Default.Warning,
                    title = "Status Banner",
                    description = "The banner at the top shows the device status: green for OK, yellow for warnings (e.g. no water flow), and red for errors. Tap the dismiss button on the green banner to hide it temporarily."
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ─── Statistics ───
            SectionTitle("Statistics")
            Spacer(modifier = Modifier.height(8.dp))
            HelpCard {
                HelpItem(
                    icon = Icons.Default.Star,
                    title = "Energy & Water Usage",
                    description = "The Statistics tab shows your daily energy consumption (kWh) and water usage (liters) in bar charts. Data is recorded automatically while the app is connected."
                )
                HelpDivider()
                HelpItem(
                    icon = Icons.Default.DateRange,
                    title = "Historical Data",
                    description = "Swipe through the charts to view past days. Totals are displayed at the top of each section for quick reference."
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ─── Settings ───
            SectionTitle("Settings")
            Spacer(modifier = Modifier.height(8.dp))
            HelpCard {
                HelpItem(
                    icon = Icons.Default.Info,
                    title = "Device Information",
                    description = "View your heater's IP address, serial number, and firmware version. Serial and firmware are extracted from the UDP broadcast signal."
                )
                HelpDivider()
                HelpItem(
                    icon = Icons.Default.Clear,
                    title = "Disconnect",
                    description = "Use the \"Disconnect Device\" button to forget the saved device and return to the discovery screen. You'll need to scan again to reconnect."
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ─── Tips ───
            SectionTitle("Tips")
            Spacer(modifier = Modifier.height(8.dp))
            HelpCard {
                HelpItem(
                    icon = Icons.Default.Notifications,
                    title = "Auto-Reconnect",
                    description = "The app remembers your last connected device. Next time you open it, it will try to reconnect automatically — no scanning needed."
                )
                HelpDivider()
                HelpItem(
                    icon = Icons.Default.Refresh,
                    title = "Pull to Refresh",
                    description = "On the dashboard, pull down to refresh all data from the heater including energy and water totals."
                )
                HelpDivider()
                HelpItem(
                    icon = Icons.Default.Warning,
                    title = "Connection Issues",
                    description = "If the app can't find your heater, ensure both devices are on the same local network and that your router isn't blocking UDP broadcast traffic."
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// ─── Reusable components ───

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
private fun HelpCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(content = content)
    }
}

@Composable
private fun HelpItem(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(24.dp)
                .padding(top = 2.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HelpDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    )
}
