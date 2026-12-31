# Pocket Ledger

An offline-first personal finance tracker for Android: log income and expenses,
budget by category, and see where the money goes. No ads, no accounts, no
telemetry — all data stays on the device.

The layout follows the familiar "monthly budget planner" pattern — orange
chrome, two gauges, a summary grid, and a centred add button — rebuilt from
scratch in Compose with original code and assets.

| | |
|---|---|
| Build | AGP 9.0.1, Gradle 9.1, Kotlin 2.3.20 |
| UI | Jetpack Compose (BOM 2026.03.01), Material 3, Navigation 3 |
| Storage | JSON via kotlinx.serialization (on-device only) |
| Min / target SDK | 26 / 36 |

## Screenshots

| Home | Budget blocks | Insight |
|---|---|---|
| ![Home](docs/screenshots/home.png) | ![Blocks](docs/screenshots/home-budgets.png) | ![Insight](docs/screenshots/insights.png) |

| Add expense | New budget | Menu |
|---|---|---|
| ![Add](docs/screenshots/add-transaction.png) | ![New budget](docs/screenshots/new-budget.png) | ![Menu](docs/screenshots/drawer.png) |

| Budgets | More |
|---|---|
| ![Budgets](docs/screenshots/budgets.png) | ![More](docs/screenshots/more.png) |

## How the numbers relate

The summary cards mirror a monthly-planner model, so they always reconcile:

| Figure | Formula |
|---|---|
| Net Disposable Income | initial balance + income |
| Saving | net disposable − expenses |
| Remaining to spend | total budgeted − expenses |
| Provisional balance | saving − remaining to spend |
| Income spent | expenses ÷ net disposable |
| Budget spent | expenses ÷ total budgeted |

## Features

- **Transactions** — income and expenses with category, description and date
- **Overview** — initial balance, saving and budget gauges, six summary cards,
  income by category, and a per-category budget block with Spent / Planned /
  Remaining and a colour-coded percentage bar (green, yellow at 100%, red over)
- **Budgets** — a monthly limit per category with progress and overspend warnings
- **Insight** — donut breakdown by category and a six-month income/expense trend
- **Categories** — emoji, colour and direction, with guards against deleting
  categories that still have transactions
- **Transactions** — a searchable list of every entry, grouped by day
- **Search** — filter the month by category, note or amount
- **Text size** — 80%–140% from More, applied to text only (not spacing)
- **CSV export** and a confirmed delete-all
- **Period drawer** — jump to any of the last six months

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
├── PocketLedgerApp.kt       # owns the repository
├── data/                    # models, JSON repository
└── ui/
    ├── main/                # chrome: top bar, drawer, bottom bar, add sheet
    ├── overview/            # gauges, summary grid, transaction list
    ├── entry/               # add / edit transaction
    ├── budgets/             # per-category limits
    ├── insights/            # donut and trend charts
    ├── categories/          # category management
    ├── more/                # initial balance, export, delete-all
    ├── components/          # shared orange top bar
    └── theme/               # palette sampled from the reference design
```

## CI

`.github/workflows/android.yml` runs on every push: clean debug + release build,
unit tests, and uploads both APKs as artifacts. GitHub's Ubuntu runners ship the
Android SDK, so the workflow needs no SDK setup step.
