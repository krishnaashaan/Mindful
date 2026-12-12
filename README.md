# Mindful — Digital Wellbeing & Gamification for Android

**Mindful** is an offline-first native Android application that combines automatic screen-time analytics, calm digital wellness tools, and engaging Duolingo-inspired progression in a Material 3 Expressive, Scandinavian-inspired interface.

All usage data stays 100% on-device with no account required and zero cloud telemetry.

---

## Features

- **Automatic Screen-Time Tracking**: Uses Android's `UsageStatsManager` (`PACKAGE_USAGE_STATS`) to track per-app foreground time, launch counts, session durations, device pickups, and first/last activity timestamps, splitting multi-hour sessions cleanly across hour boundaries.
- **Home Dashboard**: Immediate overview of daily screen time vs. goal, weekly comparison delta, XP level & progress bar, daily streak counter, claimable daily quests, and top-used apps.
- **Rich Analytics & Detailed Statistics**:
  - `Day | Week | Month | Year` switcher with interactive period stepping.
  - 4-tab **Detailed Statistics** suite (`Overview`, `Apps`, `Categories`, `Trends`) featuring animated smooth Bézier spline charts, interactive multi-app donut breakdown, wavy category progress bars, weekly comparison pills, and a 7×9 daily activity pattern heatmap.
  - **Mindful Balance Score** and contextual wellbeing insights.
- **Challenges & Focus Timer**:
  - Daily and weekly quests that automatically update from real usage and focus sessions, awarding XP upon claim.
  - Dedicated **Focus Timer** (`25/5 Focus`, `50/10 Deep Work`, or `Custom` 5–120 min) with calm ambient mode, drift-free countdown tracking, and automatic session logging.
- **Gamification & Achievements**:
  - XP progression across 12+ ranks, daily mindful streaks, and 16 filterable achievement badges (`Usage`, `Focus`, `Streaks`, `Special`).
- **App Limits & Personalization**:
  - Custom app categorization (`Productive`, `Neutral`, `Distracting`) and soft daily time limits per installed app.
  - Dual color palettes (**Twilight Lavender** and **Nordic Sage**) with Dark, Light, and System theme modes.
  - Periodic background sync & gentle optional check-in reminders powered by `WorkManager`.

---

## Tech Stack & Architecture

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3 Expressive custom theme & motion tokens
- **Architecture**: MVVM + Clean Architecture layering (`data` / `domain` / `ui` / `worker` / `di`)
- **Dependency Injection**: Dagger Hilt (+ Hilt `@EntryPoint` for `WorkManager`)
- **Local Storage**: Room (daily history, app overrides, focus sessions, challenges, achievements, XP ledger) + Jetpack DataStore (preferences & settings)
- **Navigation**: Navigation Compose with type-safe `@Serializable` routes + responsive `NavigationRail` on expanded screens
- **Background Work**: WorkManager (`UsageSyncWorker`)
- **Testing**: JUnit 4 + Robolectric (JVM unit tests)
- **Min SDK**: Android 8.0 (API 26) | **Target / Compile SDK**: API 36

---

## Getting Started

### Prerequisites

- Android Studio (Ladybug or newer) or JDK 17+
- Android SDK Platform 36

### Build & Run Locally

```bash
# Clone the repository
git clone <your-repo-url>
cd mindful

# Run unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Run Android Lint
./gradlew :app:lintDebug

# Build the debug APK
./gradlew :app:assembleDebug
```

> **Debug Keystore**: The repository uses `debug.keystore` for debug signing. If `debug.keystore` is not present locally, decode `debug.keystore.base64` (`base64 -d debug.keystore.base64 > debug.keystore`) or generate a local debug keystore via `keytool`.

### Release Build & Signing

Release signing credentials are read from environment variables (never hardcoded in source control):

```bash
export KEYSTORE_PATH="/path/to/my-upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"

./gradlew :app:bundleRelease
```

---

## Permissions & Privacy

| Permission | Purpose | Optional? |
| :--- | :--- | :--- |
| `PACKAGE_USAGE_STATS` | Reads local app usage history via Android's Usage Access settings screen. | Yes (graceful fallback UI when not granted) |
| `POST_NOTIFICATIONS` | Sends gentle optional daily check-in reminders on Android 13+. | Yes (opt-in in Settings) |

- **No network permissions** (`INTERNET` is not requested).
- **100% local storage**: Users can reset all local progress and usage history anytime from **Settings → Data & Privacy**.

---

## Continuous Integration

This repository includes a GitHub Actions workflow (`.github/workflows/android-ci.yml`) that runs on pushes and pull requests to `main` and `develop`:

1. Executes JVM & Robolectric unit tests (`:app:testDebugUnitTest`)
2. Runs Android Lint (`:app:lintDebug`)
3. Compiles and packages the Debug APK (`:app:assembleDebug`) and uploads build artifacts.
