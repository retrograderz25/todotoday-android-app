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

//region 1. HẰNG SỐ & ĐỊNH NGHĨA

/** Danh sách các màu sắc được sử dụng tuần tự cho biểu đồ phân loại. */
private val categoryColors = listOf(
    Color(0xFF0D47A1), // PrimaryBlue
    Color(0xFFFFC107), // AccentYellow
    Color(0xFF4CAF50), // SuccessGreen
    Color(0xFFFB8C00), // WarningOrange
    Color(0xFFD32F2F), // ErrorRed
    Color(0xFF5E35B1), // Deep Purple
    Color(0xFF00897B), // Teal
)

//endregion


//region 2. COMPOSABLE MÀN HÌNH CHÍNH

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
                title = { Text("Thống kê Chi tiết") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại")
                    }
                }
            )
        }
    ) { innerPadding ->
        // Nếu không có dữ liệu, hiển thị trạng thái rỗng.
        if (!uiState.hasCompletedTasks) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Hãy hoàn thành một vài nhiệm vụ để xem thống kê nhé!",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }
            return@Scaffold
        }

        // Nếu có dữ liệu, hiển thị nội dung thống kê.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp) // Tăng khoảng cách để thoáng hơn
        ) {
            ProcrastinationCard(coefficient = uiState.procrastinationCoefficient)
            GoldenHourChart(hourCounts = uiState.goldenHourCounts)
            CategoryChart(categoryCounts = uiState.categoryCounts)
        }
    }
}

//endregion


//region 3. CÁC COMPOSABLE CON

/** Thẻ hiển thị "Hệ số Trì hoãn". */
@Composable
private fun ProcrastinationCard(coefficient: Float) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("HỆ SỐ TRÌ HOÃN CỦA BẠN", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "%.1fx".format(coefficient),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            // Cung cấp thông điệp phù hợp hơn dựa trên giá trị của hệ số
            val message = when {
                coefficient > 1.1f -> "Trung bình, bạn cần nhiều thời gian hơn %.1f lần so với dự kiến. Hãy thử lên kế hoạch thực tế hơn nhé!".format(coefficient)
                coefficient < 0.9f -> "Bạn đang hoàn thành công việc nhanh hơn dự kiến! Rất ấn tượng!"
                else -> "Bạn đang ước tính thời gian rất chính xác. Hãy tiếp tục phát huy!"
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Biểu đồ cột hiển thị số lượng công việc hoàn thành trong các "khung giờ vàng". */
@Composable
private fun GoldenHourChart(hourCounts: Map<GoldenHour, Int>) {
    val chartEntryModelProducer = ChartEntryModelProducer(
        GoldenHour.entries.mapIndexed { index, hour ->
            entryOf(index.toFloat(), hourCounts[hour] ?: 0)
        }
    )
    val bottomAxisValueFormatter = AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
        GoldenHour.entries[value.toInt()].name
    }
    val textColor = MaterialTheme.colorScheme.onBackground

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("GIỜ VÀNG CỦA BẠN", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(16.dp))
            Chart(
                chart = columnChart(),
                chartModelProducer = chartEntryModelProducer,
                startAxis = rememberStartAxis(
                    label = axisLabelComponent(color = textColor)
                ),
                bottomAxis = rememberBottomAxis(
                    valueFormatter = bottomAxisValueFormatter,
                    label = axisLabelComponent(color = textColor)
                ),
            )
        }
    }
}

/** Biểu đồ Donut hiển thị tỷ lệ công việc hoàn thành theo từng phân loại. */
@Composable
private fun CategoryChart(categoryCounts: Map<String, Int>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("BẠN ĐANG DÀNH THỜI GIAN VÀO ĐÂU?", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(16.dp))

            if (categoryCounts.isNotEmpty()) {
                val totalTasks = categoryCounts.values.sum().toFloat()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(150.dp).weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            var startAngle = -90f
                            categoryCounts.onEachIndexed { index, entry ->
                                val sweepAngle = (entry.value / totalTasks) * 360f
                                val color = categoryColors[index % categoryColors.size]
                                drawArc(color, startAngle, sweepAngle, false, style = Stroke(40f, cap = StrokeCap.Butt))
                                startAngle += sweepAngle
                            }
                        }
                        Text(
                            text = "${totalTasks.toInt()}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categoryCounts.onEachIndexed { index, entry ->
                            LegendItem(
                                color = categoryColors[index % categoryColors.size],
                                text = "${entry.key}: ${entry.value}"
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Một item chú thích (legend) cho biểu đồ, bao gồm một chấm màu và văn bản. */
@Composable
private fun LegendItem(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(12.dp).background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

//endregion