package hackathon.naver.features.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hackathon.naver.data.local.entity.Task
import hackathon.naver.ui.components.TaskCard
import hackathon.naver.util.DateFormatter
import hackathon.naver.features.shared.toDisplayInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onNavigateBack: () -> Unit,
    onTaskClick: (Task) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val datePickerState = rememberDatePickerState()

    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val starIcon = Icons.Filled.Star
    val fireIcon = Icons.Filled.LocalFireDepartment

    // --- Xử lý Dialog chọn ngày ---
    if (uiState.showStartDatePicker) {
        DatePickerDialog(
            onDismissRequest = { viewModel.showStartDatePicker(false) },
            confirmButton = {
                TextButton(onClick = { viewModel.onStartDateSelected(datePickerState.selectedDateMillis) }) {
                    Text(
                        "OK"
                    )
                }
            }
        ) { DatePicker(state = datePickerState) }
    }
    if (uiState.showEndDatePicker) {
        DatePickerDialog(
            onDismissRequest = { viewModel.showEndDatePicker(false) },
            confirmButton = {
                TextButton(onClick = { viewModel.onEndDateSelected(datePickerState.selectedDateMillis) }) {
                    Text(
                        "OK"
                    )
                }
            }
        ) { DatePicker(state = datePickerState) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tìm kiếm Nâng cao") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // --- Khu vực bộ lọc ---
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = uiState.keyword,
                    onValueChange = viewModel::onKeywordChange,
                    label = { Text("Tìm theo tiêu đề hoặc mô tả") },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") }
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Bộ lọc ngày
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DateFilterChip(
                        "Từ ngày",
                        uiState.startDate,
                        Modifier.weight(1f)
                    ) { viewModel.showStartDatePicker(true) }
                    DateFilterChip(
                        "Đến ngày",
                        uiState.endDate,
                        Modifier.weight(1f)
                    ) { viewModel.showEndDatePicker(true) }
                }
                Spacer(modifier = Modifier.height(16.dp))

                // Bộ lọc Phân loại
                CategoryFilterGroup(
                    availableCategories = uiState.availableCategories,
                    selectedCategories = uiState.selectedCategories,
                    onCategorySelected = viewModel::onCategorySelected
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Nút hành động
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = viewModel::clearFilters,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("XÓA BỘ LỌC")
                    }
                    Button(onClick = viewModel::performSearch, modifier = Modifier.weight(1f)) {
                        Text("TÌM KIẾM")
                    }
                }
            }

            Divider()

            // --- Khu vực kết quả ---
            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (uiState.searchPerformed && uiState.searchResults.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Không tìm thấy nhiệm vụ nào phù hợp.")
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(uiState.searchResults) { task ->
                        val displayInfo = task.toDisplayInfo(
                            warningColor = warningColor,
                            errorColor = errorColor,
                            starIcon = starIcon,
                            fireIcon = fireIcon
                        )
                        TaskCard(
                            displayInfo = displayInfo,
                            onClick = { onTaskClick(task) }
                        )
                    }
                }
            }
        }
    }
}

// --- Các Composable phụ ---
@Composable
private fun DateFilterChip(
    label: String,
    selectedDate: Long?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val text = if (selectedDate != null) DateFormatter.formatDate(selectedDate) else label
    OutlinedCard(
        modifier = modifier.clickable(onClick = onClick),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.DateRange,
                contentDescription = label,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryFilterGroup(
    availableCategories: List<String>,
    selectedCategories: Set<String>,
    onCategorySelected: (String) -> Unit
) {
    Column {
        Text("Phân loại", style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(availableCategories) { category ->
                val isSelected = category in selectedCategories // Kiểm tra sự tồn tại trong Set
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category) }
                )
            }
        }
    }
}