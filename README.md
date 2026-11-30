# DayBook

DayBook is a modern personal accounting, task management, and financial projection Android app built with Jetpack Compose, Material 3, and Firebase.

---

## Key Features

### 1. Task & Schedule Management
- **Priority Sorting**: Automatically groups and sorts tasks by priority (High, Medium, Low) and scheduled times.
- **Due Date Reminders**: Integrated system alarms via Android `AlarmManager` with notifications for due tasks.
- **Audio Feedback**: Plays an audio chime upon task completion.
- **Section Organization**: Distinct views for pending and completed tasks.

### 2. Multi-Account Bookkeeping
- **Account Types**: Manage Cash in Hand, Bank Accounts, and Credit Cards.
- **Transaction Tracking**: Log Income and Expense transactions with date/time pickers and category tags.
- **Inter-Account Transfers**: Linked transactions that update multiple balances atomically.

### 3. Balance Sheet & Asset/Liability Tracking
- **Assets & Liabilities**: Real-time net worth calculation based on active assets and liabilities.
- **Rate of Return / Interest**: Configurable annual ROI for investments and interest rates for debts.
- **Asset Redemption**: Direct redemption flow that credits an account and adjusts balance sheet items.

### 4. Projections & Financial Analytics
- **10-Year Projections**: Compounding asset, liability, and net worth forecasts for the next decade.
- **Monthly Snapshots**: Historical records tracking monthly financial progression.

### 5. Administrator Portal
- **Admin Authentication**: Dedicated administrator login portal.
- **User Directory**: View registered accounts with serial numbers, usernames, emails, and creation dates.
- **User Inspection Mode**: Inspect any user's tasks, transactions, and balance sheets in real time.
- **User Management**: Edit account details or remove accounts and associated data.

### 6. App Security & Widgets
- **Biometric Lock**: Optional biometric authentication support.
- **Home Screen Widgets**: Quick-access widgets for daily tasks and cash tracking.

---

## Tech Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose with Material 3
- **Architecture**: MVVM with Android ViewModel and Kotlin Coroutines/Flow
- **Backend**: Firebase Authentication & Cloud Firestore
- **Networking**: OkHttp & Gson for Firestore REST commits
- **Minimum SDK**: Android 7.0 (API Level 24)
- **Target SDK**: Android 15 (API Level 35+)

---

## Getting Started

### Prerequisites
- Android Studio Ladybug (2024.2.1) or newer
- JDK 17 or higher
- An active Firebase Project

### Setup Instructions

1. **Clone the repository:**
   ```bash
   git clone https://github.com/lila-ai-stack/DayBook.git
   cd DayBook
   ```

2. **Configure Firebase:**
   - In the [Firebase Console](https://console.firebase.google.com/), create a new project.
   - Register an Android app with the package name: `com.lilarai.daybook`.
   - Enable **Email/Password** authentication under Authentication.
   - Enable **Cloud Firestore** in test or production mode.
   - Download the generated `google-services.json` file and place it in the `app/` directory (see `app/google-services.json.example` for reference).

3. **Build and Run:**
   - Build the debug APK via Gradle:
     ```bash
     ./gradlew assembleDebug
     ```
   - Install on a connected Android device or emulator:
     ```bash
     adb install -r app/build/outputs/apk/debug/app-debug.apk
     ```

---

## Project Structure

```
app/src/main/java/com/lilarai/daybook/
├── data/
│   ├── model/         # Data classes (TaskItem, TransactionItem, UserProfile, etc.)
│   ├── remote/        # Firestore REST service and payload definitions
│   └── repository/    # Repository managing Firestore sync and live listeners
├── ui/
│   ├── components/    # Reusable Compose dialogs, overlays, and selectors
│   ├── screens/       # Main, Account, Todo, Balance Sheet, Charts, and Admin screens
│   ├── theme/         # Material 3 Color, Type, and Theme definitions
│   └── *ViewModel.kt  # ViewModels for Auth, Main application, and Admin features
└── util/              # Schedulers, receivers, audio helpers, and formatters
```

---

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
