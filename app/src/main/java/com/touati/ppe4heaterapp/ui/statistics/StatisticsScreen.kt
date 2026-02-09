package com.touati.ppe4heaterapp.ui.statistics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.touati.ppe4heaterapp.data.local.entity.DailyEnergyEntity
import com.touati.ppe4heaterapp.data.local.entity.DailyWaterEntity
import com.touati.ppe4heaterapp.data.model.EnergyTotals
import com.touati.ppe4heaterapp.data.model.WaterTotals
import com.touati.ppe4heaterapp.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class ViewMode { CHART, LIST }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var viewMode by remember { mutableStateOf(ViewMode.CHART) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Statistics", style = MaterialTheme.typography.headlineSmall)
            Row {
                // View toggle
                IconButton(onClick = { viewMode = if (viewMode == ViewMode.CHART) ViewMode.LIST else ViewMode.CHART }) {
                    Icon(
                        if (viewMode == ViewMode.CHART) Icons.Default.List else Icons.Default.Menu,
                        contentDescription = "Toggle View"
                    )
                }
                FilledTonalIconButton(
                    onClick = { viewModel.loadStatistics() },
                    enabled = !uiState.isLoading
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tab toggle
        TabToggle(
            selectedTab = uiState.selectedTab,
            onTabSelected = { viewModel.selectTab(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            when (uiState.selectedTab) {
                StatisticsTab.ENERGY -> EnergyContent(uiState, viewModel, viewMode)
                StatisticsTab.WATER -> WaterContent(uiState, viewModel, viewMode)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ─── Tab toggle ───

@Composable
private fun TabToggle(selectedTab: StatisticsTab, onTabSelected: (StatisticsTab) -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(4.dp)) {
            TabToggleItem(
                icon = Icons.Default.Star,
                label = "Energy",
                selected = selectedTab == StatisticsTab.ENERGY,
                onClick = { onTabSelected(StatisticsTab.ENERGY) },
                modifier = Modifier.weight(1f)
            )
            TabToggleItem(
                icon = Icons.Default.Favorite,
                label = "Water",
                selected = selectedTab == StatisticsTab.WATER,
                onClick = { onTabSelected(StatisticsTab.WATER) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TabToggleItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ─── Energy content ───

@Composable
private fun EnergyContent(uiState: StatisticsUiState, viewModel: StatisticsViewModel, viewMode: ViewMode) {
    // Totals grid with lifetime
    uiState.energyTotals?.let { totals ->
        TotalsSection(
            totals = listOf(
                TotalItem("Today", String.format("%.2f", totals.todayKwh), "kWh"),
                TotalItem("Week", String.format("%.2f", totals.weekKwh), "kWh"),
                TotalItem("Month", String.format("%.2f", totals.monthKwh), "kWh"),
                TotalItem("Year", String.format("%.2f", totals.yearKwh), "kWh"),
                TotalItem("Lifetime", String.format("%.1f", totals.lifetimeKwh), "kWh")
            ),
            color = HeaterOrange
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Chart or List
    val filteredData = remember(uiState.dailyEnergyHistory, uiState.selectedPeriod) {
        uiState.dailyEnergyHistory.take(uiState.selectedPeriod.days).reversed()
    }

    when (viewMode) {
        ViewMode.CHART -> {
            ChartSection(
                title = "Daily Energy",
                periodSelected = uiState.selectedPeriod,
                onPeriodSelected = { viewModel.selectPeriod(it) },
                data = filteredData.map { BarData(it.date, it.energyKwh.toFloat()) },
                unit = "kWh",
                barColor = HeaterOrange,
                isEmpty = filteredData.isEmpty()
            )
        }
        ViewMode.LIST -> {
            ListSection(
                title = "Daily Energy History",
                periodSelected = uiState.selectedPeriod,
                onPeriodSelected = { viewModel.selectPeriod(it) },
                items = filteredData.reversed().map { 
                    ListItem(it.date, String.format("%.2f", it.energyKwh), "kWh") 
                },
                color = HeaterOrange,
                isEmpty = filteredData.isEmpty()
            )
        }
    }

    // Monthly history
    uiState.energyTotals?.let { totals ->
        if (totals.monthlyHistory.any { it > 0 }) {
            Spacer(modifier = Modifier.height(16.dp))
            MonthlyHistorySection(
                title = "Monthly History",
                data = totals.monthlyHistory,
                unit = "kWh",
                color = HeaterOrange
            )
        }
    }
}

// ─── Water content ───

@Composable
private fun WaterContent(uiState: StatisticsUiState, viewModel: StatisticsViewModel, viewMode: ViewMode) {
    uiState.waterTotals?.let { totals ->
        TotalsSection(
            totals = listOf(
                TotalItem("Today", String.format("%.1f", totals.todayLiters), "L"),
                TotalItem("Week", String.format("%.1f", totals.weekLiters), "L"),
                TotalItem("Month", String.format("%.1f", totals.monthLiters), "L"),
                TotalItem("Year", String.format("%.1f", totals.yearLiters), "L"),
                TotalItem("Lifetime", String.format("%.0f", totals.lifetimeLiters), "L")
            ),
            color = HeaterBlue
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    val filteredData = remember(uiState.dailyWaterHistory, uiState.selectedPeriod) {
        uiState.dailyWaterHistory.take(uiState.selectedPeriod.days).reversed()
    }

    when (viewMode) {
        ViewMode.CHART -> {
            ChartSection(
                title = "Daily Water",
                periodSelected = uiState.selectedPeriod,
                onPeriodSelected = { viewModel.selectPeriod(it) },
                data = filteredData.map { BarData(it.date, it.waterLiters.toFloat()) },
                unit = "L",
                barColor = HeaterBlue,
                isEmpty = filteredData.isEmpty()
            )
        }
        ViewMode.LIST -> {
            ListSection(
                title = "Daily Water History",
                periodSelected = uiState.selectedPeriod,
                onPeriodSelected = { viewModel.selectPeriod(it) },
                items = filteredData.reversed().map { 
                    ListItem(it.date, String.format("%.1f", it.waterLiters), "L") 
                },
                color = HeaterBlue,
                isEmpty = filteredData.isEmpty()
            )
        }
    }

    // Monthly history
    uiState.waterTotals?.let { totals ->
        if (totals.monthlyHistory.any { it > 0 }) {
            Spacer(modifier = Modifier.height(16.dp))
            MonthlyHistorySection(
                title = "Monthly History",
                data = totals.monthlyHistory,
                unit = "L",
                color = HeaterBlue
            )
        }
    }
}

// ─── Totals Section ───

private data class TotalItem(val label: String, val value: String, val unit: String)

@Composable
private fun TotalsSection(totals: List<TotalItem>, color: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Period Totals",
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            // First row: Today, Week, Month, Year
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                totals.take(4).forEach { item ->
                    TotalChip(item = item, color = color, modifier = Modifier.weight(1f))
                }
            }
            
            // Lifetime row (if present)
            if (totals.size > 4) {
                Spacer(modifier = Modifier.height(8.dp))
                TotalChip(
                    item = totals[4],
                    color = color,
                    modifier = Modifier.fillMaxWidth(),
                    highlighted = true
                )
            }
        }
    }
}

@Composable
private fun TotalChip(
    item: TotalItem, 
    color: Color, 
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) color.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                item.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            
            // Lifetime: unit on same line (highlighted=true)
            // Others: unit below value
            if (highlighted) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        item.value,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                    Text(
                        " ${item.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = color.copy(alpha = 0.7f)
                    )
                }
            } else {
                Text(
                    item.value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Text(
                    item.unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = color.copy(alpha = 0.7f)
                )
            }
        }
    }
}

// ─── Chart Section ───

private data class BarData(val date: String, val value: Float)

@Composable
private fun ChartSection(
    title: String,
    periodSelected: HistoryPeriod,
    onPeriodSelected: (HistoryPeriod) -> Unit,
    data: List<BarData>,
    unit: String,
    barColor: Color,
    isEmpty: Boolean
) {
    var selectedBarIndex by remember { mutableStateOf<Int?>(null) }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Title + period selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                PeriodSelector(selected = periodSelected, onSelected = onPeriodSelected)
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isEmpty) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No data yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Selected bar info
                AnimatedVisibility(visible = selectedBarIndex != null) {
                    selectedBarIndex?.let { index ->
                        if (index in data.indices) {
                            val barData = data[index]
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = barColor.copy(alpha = 0.1f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        formatDate(barData.date),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = barColor
                                    )
                                    Text(
                                        "${String.format("%.2f", barData.value)} $unit",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = barColor
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Stats row
                val maxValue = data.maxOfOrNull { it.value } ?: 0f
                val avgValue = if (data.isNotEmpty()) data.map { it.value }.average().toFloat() else 0f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "Peak: ${String.format("%.1f", maxValue)} $unit",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Avg: ${String.format("%.1f", avgValue)} $unit",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Interactive bar chart
                InteractiveBarChart(
                    data = data,
                    unit = unit,
                    barColor = barColor,
                    selectedIndex = selectedBarIndex,
                    onBarSelected = { selectedBarIndex = if (selectedBarIndex == it) null else it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )

                // Tap hint
                Text(
                    "Tap a bar to see details",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun InteractiveBarChart(
    data: List<BarData>,
    unit: String,
    barColor: Color,
    selectedIndex: Int?,
    onBarSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var animationPlayed by remember { mutableStateOf(false) }
    val animationProgress by animateFloatAsState(
        targetValue = if (animationPlayed) 1f else 0f,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "chartAnim"
    )
    LaunchedEffect(data) { animationPlayed = true }

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val axisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val maxValue = (data.maxOfOrNull { it.value } ?: 1f).coerceAtLeast(0.1f)
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    var barPositions by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }

    Canvas(
        modifier = modifier.pointerInput(data) {
            detectTapGestures { offset ->
                val clickedIndex = barPositions.indexOfFirst { (start, end) ->
                    offset.x >= start && offset.x <= end
                }
                if (clickedIndex >= 0) {
                    onBarSelected(clickedIndex)
                }
            }
        }
    ) {
        if (data.isEmpty()) return@Canvas

        // Reserve space for axes
        val yAxisWidth = 40.dp.toPx()
        val xAxisHeight = 30.dp.toPx()
        val chartHeight = size.height - xAxisHeight
        val chartWidth = size.width - yAxisWidth
        val chartLeft = yAxisWidth
        val chartTop = 0f

        // Draw Y-axis line
        drawLine(
            color = axisColor,
            start = Offset(chartLeft, chartTop),
            end = Offset(chartLeft, chartHeight),
            strokeWidth = 1.5f
        )

        // Draw X-axis line
        drawLine(
            color = axisColor,
            start = Offset(chartLeft, chartHeight),
            end = Offset(size.width, chartHeight),
            strokeWidth = 1.5f
        )

        // Y-axis labels (0, max/2, max)
        val yLabels = listOf(maxValue, maxValue / 2, 0f)
        yLabels.forEachIndexed { index, value ->
            val y = chartTop + (chartHeight * index / (yLabels.size - 1))
            val text = if (value < 10) String.format("%.1f", value) else String.format("%.0f", value)
            drawContext.canvas.nativeCanvas.drawText(
                text,
                chartLeft - 8.dp.toPx(),
                y + 4.dp.toPx(),
                android.graphics.Paint().apply {
                    color = axisColor.toArgb()
                    textSize = 10.sp.toPx()
                    textAlign = android.graphics.Paint.Align.RIGHT
                }
            )
        }

        // Dashed grid lines
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        for (i in 1..3) {
            val y = chartTop + chartHeight * (i / 4f)
            drawLine(
                color = gridColor,
                start = Offset(chartLeft, y),
                end = Offset(size.width, y),
                pathEffect = dashEffect,
                strokeWidth = 1f
            )
        }

        // Calculate bar positions
        val totalBars = data.size
        val maxBarWidth = 36f
        val spacing = if (totalBars > 1)
            (chartWidth / totalBars).coerceAtMost(maxBarWidth * 1.8f)
        else chartWidth
        val barWidth = (spacing * 0.6f).coerceAtMost(maxBarWidth)
        val totalContentWidth = totalBars * spacing
        val startOffset = chartLeft + (chartWidth - totalContentWidth) / 2f + (spacing - barWidth) / 2f

        val positions = mutableListOf<Pair<Float, Float>>()

        data.forEachIndexed { index, barData ->
            val barHeight = (barData.value / maxValue) * chartHeight * 0.85f * animationProgress
            val x = startOffset + index * spacing
            val y = chartHeight - barHeight

            positions.add(x to x + barWidth)

            // Background bar
            drawRoundRect(
                color = barColor.copy(alpha = 0.1f),
                topLeft = Offset(x, chartTop),
                size = Size(barWidth, chartHeight),
                cornerRadius = CornerRadius(barWidth / 3f)
            )

            // Actual bar
            if (barHeight > 0f) {
                val isSelected = selectedIndex == index
                drawRoundRect(
                    color = if (isSelected) barColor else barColor.copy(alpha = 0.8f),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 3f)
                )
                
                // Selection indicator
                if (isSelected) {
                    drawCircle(
                        color = barColor,
                        radius = 4.dp.toPx(),
                        center = Offset(x + barWidth / 2, y - 8.dp.toPx())
                    )
                }
            }
        }

        // X-axis labels (show first, middle, last)
        val xLabelIndices = when {
            data.size <= 3 -> data.indices.toList()
            else -> listOf(0, data.size / 2, data.size - 1)
        }
        xLabelIndices.forEach { index ->
            if (index in data.indices) {
                val x = startOffset + index * spacing + barWidth / 2
                val dateStr = formatDateShort(data[index].date)
                drawContext.canvas.nativeCanvas.drawText(
                    dateStr,
                    x,
                    chartHeight + 18.dp.toPx(),
                    android.graphics.Paint().apply {
                        color = axisColor.toArgb()
                        textSize = 9.sp.toPx()
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                )
            }
        }

        barPositions = positions
    }
}

// ─── List Section ───

private data class ListItem(val date: String, val value: String, val unit: String)

@Composable
private fun ListSection(
    title: String,
    periodSelected: HistoryPeriod,
    onPeriodSelected: (HistoryPeriod) -> Unit,
    items: List<ListItem>,
    color: Color,
    isEmpty: Boolean
) {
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
                Text(title, style = MaterialTheme.typography.titleSmall)
                PeriodSelector(selected = periodSelected, onSelected = onPeriodSelected)
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isEmpty) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No data yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Show max 10 items, with expand option
                var expanded by remember { mutableStateOf(false) }
                val displayItems = if (expanded) items else items.take(10)
                
                Column {
                    displayItems.forEachIndexed { index, item ->
                        ListRow(item = item, color = color, index = index)
                        if (index < displayItems.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                    
                    if (items.size > 10) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(if (expanded) "Show Less" else "Show All (${items.size})")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ListRow(item: ListItem, color: Color, index: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = color.copy(alpha = 0.1f),
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "${index + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = color
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                formatDate(item.date),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                item.value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                " ${item.unit}",
                style = MaterialTheme.typography.labelSmall,
                color = color.copy(alpha = 0.7f)
            )
        }
    }
}

// ─── Monthly History Section ───

@Composable
private fun MonthlyHistorySection(
    title: String,
    data: List<Double>,
    unit: String,
    color: Color
) {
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
                Text(title, style = MaterialTheme.typography.titleSmall)
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    val now = LocalDate.now()
                    data.forEachIndexed { index, value ->
                        val month = now.minusMonths((index + 1).toLong())
                        val monthLabel = month.format(DateTimeFormatter.ofPattern("MMM yyyy"))
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                monthLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${String.format("%.1f", value)} $unit",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = color
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Period Selector ───

@Composable
private fun PeriodSelector(
    selected: HistoryPeriod,
    onSelected: (HistoryPeriod) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(modifier = Modifier.padding(2.dp)) {
            HistoryPeriod.entries.forEach { period ->
                Surface(
                    onClick = { onSelected(period) },
                    shape = RoundedCornerShape(6.dp),
                    color = if (selected == period) MaterialTheme.colorScheme.surface else Color.Transparent,
                    shadowElevation = if (selected == period) 1.dp else 0.dp
                ) {
                    Text(
                        period.label,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected == period) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected == period) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ─── Helper ───

private fun formatDate(dateString: String): String {
    return try {
        val date = LocalDate.parse(dateString)
        date.format(DateTimeFormatter.ofPattern("MMM d"))
    } catch (e: Exception) {
        dateString
    }
}

private fun formatDateShort(dateString: String): String {
    return try {
        val date = LocalDate.parse(dateString)
        date.format(DateTimeFormatter.ofPattern("M/d"))
    } catch (e: Exception) {
        dateString
    }
}
