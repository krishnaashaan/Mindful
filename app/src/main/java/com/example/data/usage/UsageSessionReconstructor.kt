package com.example.data.usage

import java.time.Instant
import java.time.ZoneId

enum class NormalizedEventType(val sortOrder: Int) {
    DEVICE_STARTUP(0),
    SCREEN_INTERACTIVE(1),
    KEYGUARD_HIDDEN(2),
    ACTIVITY_RESUMED(3),
    ACTIVITY_PAUSED(4),
    ACTIVITY_STOPPED(5),
    KEYGUARD_SHOWN(6),
    SCREEN_NON_INTERACTIVE(7),
    DEVICE_SHUTDOWN(8)
}

data class RawUsageEvent(
    val timestampMillis: Long,
    val packageName: String?,
    val className: String?,
    val type: NormalizedEventType
)

data class ReconstructedUsageResult(
    val durationByPkg: Map<String, Long>,
    val launchesByPkg: Map<String, Int>,
    val longestByPkg: Map<String, Long>,
    val firstUsedByPkg: Map<String, Long>,
    val lastUsedByPkg: Map<String, Long>,
    val hourlyMillis: LongArray,
    val screenPickups: Int,
    val firstActivityMillis: Long,
    val lastActivityMillis: Long
)

/**
 * Pure, deterministic, idempotent foreground session reconstruction engine.
 *
 * Handles:
 * - Multi-activity transitions within the same package (tracks active component set per package)
 * - Out-of-order and duplicate UsageEvents
 * - Screen-off, keyguard lock, device shutdown, and device startup recovery
 * - Midnight / query-window clipping using a pre-window lookback stream
 * - Time-zone and DST-aware hourly bucket attribution
 * - Conservative open-tail caps so missing OS pause/screen-off events cannot fabricate hours
 */
object UsageSessionReconstructor {

    const val LOOKBACK_WINDOW_MILLIS = 4 * 3_600_000L
    private const val ONE_HOUR_MILLIS = 3_600_000L
    private const val MAX_SINGLE_SESSION_MILLIS = 4 * 3_600_000L
    private const val MAX_UNPAUSED_SWITCH_MILLIS = 2 * 3_600_000L
    private const val MAX_OPEN_TAIL_PAST_DAY_MILLIS = 30 * 60_000L
    private const val MAX_OPEN_TAIL_LIVE_MILLIS = 60 * 60_000L
    private const val SAME_APP_RELAUNCH_DEBOUNCE_MILLIS = 2_000L
    private const val PICKUP_DEBOUNCE_MILLIS = 3_000L

    fun reconstruct(
        events: List<RawUsageEvent>,
        windowStartMillis: Long,
        windowEndMillis: Long,
        nowMillis: Long,
        zone: ZoneId,
        launcherPackages: Set<String>,
        shouldIgnorePackage: (String) -> Boolean
    ): ReconstructedUsageResult {
        val hourlyMillis = LongArray(24)
        if (windowEndMillis <= windowStartMillis || events.isEmpty()) {
            return ReconstructedUsageResult(
                durationByPkg = emptyMap(),
                launchesByPkg = emptyMap(),
                longestByPkg = emptyMap(),
                firstUsedByPkg = emptyMap(),
                lastUsedByPkg = emptyMap(),
                hourlyMillis = hourlyMillis,
                screenPickups = 0,
                firstActivityMillis = 0L,
                lastActivityMillis = 0L
            )
        }

        val effectiveEnd = minOf(windowEndMillis, nowMillis)
        if (effectiveEnd <= windowStartMillis) {
            return ReconstructedUsageResult(
                durationByPkg = emptyMap(),
                launchesByPkg = emptyMap(),
                longestByPkg = emptyMap(),
                firstUsedByPkg = emptyMap(),
                lastUsedByPkg = emptyMap(),
                hourlyMillis = hourlyMillis,
                screenPickups = 0,
                firstActivityMillis = 0L,
                lastActivityMillis = 0L
            )
        }

        // 1. Filter valid timestamps, sort stably chronologically, and deduplicate exact duplicates
        val sortedEvents = events
            .asSequence()
            .filter { it.timestampMillis > 0L && it.timestampMillis <= effectiveEnd }
            .sortedWith(
                compareBy<RawUsageEvent> { it.timestampMillis }
                    .thenBy { it.type.sortOrder }
            )
            .toList()

        val durationByPkg = mutableMapOf<String, Long>()
        val launchesByPkg = mutableMapOf<String, Int>()
        val longestByPkg = mutableMapOf<String, Long>()
        val firstUsedByPkg = mutableMapOf<String, Long>()
        val lastUsedByPkg = mutableMapOf<String, Long>()

        var screenPickups = 0
        var lastPickupMillis = -1L
        var firstActivity = Long.MAX_VALUE
        var lastActivity = 0L

        var screenInteractive = true
        var activePackage: String? = null
        var activeSessionStartMillis = 0L
        val activeComponents = mutableSetOf<String>()

        var lastClosedPackage: String? = null
        var lastClosedAtMillis = -1L
        var continuousSessionMillis = 0L

        fun closeActiveSession(endTimeMillis: Long, maxDurationMillis: Long) {
            val pkg = activePackage ?: return
            val sessionStart = activeSessionStartMillis
            activePackage = null
            activeSessionStartMillis = 0L
            activeComponents.clear()

            if (endTimeMillis <= sessionStart) return
            val boundedEnd = minOf(endTimeMillis, sessionStart + maxDurationMillis)
            val clippedStart = maxOf(sessionStart, windowStartMillis)
            val clippedEnd = minOf(boundedEnd, effectiveEnd)

            if (clippedEnd > clippedStart) {
                val delta = clippedEnd - clippedStart
                durationByPkg[pkg] = (durationByPkg[pkg] ?: 0L) + delta

                val combinedContinuous = if (
                    lastClosedPackage == pkg &&
                    lastClosedAtMillis >= 0L &&
                    (sessionStart - lastClosedAtMillis) in 0L..SAME_APP_RELAUNCH_DEBOUNCE_MILLIS
                ) {
                    continuousSessionMillis + delta
                } else {
                    delta
                }
                continuousSessionMillis = combinedContinuous
                if (combinedContinuous > (longestByPkg[pkg] ?: 0L)) {
                    longestByPkg[pkg] = combinedContinuous
                }

                // If session carried across midnight/windowStart, credit at least 1 active visit in this window
                if ((launchesByPkg[pkg] ?: 0) == 0) {
                    launchesByPkg[pkg] = 1
                }

                if (clippedStart < (firstUsedByPkg[pkg] ?: Long.MAX_VALUE)) {
                    firstUsedByPkg[pkg] = clippedStart
                }
                if (clippedEnd > (lastUsedByPkg[pkg] ?: 0L)) {
                    lastUsedByPkg[pkg] = clippedEnd
                }
                if (clippedStart < firstActivity) firstActivity = clippedStart
                if (clippedEnd > lastActivity) lastActivity = clippedEnd

                attributeDurationAcrossHours(clippedStart, delta, zone, hourlyMillis)
            }

            lastClosedPackage = pkg
            lastClosedAtMillis = boundedEnd
        }

        var prevEvent: RawUsageEvent? = null
        for (ev in sortedEvents) {
            // Deduplicate identical consecutive events
            if (prevEvent != null &&
                prevEvent.timestampMillis == ev.timestampMillis &&
                prevEvent.type == ev.type &&
                prevEvent.packageName == ev.packageName &&
                prevEvent.className == ev.className
            ) {
                continue
            }
            prevEvent = ev

            val t = ev.timestampMillis
            when (ev.type) {
                NormalizedEventType.DEVICE_STARTUP -> {
                    // Any unclosed session prior to a sudden reboot/crash is invalid; discard it cleanly
                    activePackage = null
                    activeSessionStartMillis = 0L
                    activeComponents.clear()
                    screenInteractive = true
                }

                NormalizedEventType.DEVICE_SHUTDOWN -> {
                    closeActiveSession(t, MAX_SINGLE_SESSION_MILLIS)
                    screenInteractive = false
                }

                NormalizedEventType.SCREEN_NON_INTERACTIVE,
                NormalizedEventType.KEYGUARD_SHOWN -> {
                    closeActiveSession(t, MAX_SINGLE_SESSION_MILLIS)
                    screenInteractive = false
                }

                NormalizedEventType.SCREEN_INTERACTIVE,
                NormalizedEventType.KEYGUARD_HIDDEN -> {
                    screenInteractive = true
                    if (t >= windowStartMillis && (lastPickupMillis < 0L || (t - lastPickupMillis) > PICKUP_DEBOUNCE_MILLIS)) {
                        screenPickups++
                        lastPickupMillis = t
                    }
                }

                NormalizedEventType.ACTIVITY_RESUMED -> {
                    val pkg = ev.packageName ?: continue
                    val componentKey = ev.className?.takeIf { it.isNotBlank() } ?: pkg

                    // Navigating to the home screen launcher terminates the previously foreground app
                    if (pkg in launcherPackages) {
                        closeActiveSession(t, MAX_SINGLE_SESSION_MILLIS)
                        continue
                    }

                    // Ignore transient system overlays/IMEs without closing the underlying app session
                    if (shouldIgnorePackage(pkg)) {
                        continue
                    }

                    screenInteractive = true

                    if (activePackage != null && activePackage != pkg) {
                        closeActiveSession(t, MAX_UNPAUSED_SWITCH_MILLIS)
                    }

                    if (activePackage == pkg) {
                        // Same package moving between its own activities: keep continuous session alive
                        activeComponents.add(componentKey)
                    } else {
                        val isRapidSameAppResume = lastClosedPackage == pkg &&
                            lastClosedAtMillis >= 0L &&
                            (t - lastClosedAtMillis) in 0L..SAME_APP_RELAUNCH_DEBOUNCE_MILLIS
                        activePackage = pkg
                        activeSessionStartMillis = t
                        activeComponents.clear()
                        activeComponents.add(componentKey)
                        if (t >= windowStartMillis && !isRapidSameAppResume) {
                            launchesByPkg[pkg] = (launchesByPkg[pkg] ?: 0) + 1
                        }
                    }
                }

                NormalizedEventType.ACTIVITY_PAUSED,
                NormalizedEventType.ACTIVITY_STOPPED -> {
                    val pkg = ev.packageName ?: continue
                    val componentKey = ev.className?.takeIf { it.isNotBlank() } ?: pkg

                    if (activePackage == pkg) {
                        val removed = activeComponents.remove(componentKey)
                        // If className wasn't matched (e.g., OS omitted className on pause), only close when 1 component left
                        if (activeComponents.isEmpty() || (!removed && activeComponents.size <= 1)) {
                            closeActiveSession(t, MAX_SINGLE_SESSION_MILLIS)
                        }
                    }
                }
            }
        }

        // Close any legitimately active session still open at the end of the query window
        if (activePackage != null && screenInteractive) {
            val isLiveWindow = windowEndMillis >= nowMillis
            val maxOpenTail = if (isLiveWindow) MAX_OPEN_TAIL_LIVE_MILLIS else MAX_OPEN_TAIL_PAST_DAY_MILLIS
            closeActiveSession(effectiveEnd, maxOpenTail)
        }

        return ReconstructedUsageResult(
            durationByPkg = durationByPkg,
            launchesByPkg = launchesByPkg,
            longestByPkg = longestByPkg,
            firstUsedByPkg = firstUsedByPkg,
            lastUsedByPkg = lastUsedByPkg,
            hourlyMillis = hourlyMillis,
            screenPickups = screenPickups,
            firstActivityMillis = if (firstActivity == Long.MAX_VALUE) 0L else firstActivity,
            lastActivityMillis = lastActivity
        )
    }

    /**
     * Splits a continuous foreground session across hour boundaries using ZonedDateTime
     * (handling DST spring-forward and fall-back safely) and caps each hour bucket at 60 minutes.
     */
    internal fun attributeDurationAcrossHours(
        startMillis: Long,
        durationMillis: Long,
        zone: ZoneId,
        hourlyMillis: LongArray
    ) {
        if (durationMillis <= 0L || hourlyMillis.size < 24) return
        var cursor = startMillis
        var remaining = durationMillis
        while (remaining > 0L) {
            val zoned = Instant.ofEpochMilli(cursor).atZone(zone)
            val hour = zoned.hour.coerceIn(0, 23)
            val nextHourStart = zoned
                .withMinute(0)
                .withSecond(0)
                .withNano(0)
                .plusHours(1)
                .toInstant()
                .toEpochMilli()
            val slice = minOf(remaining, (nextHourStart - cursor).coerceAtLeast(1L))
            hourlyMillis[hour] = (hourlyMillis[hour] + slice).coerceAtMost(ONE_HOUR_MILLIS)
            cursor += slice
            remaining -= slice
        }
    }
}
