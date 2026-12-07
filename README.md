# Smart Expense Tracker (Android - Java)

An intermediate-level Android mobile application built with **Java**, **XML**, **SQLite (`SQLiteOpenHelper`)**, and **MPAndroidChart** for managing daily expenses, tracking monthly budgets, and visualizing spending habits.

## Features

- **Dynamic Dashboard (`MainActivity`)**:
  - Real-time Total Expenses, Current Month Spending, and Remaining Monthly Budget.
  - Budget utilization progress bar with color-coded status indicators.
  - 5 most recent transactions and category-wise spending summary.
- **Expense Management (`AddExpenseActivity`, `EditExpenseActivity`)**:
  - Add, edit, and delete expenses with input validation (`amount > 0`, upper-bound guard, `DatePickerDialog`).
  - 8 built-in categories: `Food`, `Travel`, `Shopping`, `Education`, `Entertainment`, `Healthcare`, `Bills`, `Others`.
- **Expense History (`ExpenseHistoryActivity`)**:
  - Live search by description or category.
  - Filter by category and date, plus sorting (Newest, Oldest, Highest Amount, Lowest Amount).
  - Confirmation `AlertDialog` before deletion and empty-state handling.
- **Analytics & Charts (`AnalyticsActivity`)**:
  - Current vs. previous month comparison and highest spending month.
  - **Pie Chart** (category-wise distribution), **Bar Chart** (monthly comparison), and **Line Chart** (monthly spending trends) powered by `MPAndroidChart v3.1.0`.
- **Budget Management & Alerts (`BudgetActivity`, `BudgetNotificationHelper`)**:
  - Set or update monthly budgets by month and year (enforcing `UNIQUE(month, year)`).
  - Status tiers (`<50%`, `50–79%`, `80–99%`, `>=100%`) with in-app banners and local notifications at `80%` and `100%` thresholds.

## Tech Stack

- **Language**: Java (Java 17 source/target compatibility)
- **UI**: Android XML, Material Components (`1.12.0`), `RecyclerView`, `CardView`, `ConstraintLayout`
- **Charts**: `MPAndroidChart v3.1.0`
- **Database**: SQLite via `SQLiteOpenHelper` (`ExpenseTracker.db`, version `1`)
- **Build System**: Gradle `9.4.1` / Android Gradle Plugin `9.2.1`
- **Minimum SDK**: Android 7.0 (API 24) | **Target SDK**: API 36 | **Compile SDK**: API 37

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/example/expensetracker/
│   ├── activities/
│   │   ├── SplashActivity.java
│   │   ├── MainActivity.java
│   │   ├── AddExpenseActivity.java
│   │   ├── EditExpenseActivity.java
│   │   ├── ExpenseHistoryActivity.java
│   │   ├── AnalyticsActivity.java
│   │   └── BudgetActivity.java
│   ├── adapters/
│   │   └── ExpenseAdapter.java
│   ├── database/
│   │   └── DatabaseHelper.java
│   ├── models/
│   │   ├── Expense.java
│   │   └── Budget.java
│   └── utils/
│       ├── AppExecutors.java
│       ├── BudgetNotificationHelper.java
│       ├── Constants.java
│       └── ExpenseCalculator.java
└── res/
    ├── drawable/
    ├── layout/
    ├── menu/
    └── values/
```

## SQLite Database Schema

1. **`expenses`**: `expense_id` (PK, AUTOINCREMENT), `amount` (REAL NOT NULL), `category` (TEXT NOT NULL), `description` (TEXT), `expense_date` (TEXT NOT NULL, `yyyy-MM-dd`).
2. **`budgets`**: `budget_id` (PK, AUTOINCREMENT), `monthly_limit` (REAL NOT NULL), `month` (INTEGER NOT NULL), `year` (INTEGER NOT NULL), `UNIQUE(month, year)`.

## Build, Test, and Run (Windows PowerShell)

```powershell
# 1. Run unit tests
.\gradlew.bat :app:testDebugUnitTest

# 2. Build Debug & Release APKs
.\gradlew.bat :app:assembleDebug :app:assembleRelease

# 3. Install and launch on a connected Android emulator or device
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r "app\build\outputs\apk\debug\app-debug.apk"
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell am start -n com.example.expensetracker/.activities.SplashActivity
```

## APK Output Paths

- **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk`
- **Release APK**: `app/build/outputs/apk/release/app-release.apk`
