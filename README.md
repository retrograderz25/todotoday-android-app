[![Review Assignment Due Date](https://classroom.github.com/assets/deadline-readme-button-22041afd0340ce965d47ae6ef1cefeee28c7c493a6346c4f15d667ab976d596c.svg)](https://classroom.github.com/a/zqVInknP)
# To-Do App – Preliminary Assignment Submission

⚠️ Please complete **all sections marked with the ✍️ icon** — these are required for your submission.

👀 Please Check ASSIGNMENT.md file in this repository for assignment requirements.

## 🚀 Project Setup & Usage
**How to install and run your project:**  
1. Clone this repository  
   - `git clone https://github.com/yourusername/your-repo.git`
2. Open the project in Android Studio
3. Let Gradle sync and download dependencies
4. Connect an Android device or start an emulator
5. Build and run the app (`Run > Run 'app'`)

## 🔗 Deployed Web URL or APK file
[Download APK](https://your-apk-link.com)  
*(Replace with your actual APK link)*

## 🎥 Demo Video
**Demo video link (≤ 2 minutes):**  
[Watch Demo](https://youtu.be/your-demo-link)  
*(Replace with your actual video link)*

## 💻 Project Introduction

### a. Overview

This is a smart To-Do List Android app designed to help students manage their time and tasks efficiently. The app allows users to create, edit, delete, and complete tasks, with persistent storage and multiple views to visualize and analyze productivity.

### b. Key Features & Function Manual

- **Add/Edit/Delete Tasks:** Easily manage your to-do items with full CRUD operations.
- **Mark as Complete:** Track progress by marking tasks as completed.
- **Persistent Storage:** All tasks are saved locally using Room database, so your data is safe even after closing the app.
- **Multiple Views:**  
  - **Task List View:** See all your tasks sorted by urgency.
  - **Calendar View:** Visualize tasks by due date, actively organize appointments.  
  - **Analytics View:** Review your productivity patterns and completion stats.
- **Search & Filter:** Quickly find tasks, even with 20+ items. Filter out tasks by user-defined categories.
- **Time Handling:** Set deadlines and estimated completion times for each task.

### c. Unique Features (What’s special about this app?) 

- **Quick Task Creating:** User can create 1-sec notes about to-do tasks or ideas and then review/clarify later.
- **Deadline Alert Mode:** UI highlights tasks as deadlines approach.
- **Productivity Analytics:** Visual feedback on your best work times and completion rates.

### d. Technology Stack and Implementation Methods

- **Language:** Kotlin
- **Framework:** Android (Jetpack Compose for UI)
- **Database:** Room (local persistent storage)
- **Architecture:** MVVM (Model-View-ViewModel)
- **Other:** LiveData, Coroutines for async operations

### e. Service Architecture & Database structure (when used)

- **Room Database:**  
  - `Task` entity: id, title, description, dueDate, estimatedTime, actualTime, isCompleted
  - DAO for CRUD operations
- **MVVM Architecture:**  
  - ViewModel manages UI state and business logic
  - Repository abstracts data access

## 🧠 Reflection

### a. If you had more time, what would you expand?

- Add cloud sync and user authentication for cross-device support.
- Implement notifications and reminders.
- Enhance AI features for smarter scheduling and suggestions.
- Polish UI/UX with more animations and customization.

### b. If you integrate AI APIs more for your app, what would you do?

- Integrate a natural language processing API to allow users to add tasks via voice or text commands.
- Use AI to auto-schedule tasks based on user habits and calendar availability.
- Provide personalized productivity tips and motivational messages.

## ✅ Checklist
- [x] Code runs without errors  
- [x] All required features implemented (add/edit/delete/complete tasks)  
- [x] All ✍️ sections are filled
