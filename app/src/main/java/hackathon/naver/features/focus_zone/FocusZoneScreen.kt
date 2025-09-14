package hackathon.naver.features.focus_zone

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import hackathon.naver.R
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.shared.TaskListView
import hackathon.naver.ui.components.ManageCategoriesDialog
import hackathon.naver.ui.components.ManageCategoriesDialogState

// =================================================================================
// COMPOSABLE MÀN HÌNH CHÍNH
// =================================================================================

@Composable
fun FocusZoneScreen(
    focusZoneViewModel: FocusZoneViewModel,
    allTasksViewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    val uiState by focusZoneViewModel.uiState.collectAsState()

    // --- Xử lý Dialog Quản lý Danh mục ---
    if (uiState.showManageCategoriesDialog) {
        ManageCategoriesDialog(
            state = ManageCategoriesDialogState(
                categories = uiState.categories,
                newCategoryName = uiState.newCategoryName,
                newCategoryError = uiState.newCategoryError
            ),
            onDismiss = { focusZoneViewModel.showManageCategoriesDialog(false) },
            onDeleteCategory = focusZoneViewModel::deleteCategory,
            onNewCategoryNameChange = focusZoneViewModel::onNewCategoryNameChange,
            onSaveNewCategory = focusZoneViewModel::saveNewCategory
        )
    }

    // --- Animation màu nền ---
    val backgroundColor by animateColorAsState(
        targetValue = if (uiState.isShowingInbox) MaterialTheme.colorScheme.surfaceVariant
        else MaterialTheme.colorScheme.background,
        label = "FocusZoneBackgroundColor"
    )

    // --- Bố cục UI ---
    Column(modifier = Modifier.fillMaxSize().background(backgroundColor)) {
        InboxCard(
            inboxTaskCount = uiState.inboxTasks.size,
            isSelected = uiState.isShowingInbox,
            onClick = { focusZoneViewModel.toggleInboxView(!uiState.isShowingInbox) }
        )

        FilterChipGroup(
            categories = uiState.categories,
            selectedCategory = uiState.selectedCategory,
            onCategorySelected = focusZoneViewModel::selectCategory,
            onManageCategoriesClick = { focusZoneViewModel.showManageCategoriesDialog(true) }
        )

        val tasksToShow = if (uiState.isShowingInbox) uiState.inboxTasks else uiState.focusTasks

        if (tasksToShow.isNotEmpty()) {
            TaskListView(
                taskDisplayInfos = tasksToShow,
                viewModel = allTasksViewModel,
                onTaskClick = onTaskClick
            )
        } else {
            val emptyTextRes = if (uiState.isShowingInbox) R.string.empty_inbox_message
            else R.string.empty_focus_zone_message
            EmptyState(message = stringResource(id = emptyTextRes))
        }
    }
}

// =================================================================================
// CÁC COMPOSABLE CON (UI Components)
// =================================================================================

@Composable
private fun EmptyState(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InboxCard(
    inboxTaskCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 8.dp else 2.dp),
        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(stringResource(id = R.string.inbox_card_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(id = R.string.inbox_card_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "$inboxTaskCount",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterChipGroup(
    categories: List<String>,
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    onManageCategoriesClick: () -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories) { category ->
            val isSelected = category == selectedCategory
            FilterChip(
                selected = isSelected,
                onClick = { onCategorySelected(category) },
                label = { Text(category) },
                leadingIcon = if (isSelected) {
                    { Icon(Icons.Filled.Check, stringResource(id = R.string.cd_selected_icon), Modifier.size(FilterChipDefaults.IconSize)) }
                } else null
            )
        }
        item {
            InputChip(
                selected = false,
                onClick = onManageCategoriesClick,
                label = { Text(stringResource(id = R.string.action_edit)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(id = R.string.cd_manage_categories),
                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                    )
                }
            )
        }
    }
}