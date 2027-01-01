package com.example.data.usage

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.data.local.AppCategoryOverrideEntity
import com.example.domain.model.AppCategory
import com.example.domain.model.AppUsageItem
import com.example.domain.model.DetailedAppCategory
import com.example.domain.model.UsagePeriodSnapshot
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class UsageStatsDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val usageStatsManager: UsageStatsManager?
        get() = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    private val packageManager: PackageManager
        get() = context.packageManager

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        @Suppress("DEPRECATION")
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }

    fun createUsageAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Queries usage for an arbitrary [startMillis, endMillis] window.
     *
     * @param allowAggregatedFallback If true, falls back to UsageStatsManager.queryUsageStats
     * only when the OS UsageEvents buffer has no events (e.g., periods older than ~7 days).
     * Never enable fallback for "today" because 0 events today legitimately means 0 usage,
     * whereas INTERVAL_DAILY buckets can bleed over from yesterday's UTC bucket.
     */
    fun queryUsageSnapshot(
        startMillis: Long,
        endMillis: Long,
        overrides: Map<String, AppCategoryOverrideEntity>,
        allowAggregatedFallback: Boolean = true
    ): UsagePeriodSnapshot {
        val manager = usageStatsManager
        val nowMillis = System.currentTimeMillis()
        if (manager == null || !hasUsageStatsPermission() || endMillis <= startMillis || startMillis >= nowMillis) {
            return UsagePeriodSnapshot(0L, 0L, 0L, emptyList())
        }

        val launcherPackages = getLauncherPackages()
        val launchablePackages = getLaunchablePackages()
        val eventResult = queryFromEvents(
            manager = manager,
            startMillis = startMillis,
            endMillis = endMillis,
            nowMillis = nowMillis,
            launcherPackages = launcherPackages,
            launchablePackages = launchablePackages,
            overrides = overrides
        )
        if (eventResult.totalTimeMillis > 0L || !allowAggregatedFallback) {
            return eventResult
        }

        return queryFromAggregatedStats(
            manager,
            startMillis,
            endMillis,
            launcherPackages,
            launchablePackages,
            overrides
        )
    }

    fun queryDaySnapshot(
        date: LocalDate,
        overrides: Map<String, AppCategoryOverrideEntity>,
        zone: ZoneId = ZoneId.systemDefault()
    ): UsagePeriodSnapshot {
        val today = LocalDate.now(zone)
        if (date.isAfter(today)) {
            return UsagePeriodSnapshot(0L, 0L, 0L, emptyList())
        }
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val nextDayStart = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val nowMillis = System.currentTimeMillis()
        val end = minOf(nextDayStart, nowMillis)
        if (end <= start) return UsagePeriodSnapshot(0L, 0L, 0L, emptyList())

        // Only allow aggregated fallback for days older than 7 days where OS UsageEvents may have aged out
        val allowFallback = date.isBefore(today.minusDays(7))
        return queryUsageSnapshot(
            startMillis = start,
            endMillis = end,
            overrides = overrides,
            allowAggregatedFallback = allowFallback
        )
    }

    /**
     * Merges multiple daily snapshots (e.g., 7 days in a Week view) into one consistent period
     * snapshot so bar totals, app totals, categories, pickups, and hourly distributions always agree.
     */
    fun mergeSnapshots(
        snapshots: List<UsagePeriodSnapshot>,
        overrides: Map<String, AppCategoryOverrideEntity>
    ): UsagePeriodSnapshot {
        if (snapshots.isEmpty()) return UsagePeriodSnapshot(0L, 0L, 0L, emptyList())

        val durationByPkg = mutableMapOf<String, Long>()
        val launchesByPkg = mutableMapOf<String, Int>()
        val longestByPkg = mutableMapOf<String, Long>()
        val firstUsedByPkg = mutableMapOf<String, Long>()
        val lastUsedByPkg = mutableMapOf<String, Long>()
        val hourlyMins = IntArray(24)

        var totalPickups = 0
        var firstAct = Long.MAX_VALUE
        var lastAct = 0L

        for (snap in snapshots) {
            totalPickups += snap.screenPickups
            if (snap.firstActivityMillis > 0L && snap.firstActivityMillis < firstAct) {
                firstAct = snap.firstActivityMillis
            }
            if (snap.lastActivityMillis > lastAct) {
                lastAct = snap.lastActivityMillis
            }
            for (h in 0 until 24) {
                hourlyMins[h] += snap.hourlyMinutes.getOrElse(h) { 0 }
            }
            for (app in snap.apps) {
                val pkg = app.packageName
                durationByPkg[pkg] = (durationByPkg[pkg] ?: 0L) + app.totalTimeMillis
                launchesByPkg[pkg] = (launchesByPkg[pkg] ?: 0) + app.launchCount
                if (app.longestSessionMillis > (longestByPkg[pkg] ?: 0L)) {
                    longestByPkg[pkg] = app.longestSessionMillis
                }
                if (app.firstTimeUsedMillis > 0L && app.firstTimeUsedMillis < (firstUsedByPkg[pkg] ?: Long.MAX_VALUE)) {
                    firstUsedByPkg[pkg] = app.firstTimeUsedMillis
                }
                if (app.lastTimeUsedMillis > (lastUsedByPkg[pkg] ?: 0L)) {
                    lastUsedByPkg[pkg] = app.lastTimeUsedMillis
                }
            }
        }

        return buildSnapshot(
            durationByPkg = durationByPkg,
            launchesByPkg = launchesByPkg,
            longestByPkg = longestByPkg,
            firstUsedByPkg = firstUsedByPkg,
            lastUsedByPkg = lastUsedByPkg,
            hourlyMinutes = hourlyMins.toList(),
            screenPickups = totalPickups,
            firstActivityMillis = if (firstAct == Long.MAX_VALUE) 0L else firstAct,
            lastActivityMillis = lastAct,
            overrides = overrides
        )
    }

    fun getInstalledLaunchableApps(overrides: Map<String, AppCategoryOverrideEntity>): List<AppUsageItem> {
        return getLaunchablePackages()
            .filter { it != context.packageName }
            .map { pkg ->
                val override = overrides[pkg]
                val appName = override?.appName ?: resolveAppLabel(pkg)
                val category = override?.category?.let { parseCategory(it) } ?: inferCategory(pkg)
                AppUsageItem(
                    packageName = pkg,
                    appName = appName,
                    totalTimeMillis = 0L,
                    launchCount = 0,
                    firstTimeUsedMillis = 0L,
                    lastTimeUsedMillis = 0L,
                    category = category,
                    detailedCategory = inferDetailedCategory(pkg),
                    dailyLimitMinutes = override?.dailyLimitMinutes,
                    percentageOfTotal = 0
                )
            }
            .sortedBy { it.appName.lowercase() }
    }

    private fun queryFromEvents(
        manager: UsageStatsManager,
        startMillis: Long,
        endMillis: Long,
        nowMillis: Long,
        launcherPackages: Set<String>,
        launchablePackages: Set<String>,
        overrides: Map<String, AppCategoryOverrideEntity>
    ): UsagePeriodSnapshot {
        // Query a pre-window lookback stream so sessions that started before midnight are reconstructed and clipped accurately
        val queryStart = (startMillis - UsageSessionReconstructor.LOOKBACK_WINDOW_MILLIS).coerceAtLeast(0L)
        val events = runCatching { manager.queryEvents(queryStart, endMillis) }.getOrNull()
            ?: return UsagePeriodSnapshot(0L, 0L, 0L, emptyList())

        val rawList = ArrayList<RawUsageEvent>(256)
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val normalizedType = mapAndroidEventType(event.eventType) ?: continue
            rawList.add(
                RawUsageEvent(
                    timestampMillis = event.timeStamp,
                    packageName = event.packageName,
                    className = event.className,
                    type = normalizedType
                )
            )
        }

        val reconstructed = UsageSessionReconstructor.reconstruct(
            events = rawList,
            windowStartMillis = startMillis,
            windowEndMillis = endMillis,
            nowMillis = nowMillis,
            zone = ZoneId.systemDefault(),
            launcherPackages = launcherPackages,
            shouldIgnorePackage = { pkg ->
                shouldIgnorePackage(pkg, launcherPackages, launchablePackages)
            }
        )

        return buildSnapshot(
            durationByPkg = reconstructed.durationByPkg,
            launchesByPkg = reconstructed.launchesByPkg,
            longestByPkg = reconstructed.longestByPkg,
            firstUsedByPkg = reconstructed.firstUsedByPkg,
            lastUsedByPkg = reconstructed.lastUsedByPkg,
            hourlyMinutes = reconstructed.hourlyMillis.map { (it / 60_000.0).roundToInt().coerceIn(0, 60) },
            screenPickups = reconstructed.screenPickups,
            firstActivityMillis = reconstructed.firstActivityMillis,
            lastActivityMillis = reconstructed.lastActivityMillis,
            overrides = overrides
        )
    }

    private fun mapAndroidEventType(eventType: Int): NormalizedEventType? {
        return when (eventType) {
            UsageEvents.Event.ACTIVITY_RESUMED -> NormalizedEventType.ACTIVITY_RESUMED
            UsageEvents.Event.ACTIVITY_PAUSED -> NormalizedEventType.ACTIVITY_PAUSED
            UsageEvents.Event.ACTIVITY_STOPPED -> NormalizedEventType.ACTIVITY_STOPPED
            UsageEvents.Event.SCREEN_INTERACTIVE -> NormalizedEventType.SCREEN_INTERACTIVE
            UsageEvents.Event.SCREEN_NON_INTERACTIVE -> NormalizedEventType.SCREEN_NON_INTERACTIVE
            UsageEvents.Event.KEYGUARD_SHOWN -> NormalizedEventType.KEYGUARD_SHOWN
            UsageEvents.Event.KEYGUARD_HIDDEN -> NormalizedEventType.KEYGUARD_HIDDEN
            UsageEvents.Event.DEVICE_SHUTDOWN -> NormalizedEventType.DEVICE_SHUTDOWN
            UsageEvents.Event.DEVICE_STARTUP -> NormalizedEventType.DEVICE_STARTUP
            else -> null
        }
    }

    private fun queryFromAggregatedStats(
        manager: UsageStatsManager,
        startMillis: Long,
        endMillis: Long,
        launcherPackages: Set<String>,
        launchablePackages: Set<String>,
        overrides: Map<String, AppCategoryOverrideEntity>
    ): UsagePeriodSnapshot {
        val rawStats = runCatching {
            manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMillis, endMillis)
        }.getOrNull().orEmpty()

        val durationByPkg = mutableMapOf<String, Long>()
        val firstUsedByPkg = mutableMapOf<String, Long>()
        val lastUsedByPkg = mutableMapOf<String, Long>()
        val launchesByPkg = mutableMapOf<String, Int>()
        var firstAct = Long.MAX_VALUE
        var lastAct = 0L

        rawStats.forEach { stat ->
            val pkg = stat.packageName ?: return@forEach
            val fgMillis = stat.totalTimeInForeground
            if (fgMillis <= 0L ||
                shouldIgnorePackage(pkg, launcherPackages, launchablePackages)
            ) return@forEach
            // Filter out buckets whose last activity occurred before our requested window
            if (stat.lastTimeUsed in 1L until startMillis) return@forEach

            durationByPkg[pkg] = (durationByPkg[pkg] ?: 0L) + fgMillis
            if (stat.firstTimeStamp > 0L) {
                val prev = firstUsedByPkg[pkg]
                if (prev == null || stat.firstTimeStamp < prev) firstUsedByPkg[pkg] = stat.firstTimeStamp
                if (stat.firstTimeStamp < firstAct) firstAct = stat.firstTimeStamp
            }
            if (stat.lastTimeUsed > (lastUsedByPkg[pkg] ?: 0L)) {
                lastUsedByPkg[pkg] = stat.lastTimeUsed
            }
            if (stat.lastTimeUsed > lastAct) lastAct = stat.lastTimeUsed
            // UsageStats exposes no launch count; retain one approximate active-day visit per bucket.
            launchesByPkg[pkg] = (launchesByPkg[pkg] ?: 0) + 1
        }

        return buildSnapshot(
            durationByPkg = durationByPkg,
            launchesByPkg = launchesByPkg,
            longestByPkg = emptyMap(),
            firstUsedByPkg = firstUsedByPkg,
            lastUsedByPkg = lastUsedByPkg,
            hourlyMinutes = List(24) { 0 },
            screenPickups = 0,
            firstActivityMillis = if (firstAct == Long.MAX_VALUE) 0L else firstAct,
            lastActivityMillis = lastAct,
            overrides = overrides
        )
    }

    private fun buildSnapshot(
        durationByPkg: Map<String, Long>,
        launchesByPkg: Map<String, Int>,
        longestByPkg: Map<String, Long>,
        firstUsedByPkg: Map<String, Long>,
        lastUsedByPkg: Map<String, Long>,
        hourlyMinutes: List<Int>,
        screenPickups: Int,
        firstActivityMillis: Long,
        lastActivityMillis: Long,
        overrides: Map<String, AppCategoryOverrideEntity>
    ): UsagePeriodSnapshot {
        val filtered = durationByPkg.filterValues { it >= 5_000L }
        val totalMillis = filtered.values.sum()
        if (totalMillis <= 0L) {
            return UsagePeriodSnapshot(
                totalTimeMillis = 0L,
                productiveTimeMillis = 0L,
                distractingTimeMillis = 0L,
                apps = emptyList(),
                hourlyMinutes = hourlyMinutes,
                screenPickups = screenPickups
            )
        }

        var productiveMillis = 0L
        var distractingMillis = 0L
        var totalLaunches = 0
        var longestOverallMillis = 0L
        var longestOverallApp: String? = null

        val items = filtered.entries
            .sortedByDescending { it.value }
            .map { (pkg, duration) ->
                val override = overrides[pkg]
                val name = override?.appName ?: resolveAppLabel(pkg)
                val category = override?.category?.let { parseCategory(it) } ?: inferCategory(pkg)
                when (category) {
                    AppCategory.PRODUCTIVE -> productiveMillis += duration
                    AppCategory.DISTRACTING -> distractingMillis += duration
                    AppCategory.NEUTRAL -> Unit
                }
                val launches = (launchesByPkg[pkg] ?: 1).coerceAtLeast(1)
                totalLaunches += launches
                val longestForApp = longestByPkg[pkg] ?: duration
                if (longestForApp > longestOverallMillis) {
                    longestOverallMillis = longestForApp
                    longestOverallApp = name
                }

                val pct = ((duration.toDouble() / totalMillis.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
                AppUsageItem(
                    packageName = pkg,
                    appName = name,
                    totalTimeMillis = duration,
                    launchCount = launches,
                    firstTimeUsedMillis = firstUsedByPkg[pkg] ?: 0L,
                    lastTimeUsedMillis = lastUsedByPkg[pkg] ?: 0L,
                    category = category,
                    detailedCategory = inferDetailedCategory(pkg),
                    dailyLimitMinutes = override?.dailyLimitMinutes,
                    percentageOfTotal = pct,
                    longestSessionMillis = longestForApp
                )
            }

        return UsagePeriodSnapshot(
            totalTimeMillis = totalMillis,
            productiveTimeMillis = productiveMillis,
            distractingTimeMillis = distractingMillis,
            apps = items,
            hourlyMinutes = hourlyMinutes,
            screenPickups = screenPickups,
            totalAppLaunches = totalLaunches,
            longestSessionMillis = longestOverallMillis,
            longestSessionAppName = longestOverallApp,
            firstActivityMillis = firstActivityMillis,
            lastActivityMillis = lastActivityMillis
        )
    }

    private fun shouldIgnorePackage(
        pkg: String,
        launcherPackages: Set<String>,
        launchablePackages: Set<String>
    ): Boolean {
        if (pkg == context.packageName || pkg == "android" || pkg == "com.android.systemui") return true
        if (pkg in launcherPackages) return true
        if (pkg.contains("permissioncontroller") || pkg.contains("inputmethod")) return true
        return pkg !in launchablePackages
    }

    private fun getLaunchablePackages(): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()
    }

    internal fun getLauncherPackages(): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())
        return resolved.mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    fun resolveAppLabel(packageName: String): String {
        return runCatching {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrElse {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    fun inferCategory(packageName: String): AppCategory {
        val lower = packageName.lowercase()
        val distractingKeywords = listOf(
            "instagram", "tiktok", "musically", "youtube", "reddit", "twitter", "x.android",
            "facebook", "snapchat", "netflix", "twitch", "pinterest", "threads", "game", "candycrush"
        )
        if (distractingKeywords.any { lower.contains(it) }) {
            return AppCategory.DISTRACTING
        }
        val productiveKeywords = listOf(
            "docs", "sheets", "slides", "calendar", "keep", "notion", "obsidian", "anki",
            "duolingo", "kindle", "slack", "teams", "outlook", "gmail", "todoist", "trello",
            "calculator", "notes", "mindful", "health", "fitness", "clock", "deskclock"
        )
        if (productiveKeywords.any { lower.contains(it) }) {
            return AppCategory.PRODUCTIVE
        }

        return runCatching {
            val info = packageManager.getApplicationInfo(packageName, 0)
            when (info.category) {
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVE
                ApplicationInfo.CATEGORY_SOCIAL,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_GAME -> AppCategory.DISTRACTING
                else -> AppCategory.NEUTRAL
            }
        }.getOrDefault(AppCategory.NEUTRAL)
    }

    fun inferDetailedCategory(packageName: String): DetailedAppCategory {
        val lower = packageName.lowercase()
        return when {
            listOf("youtube", "netflix", "twitch", "spotify", "music", "disney", "hulu", "primevideo", "tiktok", "musically", "game", "roblox", "minecraft", "candycrush").any { lower.contains(it) } ->
                DetailedAppCategory.ENTERTAINMENT
            listOf("instagram", "whatsapp", "facebook", "messenger", "snapchat", "reddit", "twitter", "x.android", "telegram", "discord", "threads", "wechat", "signal", "messaging", "mms").any { lower.contains(it) } ->
                DetailedAppCategory.SOCIAL
            listOf("chrome", "firefox", "browser", "opera", "brave", "edge", "duckduckgo", "googlequicksearchbox", "news").any { lower.contains(it) } ->
                DetailedAppCategory.WEB_SEARCH
            listOf("docs", "sheets", "slides", "calendar", "keep", "notion", "obsidian", "anki", "duolingo", "kindle", "slack", "teams", "outlook", "gmail", "todoist", "trello", "notes", "mindful", "drive").any { lower.contains(it) } ->
                DetailedAppCategory.PRODUCTIVITY
            listOf("calculator", "clock", "deskclock", "settings", "files", "camera", "gallery", "photos", "maps", "weather", "health", "fitness", "contacts", "dialer", "phone").any { lower.contains(it) } ->
                DetailedAppCategory.UTILITIES
            else -> runCatching {
                val info = packageManager.getApplicationInfo(packageName, 0)
                when (info.category) {
                    ApplicationInfo.CATEGORY_VIDEO,
                    ApplicationInfo.CATEGORY_AUDIO,
                    ApplicationInfo.CATEGORY_GAME -> DetailedAppCategory.ENTERTAINMENT
                    ApplicationInfo.CATEGORY_SOCIAL -> DetailedAppCategory.SOCIAL
                    ApplicationInfo.CATEGORY_NEWS -> DetailedAppCategory.WEB_SEARCH
                    ApplicationInfo.CATEGORY_PRODUCTIVITY -> DetailedAppCategory.PRODUCTIVITY
                    ApplicationInfo.CATEGORY_MAPS,
                    ApplicationInfo.CATEGORY_IMAGE -> DetailedAppCategory.UTILITIES
                    else -> DetailedAppCategory.OTHERS
                }
            }.getOrDefault(DetailedAppCategory.OTHERS)
        }
    }

    private fun parseCategory(value: String): AppCategory {
        return runCatching { AppCategory.valueOf(value) }.getOrDefault(AppCategory.NEUTRAL)
    }

    companion object {
        internal fun attributeDurationAcrossHours(
            startMillis: Long,
            durationMillis: Long,
            zone: ZoneId,
            hourlyMillis: LongArray
        ) = UsageSessionReconstructor.attributeDurationAcrossHours(startMillis, durationMillis, zone, hourlyMillis)
    }
}
