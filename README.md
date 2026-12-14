# ShareSpace

**Share responsibilities. Simplify life.**

ShareSpace is an Android app that helps groups (college project teams, families, clubs, flatmates) organise work together. A group creates a **workspace**, the Admin adds members and assigns tasks with deadlines and priorities, and everyone tracks progress, gets notifications and sees how fairly the work is shared.

Built with **Java + XML**, **Firebase (Authentication + Cloud Firestore)** and the **MVVM** architecture.

---

## Features

- **Accounts:** register, log in, reset password by email, log out.
- **Workspaces:** create a workspace and become its Admin. One person can be Admin in one workspace and Member in another.
- **Members:** the Admin adds members by email and can remove them.
- **Tasks:** title, description, assignee, start date, deadline, priority (High / Medium / Low) and status (To Do / In Progress / Completed).
- **My Work:** all tasks assigned to me, grouped by status.
- **Calendar:** see deadlines by day or all upcoming deadlines.
- **Analytics:** total, completed, pending and overdue tasks, a completion progress bar and per-member workload.
- **FairWork:** a hint that appears when one member has much more open work than another.
- **Notifications:** task assigned, task completed, and reminders (overdue, due today, due tomorrow).
- **Role-based security:** Admin and Member permissions are enforced by Firestore Security Rules on the server, not only in the UI.

## Tech stack

| Area | Technology |
|------|------------|
| Language | Java, XML layouts |
| UI | Material Components, RecyclerView, Fragments, BottomNavigationView |
| Architecture | MVVM (Activity/Fragment, ViewModel with LiveData, Repository) |
| Backend | Firebase Authentication, Cloud Firestore |
| Build | Gradle (Kotlin DSL) with a version catalog |
| Min SDK | 24 (Android 7.0) |

## Architecture

```
View (Activity / Fragment)  ->  ViewModel (LiveData)  ->  Repository  ->  Firebase
```

- **View:** shows the screen, handles taps and observes LiveData.
- **ViewModel:** holds the screen's data, loading state and error messages.
- **Repository:** the only layer that talks to Firebase. It returns results through a `RepoCallback<T>`.

## Project structure

```
app/src/main/java/com/example/sharespace/
  Activities    Splash, Login, Register, Main, WorkspaceDetails,
                CreateWorkspace, CreateTask, Notifications, Profile
  Fragments     Home, MyWork, Calendar, Analytics
  ViewModels    Auth, Main, Home, MyWork, Calendar, WorkspaceDetails,
                CreateWorkspace, CreateTask, Analytics, Notifications, Profile
  Repositories  Auth, Workspace, Member, Task, Notification
  Models        Task, Workspace, Member, AppNotification
  Adapters      Task, Workspace, Member, Notification
  Helpers       TaskUtils, ErrorUtils, UiUtils, RepoCallback, UserMessageException
app/src/main/res/
  layout/       screens and list rows
  drawable/     icons and shapes
  menu/         bottom navigation and toolbar menus
  values/       colors, styles, strings, themes
```

## Database design (Cloud Firestore)

| Collection | Purpose |
|------------|---------|
| `users` | Profile for each account (document id = user id) |
| `workspaces` | One document per group |
| `memberships` | Links users to workspaces with a role (`ADMIN` / `MEMBER`); document id is `workspaceId_userId` |
| `tasks` | Tasks with assignee, dates, priority and status |
| `notifications` | In-app notifications for each user |

## Security

Access is controlled by Firestore Security Rules. In short: only members can read a workspace and its tasks, only an Admin can create or delete tasks and manage members, and an assignee can change only the status of their own task. Notifications can be read only by their owner.

## How to run

1. Install [Android Studio](https://developer.android.com/studio).
2. Clone the repository:
   ```
   git clone https://github.com/sanikatg/ShareSpace.git
   ```
3. Open the folder in Android Studio and wait for the Gradle sync to finish.
4. Check that `app/google-services.json` exists. It connects the app to the Firebase project.
5. Connect an Android phone with USB debugging on (or start an emulator) and press **Run**.
6. Register an account and create your first workspace.

**Using your own Firebase project (optional):**

1. Create a Firebase project and add an Android app with package name `com.example.sharespace`.
2. Replace `app/google-services.json` with the file you download.
3. Enable **Authentication > Email/Password** and create a **Cloud Firestore** database.
4. Publish Firestore Security Rules that match the ones described above.

## Limitations and future work

- Push notifications (needs Firebase Cloud Messaging and Cloud Functions on a paid plan). Reminders currently run when the app opens.
- FairWork counts tasks only; it could also weigh priority and effort.
- Roles are fixed to Admin and Member; promote and demote is not supported.
- Dark theme, profile editing and a help page.
- Tablet and landscape layouts, and better offline handling.

## Author

**Sanika** - B.Tech Computer Science and Engineering, Dayananda Sagar College of Engineering.
GitHub: [@sanikatg](https://github.com/sanikatg)
