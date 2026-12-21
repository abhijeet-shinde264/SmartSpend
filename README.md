<p align="center">
  <img src="smartspend-banner.png" alt="SmartSpend — Track spending. Plan ahead." width="100%">
</p>

# SmartSpend

SmartSpend is an Android personal finance app for recording income and expenses, reviewing spending, and planning budgets, savings goals, and monthly installments.

Built with Kotlin and Jetpack Compose. Financial records are stored locally with Room, and preferences are saved with DataStore.

## Features

- **Home** — Monthly balance, income and expenses, budget progress, and recent transactions.
- **Activity** — Browse, search, filter, edit, and delete transactions.
- **Insights** — Explore weekly and monthly spending trends and category breakdowns.
- **Plan** — Set a monthly budget, manage a savings goal and salary, and track EMI installments.
- **Reminders** — Receive optional notifications for upcoming EMI payments.
- **Personalization** — Choose system, light, or dark theme and customize the dashboard name.
- **CSV export** — Save transaction history using Android’s document picker.
- **Onboarding** — Get a short introduction on first launch or skip to the app.

Fresh installs start with default categories and no sample transactions.

## Sample images

These illustrated previews use fictional amounts. Device screenshots can replace them when available.

### Home

Monthly balance, income, expenses and budget progress.

<img src="HomePage_1.png" alt="SmartSpend Home sample image" width="340"> <img src="HomePage_2.png" alt="SmartSpend Home sample image" width="340">

### Activity

Transaction history, search and filters.

<img src="Activity.png" alt="SmartSpend Activity sample image" width="340">

### Insights

Spending trends and category breakdowns.

<img src="Insights_1.png" alt="SmartSpend Insights sample image" width="340">  <img src="Insights_2.png" alt="SmartSpend Insights sample image" width="340">

### Plan

Budgets, savings goals, installments and preferences.

<img src="Plan_1.png" alt="SmartSpend Plan sample image" width="340"> <img src="Plan_2.png" alt="SmartSpend Plan sample image" width="340"> <img src="Plan_3.png" alt="SmartSpend Plan sample image" width="340"> <img src="Plan_4.png" alt="SmartSpend Plan sample image" width="340">

## Tech stack

| Technology | Purpose |
| --- | --- |
| Kotlin | Application logic |
| Jetpack Compose + Material 3 | Declarative UI |
| ViewModel + StateFlow | UI state and observable data |
| Room + KSP | Local database and generated data access code |
| DataStore | App preferences |
| WorkManager | Periodic reminder checks |
| Gradle | Build and dependency management |

## Getting started

### Requirements

- Android Studio with support for the project’s Android Gradle plugin.
- Android SDK Platform 37 and the build tools requested by Gradle.
- A compatible JDK for Gradle, such as JDK 17.
- An Android device or emulator running Android 11 (API 30) or newer.
- Internet access for the initial Gradle dependency download.

### Run locally

1. Clone this repository or download its ZIP.
2. Open the project root in Android Studio, where `settings.gradle.kts` is located.
3. Install the requested SDK components and allow Gradle sync to finish.
4. Select a device and press **Run**.
5. Complete or skip onboarding, then add a transaction to explore the app.

### Build from the command line

On Windows PowerShell, from the project root

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

On macOS or Linux

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The debug APK is generated under `app/build/outputs/apk/debug/` after a successful build.

## Project structure

```text
app/src/main/java/com/abhi/smartspend/
├── MainActivity.kt       # Compose entry point and theme selection
├── SmartSpendApp.kt      # Application initialization
├── data/                 # Room, settings, calculations and export
├── reminders/            # WorkManager scheduling and notifications
└── ui/
    ├── home/             # Monthly overview
    ├── activity/         # Transaction history and filters
    ├── insights/         # Charts and summaries
    ├── plan/             # Budgets, goals and settings
    ├── emi/              # Installment tracking
    ├── onboarding/       # First-launch introduction
    └── theme/            # Material theme
```

## How data flows

```text
Compose UI → ViewModel → Repository → Room / DataStore
     ↑          ↑                         |
     └──────── StateFlow / Flow ───────────┘
```

WorkManager performs periodic EMI reminder checks. Android controls the exact execution time. Notification permission is required on Android 13 and newer.
