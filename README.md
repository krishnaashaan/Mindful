# Mindful

**Offline-first Android Digital Wellbeing, App Blocking & Habit Companion**

Mindful helps users understand, pace, and reclaim their screen time without accounts, ads, or cloud tracking. Built natively in **Kotlin** and **Jetpack Compose**, it pairs event-accurate Android usage telemetry and Accessibility-backed hard app blocking with calm Material 3 Expressive design, Duolingo-inspired streaks, and focus tools.

> **100% On-Device Privacy:** Mindful requests zero network permissions (`INTERNET` is omitted from the manifest). All screen-time records, limits, streaks, and focus logs stay strictly on your device.

---

## Core Capabilities

### 1. Event-Accurate Usage Analytics (`UsageStatsManager`)
- Reconstructs foreground sessions from Android `UsageEvents` (`UsageSessionReconstructor`) rather than relying on coarse aggregated buckets, splitting sessions cleanly across hour boundaries and midnight rollovers with DST safety.
- Tracks per-app screen time, app launch counts, screen pickups, first/last device activity, and hourly usage distribution across **Day**, **Week**, **Month**, and **Year** views.
- Includes interactive **Detailed Statistics** (`Overview`, `Apps`, `Categories`, `Trends`) with animated cubic Bézier spline charts, category donut breakdowns, wavy progress bars, and a 7×9 daily activity heatmap.

### 2. Hard App Blocking & Focus Shield (`AccessibilityService`)
- **Daily App Limits:** Set per-app timers with a drum-style duration picker (`SetAppLimitSheet`). Once a daily limit is reached, a date-keyed hard lock (`AccessibilityBlockerHelper`) prevents reopening that app until midnight or until the limit is explicitly raised.
- **Focus Shield:** Automatically blocks distracting apps while an active Focus Timer session is running (bypassable only via configurable snooze unless **Strict Mode** is enabled).
- **Play-Compliant In-App Disclosure:** Presents a clear foreground disclosure dialog before directing the user to Android Accessibility Settings (`MindfulAccessibilityService`).

### 3. Focus Chronograph & Ambient Mode
- Precision chronograph dial with **Pomodoro (25/5)**, **Deep Work (50/10)**, and **Custom (5–120 min)** presets, session types (`Focus`, `Study`, `Reading`, `Creative`, `Meditation`), optional **Session Intention**, and optional break prompts.
- Drift-free end-timestamp countdown (`endsAtMillis`), keep-screen-awake toggle, `+5m` quick extension, and calm Scandinavian mountain backdrop.

### 4. Streaks, Streak Freezes & 10:00 PM Automatic Goal Settlement
- **Automatic Daily Settlement:** Daily quests and screen-time goals settle automatically during the **10:00 PM – 11:59 PM** evening window (`WorkManager` + sync hooks), preventing premature mid-day XP claims when usage could still exceed daily budgets.
- **Streak Freeze Protection:** Earn Streak Freezes every **7-day streak milestone** (up to 3 stored) or redeem XP from the **Streak Protection** sheet so one busy day doesn't erase long-term momentum.
- **Weekly Wellbeing Recap:** Highlights weekly time saved vs. the prior week, calmest day, peak distraction window, and daily goals met.

### 5. Material 3 Expressive Design System
- Custom **Twilight Lavender** and **Nordic Sage** themes with Dark, Light, and System modes.
- Layered glassmorphic surfaces with top-lit specular rims, subtle elevation shadows, adaptive twilight horizon illustrations (`ScandinavianForestLandscape`), scalloped level emblems (`ScallopedCookieShape`), clover stat medallions (`SoftCloverShape`), spring physics (`MindfulMotion`), and adaptive `NavigationRail` layouts on tablets/foldables.
- Time-aware dynamic greeting (`Good Morning`, `Good Afternoon`, `Good Evening`, `Good Night`).

---

## Architecture & Tech Stack

Mindful follows unidirectional MVVM + Clean Architecture principles:

```text
app/src/main/java/com/example/
├── data/
│   ├── blocker/        # Accessibility service, policy engine & daily hard-lock store
│   ├── local/          # Room database, DAOs, entities & DataStore settings repository
│   ├── repository/     # MindfulRepository coordinating telemetry, quests, streaks & XP
│   └── usage/          # UsageStatsDataSource & UsageSessionReconstructor
├── di/                 # Hilt dependency injection modules
├── domain/model/       # AnalyticsCalculator, LevelCalculator, MindfulScoreCalculator & domain models
├── ui/
│   ├── components/     # MindfulCard, ExpressiveCharts, MindfulArtwork, SetAppLimitSheet, WeeklyRecap
│   ├── navigation/     # Type-safe @Serializable Navigation Compose routes
│   ├── screens/        # Home, Statistics, DetailedStatistics, Focus, Challenges, Profile, Settings, AppLimits
│   ├── theme/          # Color palettes, MindfulTheme, ExpressiveShapes, MindfulMotion
│   └── viewmodel/      # StateFlow ViewModels (Home, Statistics, Challenges/Focus, Profile, Achievements, Main)
└── worker/             # UsageSyncWorker (periodic WorkManager telemetry sync & reminders)
```

| Layer / Tool | Choice |
| :--- | :--- |
| **Language** | Kotlin |
| **UI Framework** | Jetpack Compose + Material 3 |
| **DI** | Dagger Hilt + `hilt-navigation-compose` |
| **Persistence** | Room (SQLite + KSP) & Jetpack DataStore Preferences |
| **Concurrency & Scheduling** | Kotlin Coroutines, `StateFlow`, WorkManager |
| **Navigation** | Navigation Compose (`@Serializable` type-safe routes) |
| **Testing** | JUnit 4, Kotlin Coroutines Test, Robolectric (SDK 36) |
| **SDK Compatibility** | `minSdk = 26` (Android 8.0) • `targetSdk = 36` • `compileSdk = 36` |

---

## Getting Started

### Prerequisites
- **Android Studio** (Ladybug or newer) or **JDK 17+**
- **Android SDK 36**

### Build & Verify Locally

```bash
# Run JVM unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Run Android Lint checks
./gradlew :app:lintDebug

# Build the Debug APK
./gradlew :app:assembleDebug
```

> **Debug Signing:** Debug builds use `debug.keystore`. If missing locally, restore it from the tracked base64 artifact:
> ```bash
> base64 -d debug.keystore.base64 > debug.keystore
> ```

### Release Signing

Release signing credentials are injected strictly via environment variables:

```bash
export KEYSTORE_PATH="/path/to/upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"

./gradlew :app:bundleRelease
```

---

## Permissions & User Control

| Permission / Capability | Purpose | Required? |
| :--- | :--- | :--- |
| `PACKAGE_USAGE_STATS` | Reads local foreground app sessions via Android Usage Access settings. | Optional (graceful fallback UI if declined) |
| `BIND_ACCESSIBILITY_SERVICE` | Enforces user-configured daily app limits & Focus Shield overlays on-device. | Optional (opt-in via explicit disclosure) |
| `POST_NOTIFICATIONS` | Delivers optional check-in and focus completion alerts on Android 13+. | Optional (configurable in Settings) |

All local usage history, app limits, focus logs, and gamification progress can be wiped at any time from **Settings → Data & Privacy**.

---

## Continuous Integration

GitHub Actions (`.github/workflows/android-ci.yml`) runs automatically on pushes and pull requests to `main` and `develop`:
1. `:app:testDebugUnitTest` (unit & Robolectric suite)
2. `:app:lintDebug` (static analysis & Android Lint)
3. `:app:assembleDebug` (APK build & artifact upload)
