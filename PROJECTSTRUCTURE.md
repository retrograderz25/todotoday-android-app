### Cấu trúc Thư mục Dự án

#### I. Cấu trúc Tổng quan

```
.
├── app/                      # Module chính của ứng dụng
│   ├── build/                # Chứa các file được tạo ra trong quá trình build
│   └── src/                  # Chứa toàn bộ mã nguồn của ứng dụng
│       ├── androidTest/      # Mã nguồn cho các bài test giao diện (Instrumentation Tests)
│       ├── main/             # Mã nguồn chính của ứng dụng
│       │   ├── java/         # Thư mục gốc cho mã nguồn Kotlin/Java
│       │   ├── res/          # Thư mục tài nguyên (hình ảnh, layout, string...)
│       │   └── AndroidManifest.xml # File khai báo cốt lõi của ứng dụng
│       └── test/             # Mã nguồn cho các bài test logic (Unit Tests)
│
├── gradle/                   # Chứa các file cấu hình của Gradle Wrapper
│
├── .gitignore                # Các file và thư mục được Git bỏ qua
├── build.gradle.kts          # File cấu hình build cho toàn bộ dự án
├── libs.versions.toml        # File quản lý phiên bản các thư viện tập trung (Catalog)
├── gradlew                   # Script thực thi Gradle trên Linux/macOS
├── gradlew.bat               # Script thực thi Gradle trên Windows
└── settings.gradle.kts       # File cài đặt cho các module trong dự án
```

---

#### II. Chi tiết Cấu trúc Mã nguồn (`app/src/main/java/hackathon/naver`)

```
hackathon.naver
│
├── data/                     # LỚP DỮ LIỆU (Data Layer): Xử lý và quản lý dữ liệu.
│   ├── local/                # Nguồn dữ liệu cục bộ (trên thiết bị).
│   │   ├── dao/              # Data Access Objects: Giao diện truy vấn DB cho Room.
│   │   │   ├── CategoryDao.kt
│   │   │   └── TaskDao.kt
│   │   │
│   │   └── entity/           # Entities: Các bảng dữ liệu cho Room.
│   │       ├── Category.kt
│   │       ├── Task.kt
│   │       └── TaskStatus.kt
│   │
│   ├── AppDatabase.kt        # Khởi tạo và quản lý cơ sở dữ liệu Room.
│   ├── Converters.kt         # Chuyển đổi kiểu dữ liệu phức tạp cho Room.
│   │
│   └── repository/           # Repository Pattern: Trung gian truy cập dữ liệu.
│       └── TaskRepository.kt
│
├── features/                 # LỚP TRÌNH BÀY (Presentation Layer): Các màn hình (tính năng).
│   │
│   ├── add_edit_task/        # Tính năng: Thêm/Sửa công việc.
│   │   ├── AddEditTaskScreen.kt
│   │   └── AddEditTaskViewModel.kt
│   │
│   ├── all_tasks/            # Tính năng: Danh sách tất cả công việc.
│   │   ├── AllTasksViewModel.kt
│   │   └── AllTasksViewModelFactory.kt
│   │
│   ├── calendar/             # Tính năng: Lịch công việc.
│   │   └── CalendarScreen.kt
│   │
│   ├── focus_zone/           # Tính năng: Màn hình Tập trung (chính).
│   │   ├── FocusZoneScreen.kt
│   │   ├── FocusZoneViewModel.kt
│   │   └── FocusZoneViewModelFactory.kt
│   │
│   ├── main/                 # Màn hình khung chính.
│   │   └── MainScreen.kt
│   │
│   ├── profile/              # Tính năng: Thông tin người dùng.
│   │   ├── ProfileScreen.kt
│   │   └── ProfileViewModel.kt
│   │
│   ├── search/               # Tính năng: Tìm kiếm.
│   │   ├── SearchScreen.kt
│   │   ├── SearchViewModel.kt
│   │   └── SearchViewModelFactory.kt
│   │
│   ├── shared/               # Các thành phần được chia sẻ giữa nhiều tính năng.
│   │   ├── SharedAppBarViewModel.kt
│   │   ├── TaskDisplayInfo.kt  # Wrapper class để chuẩn bị dữ liệu Task cho UI.
│   │   └── TaskListView.kt       # Composable hiển thị danh sách task tái sử dụng.
│   │
│   └── stats/                # Tính năng: Thống kê.
│       ├── StatsScreen.kt
│       ├── StatsViewModel.kt
│       └── StatsViewModelFactory.kt
│
├── navigation/               # LỚP ĐIỀU HƯỚNG: Quản lý luồng di chuyển giữa các màn hình.
│   └── AppNavigation.kt
│
├── ui/                       # CÁC THÀNH PHẦN UI CHUNG
│   ├── components/           # Các Composable nhỏ, có thể tái sử dụng.
│   │   ├── SwipeableTask.kt
│   │   └── TaskCard.kt
│   │
│   └── theme/                # Theme và Style của ứng dụng.
│       ├── Color.kt
│       ├── Theme.kt
│       └── Type.kt
│
├── util/                     # CÁC LỚP TIỆN ÍCH
│   ├── DateFormatter.kt      # Các hàm định dạng ngày tháng.
│   ├── SettingsDataStore.kt  # Quản lý cài đặt người dùng bằng DataStore.
│   └── ThemeOption.kt
│
└── MainActivity.kt           # Activity duy nhất, điểm khởi đầu của ứng dụng Compose.
```