package com.touati.ppe4heaterapp.ui.monitor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.touati.ppe4heaterapp.data.model.DeviceErrors
import com.touati.ppe4heaterapp.data.model.LiveData
import com.touati.ppe4heaterapp.data.model.TemperatureSettings
import com.touati.ppe4heaterapp.ui.theme.*
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitorScreen(
    viewModel: MonitorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // Start polling when screen is first composed
    LaunchedEffect(Unit) {
        viewModel.startPolling()
    }

    when {
        uiState.isLoading && uiState.liveData == null -> LoadingState()
        uiState.error != null && uiState.liveData == null -> ErrorState(
            message = uiState.error!!,
            onRetry = { viewModel.forceRefresh() }
        )
        else -> DashboardContent(
            uiState = uiState,
            viewModel = viewModel,
            onRefresh = { viewModel.forceRefresh() },
            onSetTemperature = { viewModel.setTargetTemperature(it) },
            onIncrementTemp = { viewModel.incrementTemperature() },
            onDecrementTemp = { viewModel.decrementTemperature() }
        )
    }
}

@Composable
private fun LoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                "Connecting to heater...",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                modifier = Modifier.size(72.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text("Connection Error", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))
            Button(onClick = onRetry, shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Retry")
            }
        }
    }
}

@Composable
private fun DashboardContent(
    uiState: MonitorUiState,
    viewModel: MonitorViewModel,
    onRefresh: () -> Unit,
    onSetTemperature: (Double) -> Unit,
    onIncrementTemp: () -> Unit,
    onDecrementTemp: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        
        // Header with status
        DashboardHeader(
            liveData = uiState.liveData,
            deviceIp = uiState.deviceIp,
            deviceSerial = uiState.deviceSerial,
            deviceVersion = uiState.deviceVersion,
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Error/Warning Banner (Always visible)
        uiState.liveData?.let { liveData ->
            ErrorStatusBanner(errors = liveData.errors)
        }

        // Status Badges Row
        uiState.liveData?.let { liveData ->
            if (liveData.isPowerLimited || liveData.isTemperatureLocked) {
                Spacer(modifier = Modifier.height(12.dp))
                StatusBadgesRow(
                    isPowerLimited = liveData.isPowerLimited,
                    isTemperatureLocked = liveData.isTemperatureLocked
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Temperature Gauge (hero)
        TemperatureGauge(
            outletTemp = uiState.liveData?.outletTemperature?.toFloat() ?: 0f,
            targetTemp = uiState.temperatureSettings?.targetTemperature?.toFloat() ?: 45f,
            inletTemp = uiState.liveData?.inletTemperature?.toFloat() ?: 0f,
            isHeating = uiState.liveData?.isHeating ?: false
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Primary Metrics Row
        uiState.liveData?.let { PrimaryMetricsRow(it) }

        Spacer(modifier = Modifier.height(16.dp))

        // Temperature Control Card
        uiState.temperatureSettings?.let { settings ->
            TemperatureControlCard(
                settings = settings,
                minTemp = uiState.minTemp,
                maxTemp = uiState.maxTemp,
                isSettingTemp = uiState.isSettingTemperature,
                onSetTemperature = onSetTemperature,
                onIncrement = onIncrementTemp,
                onDecrement = onDecrementTemp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Temperature Profiles Card
        uiState.temperatureSettings?.let { settings ->
            TemperatureProfilesCard(
                settings = settings,
                minTemp = uiState.minTemp,
                maxTemp = uiState.maxTemp,
                onSetTemperature = onSetTemperature,
                viewModel = viewModel
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quick Stats Row
        QuickStatsRow(
            energyToday = uiState.energyTotals?.todayKwh,
            waterToday = uiState.waterTotals?.todayLiters
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Device Info Card
        uiState.liveData?.let { liveData ->
            DeviceInfoCard(liveData = liveData)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ─── Header ───

@Composable
private fun DashboardHeader(
    liveData: LiveData?,
    deviceIp: String?,
    deviceSerial: String?,
    deviceVersion: String?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Dashboard", style = MaterialTheme.typography.headlineSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val statusColor = when {
                        liveData?.hasErrors == true -> MaterialTheme.colorScheme.error
                        liveData?.isHeating == true -> HeaterOrange
                        else -> HeaterGreen
                    }
                    val statusText = when {
                        liveData?.errors?.hasCriticalErrors == true -> "Error"
                        liveData?.errors?.hasWarnings == true -> "Warning"
                        liveData?.isHeating == true -> "Heating Active"
                        else -> "Standby"
                    }
                    Surface(
                        modifier = Modifier.size(8.dp),
                        shape = CircleShape,
                        color = statusColor
                    ) {}
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            FilledTonalIconButton(onClick = onRefresh, enabled = !isRefreshing) {
                if (isRefreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }
        }
        
        // Device info row (IP, Serial, Version) — hide "unknown" values
        val showSerial = deviceSerial != null && deviceSerial != "unknown"
        val showVersion = deviceVersion != null && deviceVersion != "unknown"
        if (deviceIp != null || showSerial || showVersion) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (deviceIp != null) {
                    Text(
                        deviceIp,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showSerial) {
                    if (deviceIp != null) {
                        Text(
                            " • ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "SN: $deviceSerial",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showVersion) {
                    if (deviceIp != null || showSerial) {
                        Text(
                            " • ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "v$deviceVersion",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ─── Error/Warning Banner (Always Visible) ───

@Composable
private fun ErrorStatusBanner(errors: DeviceErrors) {
    var expanded by remember { mutableStateOf(false) }
    var isDismissed by remember { mutableStateOf(false) }
    var lastErrorState by remember { mutableStateOf(errors.allErrors) }
    
    // Reset dismissal if error state changed (new errors appeared)
    LaunchedEffect(errors.allErrors) {
        if (errors.allErrors != lastErrorState) {
            isDismissed = false
            lastErrorState = errors.allErrors
        }
    }
    
    val hasIssues = errors.hasCriticalErrors || errors.hasWarnings
    
    // Don't show if dismissed (only allow dismissal for OK state)
    if (isDismissed && !hasIssues) return
    
    val backgroundColor = when {
        errors.hasCriticalErrors -> MaterialTheme.colorScheme.errorContainer
        errors.hasWarnings -> Color(0xFFFFF3E0) // Warning orange
        else -> Color(0xFFE8F5E9) // Success green tint
    }
    
    val contentColor = when {
        errors.hasCriticalErrors -> MaterialTheme.colorScheme.onErrorContainer
        errors.hasWarnings -> Color(0xFFE65100) // Warning orange
        else -> Color(0xFF2E7D32) // Success green
    }
    
    val icon = when {
        errors.hasCriticalErrors -> Icons.Default.Warning
        errors.hasWarnings -> Icons.Default.Info
        else -> Icons.Default.CheckCircle
    }
    
    val title = when {
        errors.hasCriticalErrors -> "Device Error"
        errors.hasWarnings -> "Device Warning"
        else -> "System OK"
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (hasIssues) Modifier.clickable { expanded = !expanded }
                    else Modifier
                )
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor,
                    modifier = Modifier.weight(1f)
                )
                if (hasIssues) {
                    Text(
                        "${errors.errorCount} issue${if (errors.errorCount > 1) "s" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor.copy(alpha = 0.7f)
                    )
                    Icon(
                        if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        "No errors or warnings",
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor.copy(alpha = 0.7f)
                    )
                    // Close button for OK state
                    IconButton(
                        onClick = { isDismissed = true },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = contentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            
            AnimatedVisibility(
                visible = expanded && hasIssues,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    errors.allErrors.forEach { errorDesc ->
                        Row(
                            modifier = Modifier.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = contentColor,
                                modifier = Modifier.padding(end = 6.dp, top = 2.dp)
                            )
                            Text(
                                errorDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = contentColor.copy(alpha = 0.9f)
                            )
                        }
                    }
                    
                    // Critical warning
                    if (errors.immediateActionRequired.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.error
                        ) {
                            Text(
                                "⚠️ ISOLATE POWER IMMEDIATELY",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Status Badges ───

@Composable
private fun StatusBadgesRow(isPowerLimited: Boolean, isTemperatureLocked: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isPowerLimited) {
            StatusBadge(
                icon = Icons.Default.Warning,
                text = "Power Limited",
                color = HeaterOrange
            )
        }
        if (isTemperatureLocked) {
            StatusBadge(
                icon = Icons.Default.Lock,
                text = "Temp Locked",
                color = HeaterBlue
            )
        }
    }
}

@Composable
private fun StatusBadge(icon: ImageVector, text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.15f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ─── Temperature Gauge ───

@Composable
private fun TemperatureGauge(
    outletTemp: Float,
    targetTemp: Float,
    inletTemp: Float,
    isHeating: Boolean
) {
    val animatedOutlet by animateFloatAsState(
        targetValue = outletTemp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 100f),
        label = "outletAnim"
    )

    val gaugeTargetColor = when {
        outletTemp > 50f -> GaugeHot
        outletTemp > 40f -> GaugeWarm
        outletTemp > 30f -> GaugeNormal
        else -> GaugeCold
    }
    val animatedColor by animateColorAsState(
        targetValue = gaugeTargetColor,
        animationSpec = tween(500),
        label = "colorAnim"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = Modifier.size(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            val strokeWidth = 20.dp.toPx()
            val startAngle = 150f
            val maxSweep = 240f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val arcTopLeft = Offset(strokeWidth / 2, strokeWidth / 2)

            // Background arc
            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = maxSweep,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                size = arcSize,
                topLeft = arcTopLeft
            )

            // Temperature arc
            val minVisual = 15f
            val maxVisual = 65f
            val tempFraction = ((animatedOutlet - minVisual) / (maxVisual - minVisual)).coerceIn(0f, 1f)
            val currentSweep = maxSweep * tempFraction

            drawArc(
                color = animatedColor,
                startAngle = startAngle,
                sweepAngle = currentSweep,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                size = arcSize,
                topLeft = arcTopLeft
            )

            // Target indicator dot
            val targetFraction = ((targetTemp - minVisual) / (maxVisual - minVisual)).coerceIn(0f, 1f)
            val targetAngle = Math.toRadians((startAngle + maxSweep * targetFraction).toDouble())
            val radius = (size.width - strokeWidth) / 2f
            val centerX = size.width / 2f
            val centerY = size.height / 2f
            val dotX = centerX + radius * cos(targetAngle).toFloat()
            val dotY = centerY + radius * sin(targetAngle).toFloat()

            drawCircle(
                color = Color.White,
                radius = 8.dp.toPx(),
                center = Offset(dotX, dotY)
            )
            drawCircle(
                color = animatedColor,
                radius = 5.dp.toPx(),
                center = Offset(dotX, dotY)
            )
        }

        // Center text
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                String.format("%.1f", animatedOutlet),
                style = MaterialTheme.typography.displaySmall,
                color = animatedColor
            )
            Text(
                "°C",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "inlet ${String.format("%.1f", inletTemp)}°C",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ─── Primary Metrics Row ───

@Composable
private fun PrimaryMetricsRow(liveData: LiveData) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MetricPill(
            value = String.format("%.1f", liveData.currentPowerKw),
            unit = "kW",
            label = "Power",
            color = HeaterOrange,
            modifier = Modifier.weight(1f)
        )
        MetricPill(
            value = String.format("%.1f", liveData.flowRate),
            unit = "L/m",
            label = "Flow",
            color = HeaterBlue,
            modifier = Modifier.weight(1f)
        )
        MetricPill(
            value = "${liveData.heatingStage}",
            unit = "",
            label = "Stage",
            color = if (liveData.heatingStage > 0) HeaterOrange else HeaterTeal,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MetricPill(
    value: String,
    unit: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.1f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                if (unit.isNotEmpty()) {
                    Text(
                        unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = color.copy(alpha = 0.7f),
                        modifier = Modifier.padding(bottom = 2.dp, start = 1.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ─── Temperature Control Card ───

@Composable
private fun TemperatureControlCard(
    settings: TemperatureSettings,
    minTemp: Double,
    maxTemp: Double,
    isSettingTemp: Boolean,
    onSetTemperature: (Double) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    var sliderValue by remember(settings.targetTemperature) {
        mutableFloatStateOf(settings.targetTemperature.toFloat())
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Target Temperature",
                    style = MaterialTheme.typography.titleSmall
                )
                if (isSettingTemp) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // +/- control row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        val newVal = (sliderValue - 1f).coerceAtLeast(minTemp.toFloat())
                        sliderValue = newVal
                        onDecrement()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Text("−", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }

                Spacer(modifier = Modifier.width(20.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${sliderValue.toInt()}°C",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "target",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(20.dp))

                FilledTonalIconButton(
                    onClick = {
                        val newVal = (sliderValue + 1f).coerceAtMost(maxTemp.toFloat())
                        sliderValue = newVal
                        onIncrement()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Slider
            Slider(
                value = sliderValue,
                onValueChange = { sliderValue = kotlin.math.round(it) },
                onValueChangeFinished = { onSetTemperature(sliderValue.toDouble()) },
                valueRange = minTemp.toFloat()..maxTemp.toFloat(),
                steps = (maxTemp - minTemp).toInt() - 1,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${minTemp.toInt()}°C",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${maxTemp.toInt()}°C",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ─── Temperature Profiles Card ───

@Composable
private fun TemperatureProfilesCard(
    settings: TemperatureSettings,
    minTemp: Double,
    maxTemp: Double,
    onSetTemperature: (Double) -> Unit,
    viewModel: MonitorViewModel
) {
    var editingProfile by remember { mutableStateOf<Int?>(null) }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Temperature Profiles",
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileChip(
                    label = "Profile 1",
                    temperature = settings.profile1Temp,
                    onClick = { onSetTemperature(settings.profile1Temp) },
                    onLongClick = { editingProfile = 1 },
                    modifier = Modifier.weight(1f)
                )
                ProfileChip(
                    label = "Profile 2",
                    temperature = settings.profile2Temp,
                    onClick = { onSetTemperature(settings.profile2Temp) },
                    onLongClick = { editingProfile = 2 },
                    modifier = Modifier.weight(1f)
                )
                ProfileChip(
                    label = "Profile 3",
                    temperature = settings.profile3Temp,
                    onClick = { onSetTemperature(settings.profile3Temp) },
                    onLongClick = { editingProfile = 3 },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Tap to apply • Long press to edit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
    
    // Edit dialog
    editingProfile?.let { profileNum ->
        val currentTemp = when (profileNum) {
            1 -> settings.profile1Temp
            2 -> settings.profile2Temp
            3 -> settings.profile3Temp
            else -> 40.0
        }
        
        ProfileEditDialog(
            profileNumber = profileNum,
            currentTemp = currentTemp,
            minTemp = minTemp,
            maxTemp = maxTemp,
            onDismiss = { editingProfile = null },
            onConfirm = { newTemp ->
                viewModel.setProfileTemperature(profileNum, newTemp)
                editingProfile = null
            }
        )
    }
}

@Composable
private fun ProfileChip(
    label: String,
    temperature: Double,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick() }
                )
            },
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "${temperature.toInt()}°C",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ─── Quick Stats Row ───

@Composable
private fun QuickStatsRow(energyToday: Double?, waterToday: Double?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickStatCard(
            icon = Icons.Default.Star,
            value = if (energyToday != null) String.format("%.2f", energyToday) else "--",
            unit = "kWh",
            label = "Energy Today",
            color = HeaterOrange,
            modifier = Modifier.weight(1f)
        )
        QuickStatCard(
            icon = Icons.Default.Favorite,
            value = if (waterToday != null) String.format("%.1f", waterToday) else "--",
            unit = "L",
            label = "Water Today",
            color = HeaterBlue,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickStatCard(
    icon: ImageVector,
    value: String,
    unit: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = color.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ─── Device Info Card ───

@Composable
private fun DeviceInfoCard(liveData: LiveData) {
    var expanded by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .clickable { expanded = !expanded }
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Device Info",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        liveData.deviceTime.format(DateTimeFormatter.ofPattern("HH:mm:ss")),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    InfoRow("Device Date", liveData.deviceTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")))
                    InfoRow("Device Time", liveData.deviceTime.format(DateTimeFormatter.ofPattern("HH:mm:ss")))
                    InfoRow("Inlet Temperature", "${String.format("%.1f", liveData.inletTemperature)}°C")
                    InfoRow("Outlet Temperature", "${String.format("%.1f", liveData.outletTemperature)}°C")
                    InfoRow("Auxiliary Temperature", "${String.format("%.1f", liveData.auxiliaryTemperature)}°C")
                    InfoRow("Flow Rate", "${String.format("%.1f", liveData.flowRate)} L/min")
                    InfoRow("Current Power", "${liveData.currentPowerWatts} W (${String.format("%.1f", liveData.currentPowerKw)} kW)")
                    InfoRow("Selected Power", "${liveData.selectedPowerWatts} W (${String.format("%.1f", liveData.selectedPowerKw)} kW)")
                    InfoRow("Rated Power", "${liveData.ratedPower} W")
                    InfoRow("Heating Stage", "${liveData.heatingStage}")
                    InfoRow("Min Flow Threshold", "${liveData.minFlowThreshold}")
                    InfoRow("Active Setpoint", "${String.format("%.1f", liveData.activeSetpoint)}°C")
                    InfoRow("Status Word", "0x${liveData.statusWord.toString(16).uppercase()}")
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ProfileEditDialog(
    profileNumber: Int,
    currentTemp: Double,
    minTemp: Double,
    maxTemp: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var tempInput by remember { mutableStateOf(currentTemp.toInt().toString()) }
    var isError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text("Edit Profile $profileNumber") 
        },
        text = {
            Column {
                Text(
                    "Enter temperature (${minTemp.toInt()}°C - ${maxTemp.toInt()}°C)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = tempInput,
                    onValueChange = { 
                        tempInput = it
                        val temp = it.toDoubleOrNull()
                        if (temp == null && it.isNotEmpty()) {
                            isError = true
                            errorMessage = "Invalid number"
                        } else if (temp != null && (temp < minTemp || temp > maxTemp)) {
                            isError = true
                            errorMessage = "Out of range"
                        } else {
                            isError = false
                            errorMessage = ""
                        }
                    },
                    label = { Text("Temperature (°C)") },
                    singleLine = true,
                    isError = isError,
                    supportingText = if (isError) {
                        { Text(errorMessage) }
                    } else null,
                    suffix = { Text("°C") }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val temp = tempInput.toDoubleOrNull()
                    if (temp != null && temp >= minTemp && temp <= maxTemp) {
                        onConfirm(temp)
                    }
                },
                enabled = !isError && tempInput.isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
