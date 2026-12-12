# ShareSpace

Android app for managing shared tasks, deadlines and workload in families,
shared apartments, student groups and small teams.

## Features
- Register, login, logout (Firebase Authentication)
- Workspaces with workspace-specific roles (Admin / Member)
- Add and remove members by email
- Create, assign, update and delete tasks, with priorities and deadlines
- My Work (grouped by status) and a deadline Calendar
- Analytics: completion progress, member workload, FairWork indicator
- In-app notifications and deadline reminders
- Firestore security rules (Admin and Member permissions)

## Tech stack
Java, XML, Material Components, Firebase Authentication, Cloud Firestore,
MVVM (Activity/Fragment -> ViewModel -> Repository -> Firebase)

## Project structure
- `*Activity`, `*Fragment` - screens (View)
- `*ViewModel` - screen state and logic
- `*Repository` - all Firebase access
- `Task`, `Workspace`, `Member`, `AppNotification` - data models
- `res/layout` - screen and list-item layouts

## Run it
1. Open the project in Android Studio.
2. Make sure `app/google-services.json` is present (it is committed in this repo).
3. Run on a device or emulator with internet access.
