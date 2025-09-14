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
 * Lớp cơ sở dữ liệu chính của ứng dụng, được xây dựng dựa trên Room.
 * Nó định nghĩa các bảng (entities), phiên bản (version) và cung cấp quyền truy cập vào các DAOs.
 */
@Database(entities = [Task::class, Category::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    //region Abstract DAO Providers

    /**
     * Cung cấp quyền truy cập vào các thao tác dữ liệu cho Task.
     */
    abstract fun taskDao(): TaskDao

    /**
     * Cung cấp quyền truy cập vào các thao tác dữ liệu cho Category.
     */
    abstract fun categoryDao(): CategoryDao

    //endregion

    /**
     * Đối tượng đồng hành (Companion Object) để triển khai mẫu Singleton,
     * đảm bảo chỉ có một instance duy nhất của cơ sở dữ liệu trong toàn bộ ứng dụng.
     */
    companion object {
        /**
         * Annotation @Volatile đảm bảo rằng giá trị của INSTANCE luôn là mới nhất
         * và an toàn khi truy cập từ nhiều luồng.
         */
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Lấy về hoặc tạo mới một thể hiện (instance) của AppDatabase.
         * @param context Context của ứng dụng, được sử dụng để khởi tạo database.
         * @return Thể hiện Singleton của AppDatabase.
         */
        fun getDatabase(context: Context): AppDatabase {
            // Sử dụng toán tử Elvis (?:) để trả về instance hiện có hoặc
            // thực hiện khối synchronized để tạo mới một cách an toàn.
            return INSTANCE ?: synchronized(this) {
                // Kiểm tra lại bên trong khối synchronized để tránh tạo nhiều instance
                // nếu nhiều luồng cùng vượt qua kiểm tra đầu tiên.
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smart_focus_database" // Tên file cơ sở dữ liệu
                )
                    // Chiến lược migration: Xóa và tạo lại CSDL nếu không có kịch bản migration phù hợp.
                    // Hữu ích trong quá trình phát triển, nhưng cần cẩn trọng trong môi trường production.
                    .fallbackToDestructiveMigration()
                    // Thêm callback để chèn dữ liệu ban đầu khi CSDL được tạo lần đầu.
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    /**
     * Callback để thực hiện các hành động khi cơ sở dữ liệu được tạo.
     * Được sử dụng để điền (populate) các dữ liệu mặc định.
     */
    private class DatabaseCallback : RoomDatabase.Callback() {
        /**
         * Được gọi một lần duy nhất, ngay sau khi CSDL được tạo thành công.
         */
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                // Khởi chạy coroutine trên luồng IO để thực hiện các thao tác với CSDL
                // mà không làm ảnh hưởng đến luồng chính (UI).
                CoroutineScope(Dispatchers.IO).launch {
                    populateInitialCategories(database.categoryDao())
                }
            }
        }

        /**
         * Chèn các danh mục (Category) mặc định vào cơ sở dữ liệu.
         * @param categoryDao DAO để thực hiện thao tác chèn.
         */
        private suspend fun populateInitialCategories(categoryDao: CategoryDao) {
            val defaultCategories = listOf(
                Category(name = "Học tập"),
                Category(name = "Dự án nhóm"),
                Category(name = "Việc làm thêm"),
                Category(name = "Cá nhân")
            )
            defaultCategories.forEach { categoryDao.insertCategory(it) }
        }
    }
}