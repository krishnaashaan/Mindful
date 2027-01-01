# Mindful


![Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Privacy First](https://img.shields.io/badge/Privacy-First-2E8B57)
![Offline](https://img.shields.io/badge/Works-Offline-orange)



![GitHub Stars](https://img.shields.io/github/stars/krishnaashaan/Mindful?style=flat)
![GitHub Issues](https://img.shields.io/github/issues/krishnaashaan/Mindful)
![Latest Release](https://img.shields.io/github/v/release/krishnaashaan/Mindful)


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
- **14-Day Consistency:** The Goals screen compares completed and missed tracked-day commitments, shows the recent trend, and offers a practical next step. Days without recorded use aren't treated as failures; planned breaks can preserve a streak and are excluded from the score.
- **Fair, Persistent Progress:** Daily screen-time and distracting-app limits are snapshotted per day going forward, so later edits won't rewrite new history. XP remains lifetime-earned, and focus, quest, daily-settlement, custom-goal, and achievement awards are idempotent.
- **Planned Breaks:** Schedule a break for tomorrow (up to two in a rolling 14-day window); planned dates are stored locally and can be canceled before they begin.
- **Motion, Sound & Haptics:** Settings provide Minimal, Expressive, and Full motion, independent sound and haptic switches, and a celebration-frequency selector. Core motion honors Android's disabled-animator setting. Short synthesized tones and native system haptics respond to meaningful interactions without sound on scroll or background sync.

### 5. Material 3 Expressive Design System
- Custom **Twilight Lavender** and **Nordic Sage** themes with Dark, Light, and System modes.
- Layered glassmorphic surfaces with top-lit specular rims, subtle elevation shadows, adaptive twilight horizon illustrations (`ScandinavianForestLandscape`), scalloped level emblems (`ScallopedCookieShape`), clover stat medallions (`SoftCloverShape`), spring physics (`MindfulMotion`), and adaptive `NavigationRail` layouts on tablets/foldables.
- Time-aware dynamic greeting (`Good Morning`, `Good Afternoon`, `Good Evening`, `Good Night`).

---
### 6. Screenshots 
![Dashboard screenshot](./images/home.png)
![Statistics screenshot](./images/stats.png)
![Statistics screenshot](./images/stats2.png)
![Statistics screenshot](./images/stats3.png)
![Achievements screenshot](./images/achievements.png)
![Profile screenshot](./images/profile.png)



## Permissions & User Control

| Permission / Capability | Purpose | Required? |
| :--- | :--- | :--- |
| `PACKAGE_USAGE_STATS` | Reads local foreground app sessions via Android Usage Access settings. | Optional (graceful fallback UI if declined) |
| `BIND_ACCESSIBILITY_SERVICE` | Enforces user-configured daily app limits & Focus Shield overlays on-device. | Optional (opt-in via explicit disclosure) |
| `POST_NOTIFICATIONS` | Delivers optional check-in and focus completion alerts on Android 13+. | Optional (configurable in Settings) |

All local usage history, app limits, focus logs, and gamification progress can be wiped at any time from **Settings → Data & Privacy**.

---
