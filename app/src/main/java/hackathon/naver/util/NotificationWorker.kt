package hackathon.naver.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import hackathon.naver.MainActivity
import hackathon.naver.R

/**
 * Một Worker được quản lý bởi WorkManager để hiển thị thông báo nhắc nhở công việc.
 * Worker này sẽ được kích hoạt vào thời gian đã định trước.
 *
 * @param context Context của ứng dụng.
 * @param workerParams Các tham số cho Worker, bao gồm dữ liệu đầu vào (inputData).
 */
class NotificationWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    /**
     * Phương thức chính thực thi tác vụ nền.
     * Nó sẽ lấy dữ liệu từ inputData, xây dựng và gửi thông báo.
     * @return Result.success() nếu tác vụ hoàn thành thành công.
     */
    override fun doWork(): Result {
        // Lấy dữ liệu công việc được truyền vào Worker.
        // Cung cấp giá trị mặc định nếu dữ liệu không tồn tại.
        val title = inputData.getString(KEY_TASK_TITLE) ?: "Nhắc nhở công việc"
        val message = inputData.getString(KEY_TASK_MESSAGE) ?: "Bạn có một công việc sắp đến hạn!"
        val taskId = inputData.getInt(KEY_TASK_ID, 0) // ID của công việc, dùng làm ID cho thông báo.

        // Gọi hàm để tạo và hiển thị thông báo.
        sendNotification(taskId, title, message)

        // Báo hiệu rằng tác vụ đã hoàn thành thành công.
        return Result.success()
    }

    /**
     * Xây dựng và hiển thị một thông báo trên hệ thống.
     * @param taskId ID của công việc, được dùng làm notification ID để có thể cập nhật hoặc hủy thông báo sau này.
     * @param title Tiêu đề của thông báo.
     * @param message Nội dung của thông báo.
     */
    private fun sendNotification(taskId: Int, title: String, message: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Tạo một Intent để mở MainActivity khi người dùng nhấn vào thông báo.
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        // Bọc Intent trong một PendingIntent.
        // FLAG_UPDATE_CURRENT đảm bảo PendingIntent được cập nhật với dữ liệu mới nếu cần.
        // FLAG_IMMUTABLE tăng cường bảo mật.
        val pendingIntent = PendingIntent.getActivity(context, taskId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        // Xây dựng đối tượng thông báo.
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // TODO: Thay bằng icon phù hợp của ứng dụng.
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH) // Ưu tiên cao để thông báo xuất hiện dạng heads-up.
            .setContentIntent(pendingIntent) // Thiết lập hành động khi nhấn vào thông báo.
            .setAutoCancel(true) // Thông báo sẽ tự động biến mất sau khi người dùng nhấn vào.
            .build()

        // Gửi thông báo. Sử dụng taskId làm ID cho thông báo để đảm bảo mỗi công việc
        // có một thông báo riêng biệt.
        notificationManager.notify(taskId, notification)
    }

    /**
     * Companion object chứa các hằng số được sử dụng trong Worker.
     * Việc định nghĩa chúng ở đây giúp quản lý tập trung và tránh lỗi gõ sai chuỗi.
     */
    companion object {
        // Hằng số cho Notification Channel (bắt buộc từ Android 8.0 trở lên).
        const val CHANNEL_ID = "task_reminders_channel"
        const val CHANNEL_NAME = "Task Reminders"

        // Các khóa (key) để truyền và nhận dữ liệu qua WorkManager's Data object.
        const val KEY_TASK_ID = "task_id"
        const val KEY_TASK_TITLE = "task_title"
        const val KEY_TASK_MESSAGE = "task_message"
    }
}