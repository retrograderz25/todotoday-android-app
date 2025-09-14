package hackathon.naver.util

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Extension property cho Context để cung cấp một thể hiện (instance) duy nhất
 * của DataStore trên toàn ứng dụng.
 * Tên của file preferences sẽ là "settings".
 */
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Lớp quản lý việc lưu và truy xuất các cài đặt của ứng dụng bằng Jetpack DataStore.
 * Cung cấp một API an toàn và bất đồng bộ để lưu trữ các cặp key-value đơn giản.
 *
 * @param context Context của ứng dụng, cần thiết để truy cập vào DataStore.
 */
class SettingsDataStore(private val context: Context) {

    /**
     * Khai báo một khóa (key) để định danh giá trị theme trong DataStore.
     * Tên khóa là "app_theme".
     */
    private val themeKey = stringPreferencesKey("app_theme")

    /**
     * Một Flow (luồng dữ liệu) phát ra giá trị theme hiện tại mỗi khi nó thay đổi.
     * Giao diện người dùng (UI) có thể lắng nghe (collect) luồng này để tự động cập nhật.
     */
    val getTheme: Flow<String> = context.dataStore.data
        .map { preferences ->
            // Truy xuất giá trị theme từ preferences bằng khóa đã định nghĩa.
            // Nếu không tìm thấy giá trị (ví dụ: lần đầu mở ứng dụng), sẽ trả về giá trị mặc định là "System".
            preferences[themeKey] ?: "System"
        }

    /**
     * Lưu lựa chọn theme của người dùng vào DataStore.
     * Đây là một suspend function, cần được gọi từ một coroutine hoặc một suspend function khác.
     *
     * @param themeValue Giá trị theme cần lưu (ví dụ: "Light", "Dark", "System").
     */
    suspend fun saveTheme(themeValue: String) {
        context.dataStore.edit { settings ->
            settings[themeKey] = themeValue
        }
    }
}