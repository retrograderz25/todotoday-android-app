package hackathon.naver.features.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import hackathon.naver.R
import hackathon.naver.util.SettingsDataStore
import kotlinx.coroutines.launch

// =================================================================================
// COMPOSABLE MÀN HÌNH CHÍNH
// =================================================================================

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    settingsDataStore: SettingsDataStore,
    onNavigateToStats: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val themeState by settingsDataStore.getTheme.collectAsState(initial = "System")
    var showThemeDialog by remember { mutableStateOf(false) }

    if (showThemeDialog) {
        val coroutineScope = rememberCoroutineScope()
        ThemeSelectionDialog(
            currentTheme = themeState,
            onDismiss = { showThemeDialog = false },
            onThemeSelected = { newTheme ->
                coroutineScope.launch {
                    settingsDataStore.saveTheme(newTheme)
                    showThemeDialog = false
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PerformanceSection(uiState, onNavigateToStats)
        }
        item {
            SettingsSection(themeState) { showThemeDialog = true }
        }
    }
}

// =================================================================================
// CÁC COMPOSABLE CẤU TRÚC PHỤ
// =================================================================================

@Composable
private fun PerformanceSection(
    uiState: ProfileUiState,
    onNavigateToStats: () -> Unit
) {
    SectionHeader(title = stringResource(id = R.string.profile_section_performance))
    Spacer(modifier = Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        StatCard(
            label = stringResource(id = R.string.profile_stat_procrastination),
            value = "%.1fx".format(uiState.procrastinationCoefficient),
            modifier = Modifier.weight(1f)
        )
        StatCard(
            label = stringResource(id = R.string.profile_stat_completed_week),
            value = "${uiState.tasksCompletedThisWeek}",
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = stringResource(id = R.string.profile_view_detailed_stats),
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onNavigateToStats).padding(all = 8.dp)
    )
}

@Composable
private fun SettingsSection(
    currentTheme: String,
    onThemeClick: () -> Unit
) {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        thickness = DividerDefaults.Thickness,
        color = DividerDefaults.color
    )
    Spacer(modifier = Modifier.height(8.dp))
    SectionHeader(title = stringResource(id = R.string.profile_section_settings))

    val themeDisplayValue = when (currentTheme) {
        "Light" -> stringResource(id = R.string.theme_light)
        "Dark" -> stringResource(id = R.string.theme_dark)
        else -> stringResource(id = R.string.theme_system)
    }

    SettingItem(
        title = stringResource(id = R.string.profile_setting_theme),
        selectedValue = themeDisplayValue,
        onClick = onThemeClick
    )
}

// =================================================================================
// CÁC COMPOSABLE CON (UI Components)
// =================================================================================

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SettingItem(title: String, selectedValue: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(selectedValue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = stringResource(id = R.string.cd_navigate_forward))
    }
}

@Composable
private fun ThemeSelectionDialog(
    currentTheme: String,
    onDismiss: () -> Unit,
    onThemeSelected: (String) -> Unit
) {
    val themeDisplayOptions = stringArrayResource(id = R.array.theme_options)
    val themeValueOptions = listOf("Light", "Dark", "System") // Giá trị thực tế để lưu

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.theme_dialog_title)) },
        text = {
            Column(Modifier.selectableGroup()) {
                themeDisplayOptions.forEachIndexed { index, themeText ->
                    val themeValue = themeValueOptions[index]
                    val isSelected = currentTheme == themeValue
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .selectable(
                                selected = isSelected,
                                onClick = { onThemeSelected(themeValue) },
                                role = Role.RadioButton
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = isSelected, onClick = null)
                        Text(
                            text = themeText,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(id = R.string.action_close)) }
        }
    )
}