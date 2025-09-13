// Tên file: AppDatabase.kt
package hackathon.naver.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import hackathon.naver.data.local.dao.CategoryDao
import hackathon.naver.data.local.dao.TaskDao
import hackathon.naver.data.local.entity.Category
import hackathon.naver.data.local.entity.Task
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Lớp cơ sở dữ liệu chính của ứng dụng, sử dụng Room.
 * Định nghĩa các entity và cung cấp quyền truy cập vào các DAO.
 *
 * @property taskDao Cung cấp quyền truy cập vào các thao tác dữ liệu cho Task.
 * @property categoryDao Cung cấp quyền truy cập vào các thao tác dữ liệu cho Category.
 */
@Database(entities = [Task::class, Category::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        // @Volatile đảm bảo rằng giá trị của INSTANCE luôn được cập nhật và hiển thị
        // cho tất cả các luồng khác nhau.
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Lấy về một thể hiện (instance) duy nhất của AppDatabase.
         * Sử dụng mẫu thiết kế Singleton để ngăn chặn việc có nhiều instance của database
         * được mở cùng một lúc.
         *
         * @param context Context của ứng dụng.
         * @return Thể hiện của AppDatabase.
         */
        fun getDatabase(context: Context): AppDatabase {
            // Chỉ tạo mới instance nếu nó chưa tồn tại.
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smart_focus_database" // Tên file database
                )
                    // Chính sách di chuyển (migration): Xóa và tạo lại database nếu không có
                    // phương án di chuyển phù hợp.
                    .fallbackToDestructiveMigration()
                    // Thêm callback để thực hiện hành động khi database được tạo.
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                // Trả về instance vừa tạo
                instance
            }
        }
    }

    /**
     * Callback được kích hoạt khi cơ sở dữ liệu được tạo lần đầu tiên.
     * Chức năng chính là điền (populate) các dữ liệu mặc định ban đầu.
     */
    private class DatabaseCallback : RoomDatabase.Callback() {
        /**
         * Được gọi sau khi database được tạo nhưng trước khi bất kỳ thao tác nào khác được thực hiện.
         */
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                // Sử dụng CoroutineScope với Dispatchers.IO để thực hiện các thao tác
                // database trên một luồng nền, tránh chặn luồng giao diện người dùng (UI thread).
                CoroutineScope(Dispatchers.IO).launch {
                    populateInitialData(database.categoryDao())
                }
            }
        }

        /**
         * Chèn các danh mục (Category) mặc định vào cơ sở dữ liệu.
         * @param categoryDao DAO để thực hiện thao tác chèn.
         */
        private suspend fun populateInitialData(categoryDao: CategoryDao) {
            categoryDao.insertCategory(Category(name = "Học tập"))
            categoryDao.insertCategory(Category(name = "Dự án nhóm"))
            categoryDao.insertCategory(Category(name = "Việc làm thêm"))
            categoryDao.insertCategory(Category(name = "Cá nhân"))
        }
    }
}