package hackathon.naver.features.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.axis.axisLabelComponent
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.entry.ChartEntryModelProducer
import com.patrykandpatrick.vico.core.entry.entryOf
import hackathon.naver.R

// =================================================================================
// COMPOSABLE MÀN HÌNH CHÍNH
// =================================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    viewModel: StatsViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.statsUiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.stats_screen_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(id = R.string.cd_navigate_back))
                    }
                }
            )
        }
    ) { innerPadding ->
        if (!uiState.hasCompletedTasks) {
            EmptyState(modifier = Modifier.padding(innerPadding))
        } else {
            StatsContent(
                modifier = Modifier.padding(innerPadding),
                uiState = uiState
            )
        }
    }
}

// =================================================================================
// CÁC COMPOSABLE CẤU TRÚC CHÍNH
// =================================================================================

@Composable
private fun StatsContent(modifier: Modifier = Modifier, uiState: StatsUiState) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        ProcrastinationCard(coefficient = uiState.procrastinationCoefficient)
        GoldenHourChart(hourCounts = uiState.goldenHourCounts)
        CategoryChart(categoryCounts = uiState.categoryCounts)
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(id = R.string.stats_empty_state_message),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
    }
}

// =================================================================================
// CÁC COMPOSABLE CON (UI Components)
// =================================================================================

@Composable
private fun ProcrastinationCard(coefficient: Float) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(id = R.string.stats_procrastination_card_title), style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "%.1fx".format(coefficient),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            val messageRes = when {
                coefficient > 1.1f -> R.string.stats_procrastination_message_high
                coefficient < 0.9f -> R.string.stats_procrastination_message_low
                else -> R.string.stats_procrastination_message_good
            }
            Text(
                text = stringResource(id = messageRes, coefficient),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GoldenHourChart(hourCounts: Map<GoldenHour, Int>) {
    val chartEntryModelProducer = ChartEntryModelProducer(
        GoldenHour.entries.mapIndexed { index, hour ->
            entryOf(index.toFloat(), hourCounts[hour] ?: 0)
        }
    )
    val bottomAxisValueFormatter = AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
        GoldenHour.entries.getOrNull(value.toInt())?.name ?: ""
    }
    val textColor = MaterialTheme.colorScheme.onSurface

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(id = R.string.stats_golden_hour_card_title), style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(16.dp))
            Chart(
                chart = columnChart(),
                chartModelProducer = chartEntryModelProducer,
                startAxis = rememberStartAxis(label = axisLabelComponent(color = textColor)),
                bottomAxis = rememberBottomAxis(valueFormatter = bottomAxisValueFormatter, label = axisLabelComponent(color = textColor)),
            )
        }
    }
}

@Composable
private fun CategoryChart(categoryCounts: Map<String, Int>) {
    val categoryColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer
    )

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(id = R.string.stats_category_card_title), style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(16.dp))

            if (categoryCounts.isNotEmpty()) {
                val totalTasks = categoryCounts.values.sum().toFloat()
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    DonutChart(
                        modifier = Modifier.size(150.dp).weight(1f),
                        categoryCounts = categoryCounts,
                        totalTasks = totalTasks,
                        colors = categoryColors
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    ChartLegend(
                        modifier = Modifier.weight(1f),
                        categoryCounts = categoryCounts,
                        colors = categoryColors
                    )
                }
            }
        }
    }
}

@Composable
private fun DonutChart(
    modifier: Modifier = Modifier,
    categoryCounts: Map<String, Int>,
    totalTasks: Float,
    colors: List<Color>
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            var startAngle = -90f
            categoryCounts.onEachIndexed { index, entry ->
                val sweepAngle = (entry.value / totalTasks) * 360f
                val color = colors[index % colors.size]
                drawArc(color, startAngle, sweepAngle, false, style = Stroke(40f, cap = StrokeCap.Butt))
                startAngle += sweepAngle
            }
        }
        Text(
            text = "${totalTasks.toInt()}",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ChartLegend(
    modifier: Modifier = Modifier,
    categoryCounts: Map<String, Int>,
    colors: List<Color>
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        categoryCounts.onEachIndexed { index, entry ->
            LegendItem(
                color = colors[index % colors.size],
                text = "${entry.key}: ${entry.value}"
            )
        }
    }
}

@Composable
private fun LegendItem(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(12.dp).background(color, CircleShape))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}