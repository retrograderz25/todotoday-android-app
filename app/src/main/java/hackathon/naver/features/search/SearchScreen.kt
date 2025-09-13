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
import androidx.compose.ui.unit.dp
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.shared.TaskListView
import hackathon.naver.features.shared.toDisplayInfo
import hackathon.naver.ui.components.TaskCard
import hackathon.naver.util.DateFormatter

//region 1. COMPOSABLE MÀN HÌNH CHÍNH (MAIN SCREEN COMPOSABLE)

/**
 * Composable chính cho màn hình Tìm kiếm Nâng cao.
 *
 * @param viewModel ViewModel quản lý trạng thái và logic tìm kiếm.
 * @param onNavigateBack Callback để điều hướng quay lại màn hình trước đó.
 * @param onTaskClick Callback để điều hướng đến chi tiết/chỉnh sửa một công việc.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    allTasksViewModel: AllTasksViewModel,
    onNavigateBack: () -> Unit,
    onTaskClick: (Task) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val datePickerState = rememberDatePickerState()

    // Khai báo tài nguyên để chuyển đổi Task -> TaskDisplayInfo
    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val starIcon = Icons.Filled.Star
    val fireIcon = Icons.Filled.LocalFireDepartment

    // --- XỬ LÝ DIALOG CHỌN NGÀY ---
    if (uiState.showStartDatePicker) {
        DatePickerDialog(
            onDismissRequest = { viewModel.showStartDatePicker(false) },
            confirmButton = { TextButton(onClick = { viewModel.onStartDateSelected(datePickerState.selectedDateMillis) }) { Text("OK") } }
        ) { DatePicker(state = datePickerState) }
    }
    if (uiState.showEndDatePicker) {
        DatePickerDialog(
            onDismissRequest = { viewModel.showEndDatePicker(false) },
            confirmButton = { TextButton(onClick = { viewModel.onEndDateSelected(datePickerState.selectedDateMillis) }) { Text("OK") } }
        ) { DatePicker(state = datePickerState) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tìm kiếm Nâng cao") },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            // --- KHU VỰC BỘ LỌC ---
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = uiState.keyword,
                    onValueChange = viewModel::onKeywordChange,
                    label = { Text("Tìm theo tiêu đề hoặc mô tả") },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Search, "Search") }
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateFilterChip("Từ ngày", uiState.startDate, Modifier.weight(1f)) { viewModel.showStartDatePicker(true) }
                    DateFilterChip("Đến ngày", uiState.endDate, Modifier.weight(1f)) { viewModel.showEndDatePicker(true) }
                }
                Spacer(modifier = Modifier.height(16.dp))

                CategoryFilterGroup(
                    availableCategories = uiState.availableCategories,
                    selectedCategories = uiState.selectedCategories,
                    onCategorySelected = viewModel::onCategorySelected,
                    onSelectAll = viewModel::onSelectAllCategories // <-- THÊM MỚI
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = viewModel::clearFilters, modifier = Modifier.weight(1f)) { Text("XÓA BỘ LỌC") }
                    Button(onClick = viewModel::performSearch, modifier = Modifier.weight(1f)) { Text("TÌM KIẾM") }
                }
            }
            Divider()

            // --- KHU VỰC KẾT QUẢ ---
            when {
                uiState.isLoading -> {
                    Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                }
                uiState.searchPerformed && uiState.searchResults.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Không tìm thấy nhiệm vụ nào phù hợp.") }
                }
                else -> {
                    val displayInfos = uiState.searchResults.map {
                        it.toDisplayInfo(warningColor, errorColor, starIcon, fireIcon)
                    }
                    TaskListView(
                        taskDisplayInfos = displayInfos,
                        viewModel = allTasksViewModel,
                        onTaskClick = onTaskClick
                    )
                }
            }
        }
    }
}

//endregion


//region 2. CÁC COMPOSABLE CON (CHILD COMPOSABLES)

/** Một thẻ có thể nhấn vào để hiển thị bộ lọc ngày. */
@Composable
private fun DateFilterChip(label: String, selectedDate: Long?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val text = if (selectedDate != null) DateFormatter.formatDate(selectedDate) else label
    OutlinedCard(
        modifier = modifier.clickable(onClick = onClick),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.DateRange, label, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * Một nhóm các Filter Chip để lọc theo phân loại, bao gồm cả chip "Tất cả".
 *
 * @param availableCategories Danh sách các phân loại có sẵn.
 * @param selectedCategories Tập hợp các phân loại đang được chọn.
 * @param onCategorySelected Callback khi một phân loại riêng lẻ được chọn/bỏ chọn.
 * @param onSelectAll Callback khi chip "Tất cả" được nhấn.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryFilterGroup(
    availableCategories: List<String>,
    selectedCategories: Set<String>,
    onCategorySelected: (String) -> Unit,
    onSelectAll: () -> Unit // <-- THÊM MỚI
) {
    Column {
        Text("Phân loại", style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // --- CHIP "TẤT CẢ" ---
            item {
                // Trạng thái được chọn của chip "Tất cả" là khi tất cả các category đều có trong `selectedCategories`.
                val areAllSelected = selectedCategories.containsAll(availableCategories)
                FilterChip(
                    selected = areAllSelected,
                    onClick = onSelectAll,
                    label = { Text("Tất cả") }
                )
            }
            // --- CÁC CHIP PHÂN LOẠI KHÁC ---
            items(availableCategories) { category ->
                val isSelected = category in selectedCategories
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category) }
                )
            }
        }
    }
}

//endregion