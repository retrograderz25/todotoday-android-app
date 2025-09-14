package hackathon.naver.features.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import hackathon.naver.R
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.shared.TaskListView
import hackathon.naver.features.shared.toDisplayInfo
import hackathon.naver.util.DateFormatter

// =================================================================================
// COMPOSABLE MÀN HÌNH CHÍNH
// =================================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    allTasksViewModel: AllTasksViewModel,
    onNavigateBack: () -> Unit,
    onTaskClick: (Task) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    HandleDatePickers(viewModel, uiState)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.search_screen_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(id = R.string.cd_navigate_back))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            SearchFiltersSection(viewModel, uiState)
            Divider()
            SearchResultsSection(uiState, allTasksViewModel, onTaskClick)
        }
    }
}

// =================================================================================
// CÁC COMPOSABLE CẤU TRÚC CHÍNH
// =================================================================================

@Composable
private fun SearchFiltersSection(viewModel: SearchViewModel, uiState: SearchUiState) {
    Column(modifier = Modifier.padding(16.dp)) {
        OutlinedTextField(
            value = uiState.keyword,
            onValueChange = viewModel::onKeywordChange,
            label = { Text(stringResource(id = R.string.search_keyword_label)) },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Default.Search, stringResource(id = R.string.cd_search_icon)) }
        )
        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateFilterChip(stringResource(id = R.string.search_filter_from_date), uiState.startDate, Modifier.weight(1f)) { viewModel.showStartDatePicker(true) }
            DateFilterChip(stringResource(id = R.string.search_filter_to_date), uiState.endDate, Modifier.weight(1f)) { viewModel.showEndDatePicker(true) }
        }
        Spacer(modifier = Modifier.height(16.dp))

        CategoryFilterGroup(
            availableCategories = uiState.availableCategories,
            selectedCategories = uiState.selectedCategories,
            onCategorySelected = viewModel::onCategorySelected,
            onSelectAll = viewModel::onSelectAllCategories
        )
        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = viewModel::clearFilters, modifier = Modifier.weight(1f)) { Text(stringResource(id = R.string.search_clear_filters_button)) }
            Button(onClick = viewModel::performSearch, modifier = Modifier.weight(1f)) { Text(stringResource(id = R.string.search_perform_search_button)) }
        }
    }
}

@Composable
private fun SearchResultsSection(
    uiState: SearchUiState,
    allTasksViewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    when {
        uiState.isLoading -> {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        }
        uiState.searchPerformed && uiState.searchResults.isEmpty() -> {
            Box(Modifier.fillMaxSize(), Alignment.Center) { Text(stringResource(id = R.string.search_no_results_message)) }
        }
        else -> {
            val warningColor = MaterialTheme.colorScheme.tertiary
            val errorColor = MaterialTheme.colorScheme.error
            val displayInfos = uiState.searchResults.map {
                it.toDisplayInfo(warningColor, errorColor, Icons.Default.Star, Icons.Default.LocalFireDepartment)
            }
            TaskListView(
                taskDisplayInfos = displayInfos,
                viewModel = allTasksViewModel,
                onTaskClick = onTaskClick
            )
        }
    }
}

// =================================================================================
// CÁC COMPOSABLE CON (UI Components)
// =================================================================================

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryFilterGroup(
    availableCategories: List<String>,
    selectedCategories: Set<String>,
    onCategorySelected: (String) -> Unit,
    onSelectAll: () -> Unit
) {
    Column {
        Text(stringResource(id = R.string.category_label), style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                val areAllSelected = selectedCategories.containsAll(availableCategories) && availableCategories.isNotEmpty()
                FilterChip(
                    selected = areAllSelected,
                    onClick = onSelectAll,
                    label = { Text(stringResource(id = R.string.filter_category_all)) }
                )
            }
            items(availableCategories) { category ->
                FilterChip(
                    selected = category in selectedCategories,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category) }
                )
            }
        }
    }
}

// =================================================================================
// LOGIC XỬ LÝ DIALOG
// =================================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HandleDatePickers(viewModel: SearchViewModel, uiState: SearchUiState) {
    if (uiState.showStartDatePicker || uiState.showEndDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = {
                if (uiState.showStartDatePicker) viewModel.showStartDatePicker(false)
                else viewModel.showEndDatePicker(false)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (uiState.showStartDatePicker) viewModel.onStartDateSelected(datePickerState.selectedDateMillis)
                    else viewModel.onEndDateSelected(datePickerState.selectedDateMillis)
                }) { Text(stringResource(id = R.string.action_ok)) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}