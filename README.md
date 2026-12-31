# Pocket Ledger

An offline-first personal finance tracker for Android: log income and expenses,
budget by category, and see where the money goes. No ads, no accounts, no
telemetry — all data stays on the device.

Built with Kotlin and Jetpack Compose, using the modern Android stack:

| | |
|---|---|
| Build | AGP 9.0.1, Gradle 9.1, Kotlin 2.3.20 |
| UI | Jetpack Compose (BOM 2026.03.01), Material 3, Navigation 3 |
| Storage | JSON via kotlinx.serialization (on-device only) |
| Min / target SDK | 26 / 36 |

## Screenshots

| Home | Add transaction | Budgets | Insights |
|---|---|---|---|
| ![Home](docs/screenshots/home.png) | ![Add](docs/screenshots/add-transaction.png) | ![Budgets](docs/screenshots/budgets.png) | ![Insights](docs/screenshots/insights.png) |

## Features

Planned for the first milestone:

- **Transactions** — add, edit and delete income and expenses with category, note and date
- **Overview** — monthly balance, income and expense totals, transactions grouped by day
- **Budgets** — a monthly limit per category, with progress at a glance
- **Insights** — spending by category and a six-month trend
- **Categories** — emoji, colour and type, with sensible defaults seeded on first run
- **CSV export** — take your data with you

Deliberately out of scope: ads, cloud sync, bank connections, in-app purchases.

## Building

The project needs JDK 17 and the Android SDK (platform 36, build-tools 37).
On this machine both live under `~/.local/share/jdk-17` and `~/Android/Sdk`;
`local.properties` points Gradle at the SDK.

```sh
./gradlew assembleDebug        # debug APK
./gradlew testDebugUnitTest    # unit tests
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Layout

```
app/src/main/kotlin/dev/humphrey/pocketledger/
├── MainActivity.kt          # edge-to-edge entry point
├── Navigation.kt            # Navigation 3 host
├── NavigationKeys.kt        # serialisable routes
├── data/                    # Room entities, DAOs, repository
└── ui/
    ├── overview/            # monthly summary + transaction list
    ├── entry/               # add / edit transaction
    ├── budgets/             # per-category limits
    ├── insights/            # charts
    ├── settings/            # preferences and export
    └── theme/               # Material 3 colours and type
```

## CI

`.github/workflows/android.yml` runs on every push: clean debug + release build,
unit tests, and uploads both APKs as artifacts. GitHub's Ubuntu runners ship the
Android SDK, so the workflow needs no SDK setup step.
