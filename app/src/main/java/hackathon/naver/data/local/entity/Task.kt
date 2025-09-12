package hackathon.naver.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val description: String?,
    val deadline: Long,
    val estimatedTime: Int,
    val actualTime: Int? = null,
    val category: String,
    val isHighImpact: Boolean,
    val status: String,
    val createdAt: Long,
    val reminderMinutesBefore: Int? = null,
    val completedAt: Long? = null
)