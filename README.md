[![Review Assignment Due Date](https://classroom.github.com/assets/deadline-readme-button-22041afd0340ce965d47ae6ef1cefeee28c7c493a6346c4f15d667ab976d596c.svg)](https://classroom.github.com/a/zqVInknP)
# To-Do App – Preliminary Assignment Submission

⚠️ Please complete **all sections marked with the ✍️ icon** — these are required for your submission.

👀 Please Check ASSIGNMENT.md file in this repository for assignment requirements.

## 🚀 Project Setup & Usage
**How to install and run your project:**  
1. Clone this repository  
   - `git clone https://github.com/NAVER-Vietnam-AI-Hackathon/mobile-track-naver-vietnam-ai-hackathon-retrograderz25.git`
2. Open the project in Android Studio
3. Let Gradle sync and download dependencies
4. Connect an Android device or start an emulator
5. Build and run the app (`Run > Run 'app'`)

## 🔗 Deployed Web URL or APK file
[Download APK](https://drive.google.com/drive/folders/1Cv5M2ZPI6X2rW95QXpy8GnOaDG_25G-Z?usp=drive_link)

## 🎥 Demo Video
**Demo video link (≤ 2 minutes):**  
[Video Demo Here](https://youtube.com/shorts/AaN01N68cjk)    

## 💻 Project Introduction

### a. Overview

**todotoday** is a modern, minimalist To-Do application built specifically to address the time management challenges faced by Vietnamese university students. Instead of being just another list, this app acts as an intelligent assistant. It helps users prioritize their tasks based on the proven **Eisenhower Matrix** (Urgent/Important) and their personal habits, guiding them to focus on what truly matters right now and reduce procrastination.  

![Language](https://img.shields.io/badge/language-Kotlin-blue.svg)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-green.svg)
![Architecture](https://img.shields.io/badge/arch-MVVM-orange.svg)
![License](https://img.shields.io/badge/license-MIT-lightgrey.svg)

### b. Key Features & Function Manual

- ✏️ **Full CRUD Operations:** Add, edit, and delete tasks with an intuitive interface.
- ✅ **Track Your Progress:** Easily mark tasks as complete.
- 💾 **Persistent Storage:** All tasks are saved locally using a robust Room database, ensuring your data is always safe.
- 🔔 **Proactive Notifications:** The app schedules background reminders for tasks approaching their deadline, helping you stay on track and avoid last-minute rushes.
- 🎨 **Theme Customization:** Personalize the app's appearance by choosing between Light, Dark, or System-default.  
- 📊 **Multiple Views:**
  - **Focus Zone:** See your most urgent and important tasks right now.
  - **Schedule View:** A timeline view to plan your week ahead.
  - **Calendar View:** Visualize deadlines and organize appointments.
  - **Personal & Stats:** Review your productivity patterns and customize the app.
- 🔍 **Search & Filter:** Instantly find any task and filter your view by user-defined categories.

### c. Unique Features (What’s special about this app?) 

-   **🧠 Intelligent Prioritization (Eisenhower Matrix):** Unlike standard to-do lists, the app's core logic automatically sorts tasks into a **"Focus Zone"** (Urgent & Important) and a **"Schedule"** view (Important, Not Urgent). This actively guides you, reducing the mental load of deciding what to work on next.
-   **🎨 Deadline-Aware UI:** The interface provides subtle but clear **visual cues** for tasks nearing their deadline (e.g., colored borders, icons), creating a gentle sense of urgency without causing stress.
-   **✨ Clean & Minimalist Experience:** Built with **Jetpack Compose** and a carefully crafted Material 3 color system, the app offers a clutter-free and aesthetically pleasing experience, designed to **calm the chaos** of student life, not add to it.

### d. Technology Stack and Implementation Methods

-   **Language:** **Kotlin**
-   **UI Framework:** **Jetpack Compose** for a fully declarative, modern UI.
-   **Database:** **Room** for robust, local persistent storage.
-   **Architecture:** **MVVM (Model-View-ViewModel)** to create a scalable and maintainable separation of concerns.
-   **Asynchronous Programming:** **Kotlin Coroutines** and **StateFlow** for managing background tasks and updating the UI reactively without blocking the main thread.
-   **Background Processing:** **WorkManager** for scheduling reliable, deferred background tasks, specifically for checking deadlines and triggering notifications even when the app is not running.  
-   **Navigation:** **Navigation Compose** for handling all in-app navigation between screens.

### e. Service Architecture & Database structure (when used)

-   **Room Database Structure:**  
    - **`Task` Entity:** A single-table database schema defined with columns:  
      -   `id`: Int (Primary Key, Auto-generated)  
      -   `title`: String  
      -   `description`: String?
      -   `deadline`: Long (Unix Timestamp)  
      -   `estimatedTime`: Int (in minutes)  
      -   `category`: String  
      -   `isHighImpact`: Boolean (Used for "Important" classification)  
      -   `status`: String ("TODO", "DONE")  
    - **`TaskDao`:** A Data Access Object interface with methods for all CRUD operations (`@Insert`, `@Query`, `@Update`, `@Delete`).  
-   **MVVM Architecture Flow:**  
    - **View (Composable Screens):** Observes state changes from the ViewModel and displays the data. User interactions are sent to the ViewModel.
    - **ViewModel:** Contains the business logic. It fetches data from the Repository, processes it (e.g., filtering for the Focus Zone), and exposes it to the View via `StateFlow`.
    - **Repository:** The single source of truth for data. It abstracts the data source, fetching data from the `TaskDao` and providing a clean API for the ViewModel.

## 🧠 Reflection

### a. If you had more time, what would you expand?

- **Cloud Sync & Authentication:** Implement Firebase Authentication and Firestore to allow users to sign in and sync their tasks across multiple devices seamlessly.
- **Proactive Notifications:** Build a robust notification system using `WorkManager` to send smart reminders, such as "Your project is due in 24 hours, and you estimated it takes 3 hours. It's a good time to start now!"
- **Enhanced Analytics & Gamification:** Create a dedicated dashboard with charts showing task completion trends by category, productivity peaks during the day, and add badges or a point system to motivate users.
- **Theme Customization:** Allow users to choose from different color themes and personalize the app's appearance.

### b. If you integrate AI APIs more for your app, what would you do?

- Integrate a natural language processing API to allow users to add tasks via voice or text commands.
- Use AI to auto-schedule tasks based on user habits and calendar availability.
- Provide personalized productivity tips and motivational messages.
- Analyze a user's task completion history (estimated vs. actual time) to learn their personal "procrastination coefficient." The app could then provide more realistic deadline warnings.
- **AI-Powered Task Breakdown:** Integrate the **Gemini API** with a "Break down this task" feature. A user could input a large task, and the AI would suggest smaller, manageable sub-tasks.

## ✅ Checklist
- [x] Code runs without errors  
- [x] All required features implemented (add/edit/delete/complete tasks)  
- [x] All ✍️ sections are filled
