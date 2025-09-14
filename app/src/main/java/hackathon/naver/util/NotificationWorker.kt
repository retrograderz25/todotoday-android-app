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

class NotificationWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    override fun doWork(): Result {
        val title = inputData.getString(KEY_TASK_TITLE) ?: "Nhắc nhở công việc"
        val message = inputData.getString(KEY_TASK_MESSAGE) ?: "Bạn có một công việc sắp đến hạn!"
        val taskId = inputData.getInt(KEY_TASK_ID, 0)

        sendNotification(taskId, title, message)

        return Result.success()
    }

    private fun sendNotification(taskId: Int, title: String, message: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Tạo intent để mở lại ứng dụng khi nhấn vào thông báo
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(context, taskId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // Thay bằng icon phù hợp của bạn
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true) // Tự động xóa thông báo khi nhấn vào
            .build()

        // Gửi thông báo. ID là taskId để đảm bảo mỗi thông báo là duy nhất.
        notificationManager.notify(taskId, notification)
    }

    companion object {
        const val CHANNEL_ID = "task_reminders_channel"
        const val CHANNEL_NAME = "Task Reminders"
        const val KEY_TASK_ID = "task_id"
        const val KEY_TASK_TITLE = "task_title"
        const val KEY_TASK_MESSAGE = "task_message"
    }
}