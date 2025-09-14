package hackathon.naver

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import hackathon.naver.util.NotificationWorker

/**
 * Lớp Application tùy chỉnh cho ứng dụng.
 * Lớp này được khởi tạo một lần duy nhất khi ứng dụng bắt đầu.
 * Nó là nơi lý tưởng để thực hiện các tác vụ khởi tạo toàn cục.
 */
class MyApplication : Application() {

    /**
     * Được gọi khi ứng dụng được tạo.
     * Chúng ta sử dụng nó để thực hiện các thiết lập ban đầu cần thiết cho toàn bộ ứng dụng.
     */
    override fun onCreate() {
        super.onCreate()

        // Khởi tạo kênh thông báo (Notification Channel) ngay khi ứng dụng khởi động.
        createNotificationChannel()
    }

    /**
     * Tạo một Notification Channel để gửi các thông báo nhắc nhở công việc.
     * Việc tạo kênh là bắt buộc đối với các ứng dụng nhắm đến Android 8.0 (API 26) trở lên.
     */
    private fun createNotificationChannel() {
        // Chỉ thực hiện trên Android 8.0 (Oreo) trở lên.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NotificationWorker.CHANNEL_ID,
                NotificationWorker.CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH // Đặt mức độ ưu tiên cao để thông báo xuất hiện dạng heads-up.
            ).apply {
                description = "Kênh dành cho các thông báo nhắc nhở công việc."
            }

            // Lấy NotificationManager của hệ thống.
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Đăng ký kênh với hệ thống. Kênh chỉ cần được tạo một lần.
            notificationManager.createNotificationChannel(channel)
        }
    }
}