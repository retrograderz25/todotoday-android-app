package hackathon.naver.data.local.dao

import androidx.room.*
import hackathon.naver.data.local.entity.Task
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task)

    @Update
    suspend fun updateTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)

    @Query("SELECT * FROM tasks ORDER BY deadline ASC")
    fun getAllTasks(): Flow<List<Task>>

    @Query("SELECT * from tasks WHERE id = :id")
    suspend fun getTaskById(id: Int): Task?

    @RawQuery
    suspend fun searchTasksRaw(query: SupportSQLiteQuery): List<Task>
}
