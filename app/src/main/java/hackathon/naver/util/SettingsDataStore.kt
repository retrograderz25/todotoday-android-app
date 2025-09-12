package hackathon.naver.util

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Khởi tạo DataStore sử dụng delegate
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsDataStore(private val context: Context) {

    // Khóa để lưu trữ giá trị theme
    private val themeKey = stringPreferencesKey("app_theme")

    // Lấy ra lựa chọn theme dưới dạng Flow
    val getTheme: Flow<String> = context.dataStore.data
        .map { preferences ->
            // Trả về giá trị đã lưu, hoặc "System" nếu chưa có
            preferences[themeKey] ?: "System"
        }

    // Lưu lựa chọn theme mới
    suspend fun saveTheme(themeValue: String) {
        context.dataStore.edit { settings ->
            settings[themeKey] = themeValue
        }
    }
}