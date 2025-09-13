package hackathon.naver.features.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import hackathon.naver.util.SettingsDataStore
import kotlinx.coroutines.launch

//region 1. COMPOSABLE MÀN HÌNH CHÍNH (MAIN SCREEN COMPOSABLE)

/**
 * Composable chính cho màn hình Hồ sơ (Profile).
 * Hiển thị các thông tin thống kê hiệu suất tổng quan và cung cấp lối vào cài đặt.
 *
 * @param viewModel ViewModel cung cấp các chỉ số thống kê.
 * @param settingsDataStore Đối tượng để đọc và lưu cài đặt giao diện (chủ đề).
 * @param onNavigateToStats Callback để điều hướng đến màn hình thống kê chi tiết.
 */
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    settingsDataStore: SettingsDataStore,
    onNavigateToStats: () -> Unit
) {
    // --- LẮNG NGHE STATE ---
    val uiState by viewModel.uiState.collectAsState()
    // Lấy trạng thái chủ đề hiện tại từ DataStore, giá trị ban đầu là "System".
    val themeState by settingsDataStore.getTheme.collectAsState(initial = "System")
    val coroutineScope = rememberCoroutineScope()
    var showThemeDialog by remember { mutableStateOf(false) }

    // --- XỬ LÝ DIALOG ---
    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentTheme = themeState,
            onDismiss = { showThemeDialog = false },
            onThemeSelected = { newTheme ->
                coroutineScope.launch {
                    settingsDataStore.saveTheme(newTheme)
                    showThemeDialog = false // Tự động đóng dialog sau khi lưu
                }
            }
        )
    }

    // --- BỐ CỤC GIAO DIỆN ---
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- Khu vực Tổng quan Hiệu suất ---
        item {
            SectionHeader("Tổng quan Hiệu suất")
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StatCard(
                    label = "Hệ số Trì hoãn",
                    value = "%.1fx".format(uiState.procrastinationCoefficient),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "Hoàn thành tuần này",
                    value = "${uiState.tasksCompletedThisWeek} tasks",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Xem thống kê chi tiết →",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToStats)
                    .padding(all = 8.dp)
            )
        }

        // --- Khu vực Cài đặt ---
        item {
            Divider(modifier = Modifier.padding(vertical = 4.dp))
            Spacer(modifier = Modifier.height(8.dp))
            SectionHeader("Cài đặt Giao diện")
            SettingItem(
                title = "Chủ đề",
                selectedValue = themeState,
                onClick = { showThemeDialog = true }
            )
        }
    }
}

//endregion


//region 2. CÁC COMPOSABLE CON (CHILD COMPOSABLES)

/** Một Composable đơn giản để hiển thị tiêu đề cho một khu vực (section). */
@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

/** Một Composable dạng thẻ để hiển thị một chỉ số thống kê. */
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

/** Một Composable để hiển thị một mục cài đặt có thể nhấn vào. */
@Composable
private fun SettingItem(title: String, selectedValue: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(selectedValue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = "Navigate")
    }
}

/**
 * Composable hiển thị một Dialog cho phép người dùng chọn chủ đề (Sáng, Tối, Hệ thống).
 *
 * @param currentTheme Chủ đề hiện tại đang được lưu ("Light", "Dark", "System").
 * @param onDismiss Callback khi người dùng muốn đóng dialog.
 * @param onThemeSelected Callback trả về chủ đề mới được chọn ("Light", "Dark", "System").
 */
@Composable
private fun ThemeSelectionDialog(
    currentTheme: String,
    onDismiss: () -> Unit,
    onThemeSelected: (String) -> Unit
) {
    // Ánh xạ giữa giá trị lưu trữ ("System") và văn bản hiển thị ("Theo hệ thống").
    val themesToDisplay = listOf("Sáng", "Tối", "Theo hệ thống")
    val displayToValueMap = mapOf("Sáng" to "Light", "Tối" to "Dark", "Theo hệ thống" to "System")
    val valueToDisplayMap = mapOf("Light" to "Sáng", "Dark" to "Tối", "System" to "Theo hệ thống")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chọn chủ đề") },
        text = {
            // selectableGroup cho phép các dịch vụ hỗ trợ nhận biết đây là một nhóm các lựa chọn duy nhất.
            Column(Modifier.selectableGroup()) {
                themesToDisplay.forEach { themeText ->
                    val themeValue = displayToValueMap[themeText]!!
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
                        RadioButton(
                            selected = isSelected,
                            onClick = null // onClick được xử lý bởi modifier `selectable`
                        )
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
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

//endregion