package hackathon.naver.data.repository

import hackathon.naver.data.local.dao.CategoryDao
import hackathon.naver.data.local.dao.TaskDao
import hackathon.naver.data.local.entity.Category
import hackathon.naver.data.local.entity.Task
import kotlinx.coroutines.flow.Flow
import androidx.sqlite.db.SimpleSQLiteQuery

class TaskRepository(
    private val taskDao: TaskDao,
    private val categoryDao: CategoryDao
) {
    val allTasks: Flow<List<Task>> = taskDao.getAllTasks()
    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()

    suspend fun insertCategory(category: Category) {
        categoryDao.insertCategory(category)
    }

    suspend fun insert(task: Task) {
        taskDao.insertTask(task)
    }

    suspend fun update(task: Task) {
        taskDao.updateTask(task)
    }

    suspend fun delete(task: Task) {
        taskDao.deleteTask(task)
    }

    suspend fun getTaskById(id: Int): Task? {
        return taskDao.getTaskById(id)
    }

    suspend fun searchTasks(
        keyword: String?,
        startDate: Long?,
        endDate: Long?,
        categories: List<String>?
    ): List<Task> {
        val queryBuilder = StringBuilder("SELECT * FROM tasks WHERE 1=1")
        val args = mutableListOf<Any>()

        if (!keyword.isNullOrBlank()) {
            queryBuilder.append(" AND (title LIKE ? OR description LIKE ?)")
            args.add("%$keyword%")
            args.add("%$keyword%")
        }

        if (startDate != null) {
            queryBuilder.append(" AND deadline >= ?")
            args.add(startDate)
        }

        if (endDate != null) {
            queryBuilder.append(" AND deadline <= ?")
            args.add(endDate)
        }

        if (!categories.isNullOrEmpty()) {
            // Xây dựng mệnh đề IN (...) một cách an toàn
            queryBuilder.append(" AND category IN (")
            repeat(categories.size) {
                queryBuilder.append("?")
                if (it < categories.size - 1) {
                    queryBuilder.append(",")
                }
            }
            queryBuilder.append(")")
            args.addAll(categories)
        }

        val query = SimpleSQLiteQuery(queryBuilder.toString(), args.toTypedArray())
        return taskDao.searchTasksRaw(query)
    }
}
