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
 * Định nghĩa một extension property cho Context để khởi tạo và cung cấp một thể hiện (instance)
 * duy nhất của DataStore trên toàn ứng dụng.
 * Tên của file preferences sẽ là "settings".
 */
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Lớp quản lý việc lưu và truy xuất các cài đặt của ứng dụng bằng Jetpack DataStore.
 * Cung cấp một cách an toàn và không đồng bộ để lưu trữ các cặp key-value đơn giản.
 *
 * @param context Context của ứng dụng, cần thiết để truy cập vào DataStore.
 */
class SettingsDataStore(private val context: Context) {

    /**
     * Khai báo một khóa (key) kiểu chuỗi để định danh giá trị theme trong DataStore.
     * Tên khóa là "app_theme".
     */
    private val themeKey = stringPreferencesKey("app_theme")

    /**
     * Một Flow (luồng dữ liệu) phát ra giá trị theme hiện tại mỗi khi nó thay đổi.
     * Giao diện người dùng (UI) có thể lắng nghe luồng này để tự động cập nhật.
     */
    val getTheme: Flow<String> = context.dataStore.data
        .map { preferences ->
            // Truy xuất giá trị theme từ preferences bằng khóa đã định nghĩa.
            // Nếu không tìm thấy giá trị (lần đầu mở app), sẽ trả về giá trị mặc định là "System".
            preferences[themeKey] ?: "System"
        }

    /**
     * Lưu lựa chọn theme của người dùng vào DataStore.
     * Đây là một suspend function, cần được gọi từ một coroutine.
     *
     * @param themeValue Giá trị theme cần lưu (ví dụ: "Light", "Dark", "System").
     */
    suspend fun saveTheme(themeValue: String) {
        context.dataStore.edit { settings ->
            settings[themeKey] = themeValue
        }
    }
}