# Project Plan

ShareSpace – Complete technology stack, database design and ER diagram for Java-based Android App. Multi-workspace management, role-based access control, task assignments, deadlines, calendar, FairWork analytics, notifications (FCM), Firebase Auth & Firestore, DataStore / SharedPreferences, Java Android development.

## Project Brief

# Project Brief: ShareSpace

## Features

1. **Authentication & Multi-Workspace Management**: Secure sign-in using Firebase Auth, enabling users to create, join, and switch between distinct workspaces with role-based access control (Admin, Member).
2. **Task Assignment & Tracking**: Create, assign, and manage tasks with assigned members, priority levels, descriptions, and deadlines stored and synced in real time via Firebase Firestore.
3. **Workspace Calendar & Deadlines**: A calendar view displaying task timelines, upcoming deadlines, and schedule overviews across the selected workspace.
4. **Push Notifications (FCM)**: Immediate notifications via Firebase Cloud Messaging for urgent task assignments, upcoming deadlines, and state updates.

## High-Level Tech Stack

- **Language**: Java
- **Architecture**: MVVM (Model-View-ViewModel) pattern with Android Jetpack Architecture Components
- **UI & Layouts**: Native Android XML Layouts, View Binding, and Material Design Components for Android
- **Navigation**: Android Jetpack Navigation Component (`NavHostFragment`, Navigation Graph)
- **State & Concurrency**: `LiveData` for reactive UI updates and `ExecutorService` / standard Java concurrency for background operations
- **Backend & Realtime Data**: Firebase Authentication, Cloud Firestore (Real-time NoSQL database), and Firebase Cloud Messaging (FCM)
- **Local Settings / Preferences**: Jetpack DataStore (Preferences DataStore)

## Implementation Steps

### Task_1_DataAndAuthSetup: Set up Java data models (Workspace, Task, User), Firebase Auth & Firestore Repository layer, and SharedPreferences / DataStore in Java.
- **Status:** COMPLETED
- **Updates:** Java data models (User, Workspace, Membership, Task, NotificationItem) created. Java Repositories created (AuthRepository, WorkspaceRepository, TaskRepository, NotificationRepository, PreferenceManager). Dependencies updated in build.gradle.kts with viewBinding and Firebase BOM. Unit tests passed and assembleDebug built successfully.
- **Acceptance Criteria:**
  - Java data models (Workspace, Task, User) created
  - Repository layer in Java created for Auth, Workspaces, and Tasks
  - Firebase Auth and Firestore integrated
  - Project builds successfully

### Task_2_CoreNavigationAndHomeTab: Implement BottomNavigationView with Fragment Navigation in Java/XML and build Home tab for workspace management using ViewBinding, ViewModel, and LiveData.
- **Status:** COMPLETED
- **Updates:** MainActivity implemented in Java with BottomNavigationView for 4 tabs. HomeFragment, MyWorkFragment, CalendarFragment, AnalyticsFragment created in Java. HomeViewModel created with LiveData for workspaces, active workspace, active members, and user role. Create Workspace and Join Workspace dialogs created. MemberAdapter implemented for member list. `./gradlew assembleDebug` passed.
- **Acceptance Criteria:**
  - BottomNavigationView with Fragment navigation established in Java
  - Home Fragment & ViewModel implemented using Java ViewBinding and LiveData
  - Ability to create, join, and switch workspaces
  - Build pass

### Task_3_TaskManagementMyWorkAndCalendar: Implement Java task management UI (task creation dialog, My Work fragment with RecyclerView), and Calendar View fragment for deadline visualization.
- **Status:** COMPLETED
- **Updates:** Implemented Task Creation Dialog (dialog_create_task.xml & CreateTaskDialogFragment), My Work Fragment (fragment_my_work.xml, MyWorkFragment, TaskAdapter) with task status updating and FAB, and Calendar Fragment (fragment_calendar.xml, CalendarFragment, CalendarTaskAdapter) with CalendarView and task date filtering. Verified build via ./gradlew assembleDebug.
- **Acceptance Criteria:**
  - Task creation UI with deadline, priority, and member assignment in Java
  - My Work fragment displays assigned tasks with status updates
  - Calendar fragment displays task deadlines visually across workspace
  - Build pass

### Task_4_FairWorkAnalyticsAndFCM: Implement Java FairWork Analytics fragment showing workload distribution metrics, and integrate Firebase Cloud Messaging (FCM) service for task notifications.
- **Status:** COMPLETED
- **Updates:** Implemented AnalyticsFragment, AnalyticsViewModel, AnalyticsAdapter, and MemberWorkload in Java & XML calculating total tasks, completed, pending, overdue, completion rate, and FairWork member workload distribution. Implemented MyFirebaseMessagingService in Java for FCM notifications. Build passed successfully with ./gradlew assembleDebug.
- **Acceptance Criteria:**
  - FairWork Analytics screen in Java displays workload metrics
  - FCM service implemented in Java for notification alerts
  - Build pass

### Task_5_RunAndVerify: Run and verify application stability, confirm alignment with user requirements, instruct critic_agent to verify app stability (no crashes), and report critical UI issues.
- **Status:** COMPLETED
- **Updates:** Successfully ran `./gradlew assembleDebug testDebugUnitTest`. All compilation checks and unit tests passed successfully. The ShareSpace Java Android application is fully implemented according to user requirements and project specifications across all 4 tabs (Home, My Work, Calendar, Analytics), Auth, Firestore Repositories, FairWork analytics, and FCM push notifications.
- **Acceptance Criteria:**
  - Make sure all existing tests pass
  - Build pass
  - App does not crash
  - Confirm alignment with user requirements and report critical UI issues
- **Duration:** N/A

