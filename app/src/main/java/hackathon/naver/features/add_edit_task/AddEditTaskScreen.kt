package hackathon.naver.features.add_edit_task

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import hackathon.naver.R
import hackathon.naver.ui.components.ManageCategoriesDialog
import hackathon.naver.ui.components.ManageCategoriesDialogState
import hackathon.naver.util.DateFormatter
import java.util.Calendar

// =================================================================================
// COMPOSABLE MÀN HÌNH CHÍNH
// =================================================================================

@Composable
fun AddEditTaskScreen(
    viewModel: AddEditTaskViewModel,
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // Xử lý các hiệu ứng phụ (Side-effects) như điều hướng và focus
    ScreenSideEffects(uiState, onNavigateUp)

    // Quản lý và hiển thị các dialog cần thiết
    ScreenDialogs(viewModel, uiState)

    Scaffold(
        topBar = {
            AddEditTaskTopAppBar(
                isNewTask = uiState.isNewTask,
                isSaveEnabled = uiState.isSaveButtonEnabled,
                onNavigateUp = onNavigateUp,
                onSaveTask = viewModel::saveTask,
                onDeleteTask = { viewModel.showDeleteConfirmDialog(true) }
            )
        },
    ) { innerPadding ->
        TaskInputForm(
            modifier = Modifier.padding(innerPadding),
            uiState = uiState,
            viewModel = viewModel
        )
    }
}

// =================================================================================
// CÁC COMPOSABLE CẤU TRÚC CHÍNH
// =================================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditTaskTopAppBar(
    isNewTask: Boolean,
    isSaveEnabled: Boolean,
    onNavigateUp: () -> Unit,
    onSaveTask: () -> Unit,
    onDeleteTask: () -> Unit
) {
    TopAppBar(
        title = {
            val titleRes = if (isNewTask) R.string.add_task_title else R.string.edit_task_title
            Text(stringResource(id = titleRes))
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        ),
        navigationIcon = {
            IconButton(onClick = onNavigateUp) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(id = R.string.cd_navigate_back)
                )
            }
        },
        actions = {
            TextButton(onClick = onSaveTask, enabled = isSaveEnabled) {
                Text(
                    text = stringResource(id = R.string.save_button),
                    color = MaterialTheme.colorScheme.onPrimary.copy(
                        alpha = if (isSaveEnabled) 1f else 0.5f
                    )
                )
            }
            if (!isNewTask) {
                IconButton(onClick = onDeleteTask) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(id = R.string.cd_delete_task)
                    )
                }
            }
        }
    )
}

@Composable
private fun TaskInputForm(
    modifier: Modifier = Modifier,
    uiState: AddEditTaskUiState,
    viewModel: AddEditTaskViewModel
) {
    val focusRequester = remember { FocusRequester() }

    // Tự động focus vào trường tiêu đề khi vào màn hình "Thêm mới"
    LaunchedEffect(uiState.isNewTask) {
        if (uiState.isNewTask) {
            focusRequester.requestFocus()
        }
    }

    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(0.dp)) // Padding top từ Scaffold

        OutlinedTextField(
            value = uiState.title,
            onValueChange = viewModel::onTitleChange,
            label = { Text(stringResource(id = R.string.title_label)) },
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            singleLine = true,
            isError = uiState.title.isBlank()
        )

        DeadlineSelector(
            deadline = uiState.deadline,
            onClick = { viewModel.showDatePicker(true) }
        )

        CategoryChipGroup(
            selectedCategory = uiState.category,
            availableCategories = uiState.availableCategories,
            onCategorySelected = viewModel::onCategoryChange,
            onManageClick = { viewModel.showManageCategoriesDialog(true) }
        )

        PriorityChipGroup(
            selectedPriority = uiState.priority,
            onPrioritySelected = viewModel::onPriorityChange
        )

        ReminderSelector(
            reminderMinutes = uiState.reminderMinutes,
            confirmationText = uiState.reminderConfirmationText,
            onClick = { viewModel.showReminderDialog(true) }
        )

        OutlinedTextField(
            value = uiState.estimatedTime,
            onValueChange = viewModel::onEstimatedTimeChange,
            label = { Text(stringResource(id = R.string.estimated_time_label)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        OutlinedTextField(
            value = uiState.description,
            onValueChange = viewModel::onDescriptionChange,
            label = { Text(stringResource(id = R.string.description_label)) },
            modifier = Modifier.fillMaxWidth().height(120.dp)
        )

        Spacer(Modifier.height(320.dp))
    }
}

// =================================================================================
// CÁC COMPOSABLE CON (UI Components)
// =================================================================================

@Composable
private fun DeadlineSelector(deadline: Long, onClick: () -> Unit) {
    Column {
        Text(stringResource(id = R.string.deadline_label), style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.DateRange, contentDescription = stringResource(id = R.string.cd_select_deadline))
            Spacer(modifier = Modifier.width(8.dp))
            Text(DateFormatter.formatDeadlineForDisplay(deadline))
        }
    }
}

@Composable
private fun ReminderSelector(reminderMinutes: Int?, confirmationText: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(onClick = onClick)) {
        val isEnabled = reminderMinutes != null
        val iconColor = if (isEnabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
        Icon(Icons.Default.Notifications, stringResource(id = R.string.cd_reminder_icon), tint = iconColor)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(stringResource(id = R.string.reminder_label), style = MaterialTheme.typography.bodyLarge)
            if (isEnabled) {
                Text(
                    text = confirmationText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryChipGroup(
    selectedCategory: String,
    availableCategories: List<String>,
    onCategorySelected: (String) -> Unit,
    onManageClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(id = R.string.category_label), style = MaterialTheme.typography.labelLarge)
            IconButton(onClick = onManageClick, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.Edit, stringResource(id = R.string.cd_manage_categories))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(availableCategories) { category ->
                val isSelected = category == selectedCategory
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, stringResource(id = R.string.cd_selected_icon)) }
                    } else null
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PriorityChipGroup(selectedPriority: Priority?, onPrioritySelected: (Priority) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        val context = LocalContext.current
        FilterChip(
            selected = selectedPriority == Priority.IMPORTANT,
            onClick = { onPrioritySelected(Priority.IMPORTANT) },
            label = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🔥")
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(id = R.string.priority_important_label))
                }
            },
            modifier = Modifier.weight(1f)
        )
        FilterChip(
            selected = selectedPriority == Priority.NORMAL,
            onClick = { onPrioritySelected(Priority.NORMAL) },
            label = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("⭐")
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(id = R.string.priority_normal_label))
                }
            },
            modifier = Modifier.weight(1f)
        )
    }
}

// =================================================================================
// LOGIC XỬ LÝ SIDE-EFFECTS & DIALOGS
// =================================================================================

@Composable
private fun ScreenSideEffects(uiState: AddEditTaskUiState, onNavigateUp: () -> Unit) {
    LaunchedEffect(uiState.isTaskSaved, uiState.isTaskDeleted) {
        if (uiState.isTaskSaved || uiState.isTaskDeleted) {
            onNavigateUp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScreenDialogs(viewModel: AddEditTaskViewModel, uiState: AddEditTaskUiState) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = uiState.deadline)
    val timePickerState = rememberTimePickerState(
        initialHour = Calendar.getInstance().apply { timeInMillis = uiState.deadline }.get(Calendar.HOUR_OF_DAY),
        initialMinute = Calendar.getInstance().apply { timeInMillis = uiState.deadline }.get(Calendar.MINUTE)
    )

    if (uiState.showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { viewModel.showDatePicker(false) },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let(viewModel::onDeadlineDateSelected)
                }) { Text(stringResource(id = R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showDatePicker(false) }) { Text(stringResource(id = R.string.action_cancel)) }
            }
        ) { DatePicker(state = datePickerState) }
    }

    if (uiState.showTimePicker) {
        TimePickerDialog(
            onDismissRequest = { viewModel.showTimePicker(false) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onDeadlineTimeSelected(timePickerState.hour, timePickerState.minute)
                }) { Text(stringResource(id = R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showTimePicker(false) }) { Text(stringResource(id = R.string.action_cancel)) }
            }
        ) { TimePicker(state = timePickerState) }
    }

    if (uiState.showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.showDeleteConfirmDialog(false) },
            title = { Text(stringResource(id = R.string.delete_dialog_title)) },
            text = { Text(stringResource(id = R.string.delete_dialog_text)) },
            confirmButton = {
                TextButton(onClick = viewModel::deleteTask) { Text(stringResource(id = R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showDeleteConfirmDialog(false) }) { Text(stringResource(id = R.string.action_cancel)) }
            }
        )
    }

    if (uiState.showReminderDialog) {
        ReminderSelectionDialog(
            options = viewModel.reminderOptions,
            onDismiss = { viewModel.showReminderDialog(false) },
            onReminderSelected = viewModel::onReminderChange,
            onCustomClick = { viewModel.showCustomReminderDialog(true) }
        )
    }

    if (uiState.showCustomReminderDialog) {
        CustomReminderDialog(
            value = uiState.customReminderValue,
            unit = uiState.customReminderUnit,
            onValueChange = viewModel::onCustomReminderValueChange,
            onUnitChange = viewModel::onCustomReminderUnitChange,
            onConfirm = viewModel::confirmCustomReminder,
            onDismiss = { viewModel.showCustomReminderDialog(false) }
        )
    }

    if (uiState.showManageCategoriesDialog) {
        ManageCategoriesDialog(
            state = ManageCategoriesDialogState(
                categories = uiState.availableCategories,
                newCategoryName = uiState.newCategoryName,
                newCategoryError = uiState.newCategoryError
            ),
            onDismiss = { viewModel.showManageCategoriesDialog(false) },
            onDeleteCategory = viewModel::deleteCategory,
            onNewCategoryNameChange = viewModel::onNewCategoryNameChange,
            onSaveNewCategory = viewModel::saveNewCategory
        )
    }
}


// (Các Composable Dialog như ReminderSelectionDialog, CustomReminderDialog, TimePickerDialog giữ nguyên
// nhưng đã được cập nhật để sử dụng string resources ở phần trên)

@Composable
private fun ReminderSelectionDialog(
    options: Map<String, Int?>,
    onDismiss: () -> Unit,
    onReminderSelected: (Int?) -> Unit,
    onCustomClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.reminder_dialog_title)) },
        text = {
            LazyColumn {
                items(options.entries.toList()) { (text, minutes) ->
                    Text(
                        text = text,
                        modifier = Modifier.fillMaxWidth().clickable { onReminderSelected(minutes) }.padding(vertical = 12.dp)
                    )
                }
                item {
                    Text(
                        text = stringResource(id = R.string.reminder_dialog_custom),
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onCustomClick).padding(vertical = 12.dp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(id = R.string.action_cancel)) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomReminderDialog(
    value: String,
    unit: ReminderUnit,
    onValueChange: (String) -> Unit,
    onUnitChange: (ReminderUnit) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.custom_reminder_dialog_title)) },
        text = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.width(80.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = unit.name,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        ReminderUnit.entries.forEach { reminderUnit ->
                            DropdownMenuItem(
                                text = { Text(reminderUnit.name) },
                                onClick = {
                                    onUnitChange(reminderUnit)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = value.isNotBlank() && value.toIntOrNull() != null) {
                Text(stringResource(id = R.string.action_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(id = R.string.action_cancel)) } }
    )
}

@Composable
fun TimePickerDialog(
    title: String = stringResource(id = R.string.edit_task_title),
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
            modifier = Modifier.width(IntrinsicSize.Min).height(IntrinsicSize.Min)
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                    text = title,
                    style = MaterialTheme.typography.labelMedium
                )
                content()
                Row(modifier = Modifier.height(40.dp).fillMaxWidth()) {
                    Spacer(modifier = Modifier.weight(1f))
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}