package com.example.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.MindfulPreferences
import com.example.data.repository.MindfulRepository
import com.example.widget.ScreenTimeWidgetProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import java.time.LocalTime

class UsageSyncWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface UsageSyncEntryPoint {
        fun repository(): MindfulRepository
        fun preferences(): MindfulPreferences
    }

    override suspend fun doWork(): Result {
        return runCatching {
            val entryPoint = EntryPointAccessors.fromApplication(
                appContext.applicationContext,
                UsageSyncEntryPoint::class.java
            )
            val repo = entryPoint.repository()
            val prefs = entryPoint.preferences()

            repo.initializeAndSync()

            val settings = prefs.getSettingsSync()
            ScreenTimeWidgetProvider.updateAll(
                context = appContext,
                todayMinutes = (repo.todaySnapshot.value.totalTimeMillis / 60_000L).toInt(),
                goalMinutes = settings.dailyGoalMinutes,
                hasUsagePermission = repo.hasUsagePermission.value
            )
            if (settings.notificationsEnabled && canPostNotifications()) {
                val today = LocalDate.now()
                val todayIso = today.toString()
                val currentHour = LocalTime.now().hour

                // 1. Fire daily check-in reminder at most once per calendar day once reminderHour is reached
                if (currentHour >= settings.reminderHour && settings.lastCheckInDateIso != todayIso) {
                    val todayMins = (repo.todaySnapshot.value.totalTimeMillis / 60_000L).toInt()
                    postMindfulCheckInNotification(todayMins, settings.dailyGoalMinutes)
                    prefs.markCheckInNotified(todayIso)
                }

                // 2. Sunday Weekly Wellbeing Recap notification (Sunday evening)
                if (today.dayOfWeek == java.time.DayOfWeek.SUNDAY &&
                    currentHour >= 18 &&
                    settings.lastSundayRecapNotifiedIso != todayIso
                ) {
                    val recap = repo.weeklyWellbeingRecap.value
                    if (recap != null && recap.totalMinutesThisWeek > 0) {
                        postSundayRecapNotification(recap.headline)
                        prefs.markSundayRecapNotified(todayIso)
                    }
                }

                // 3. Gently notify once per app per day if a user-configured daily limit is exceeded
                val exceededApps = repo.getExceededLimitedAppsToday()
                if (exceededApps.isNotEmpty()) {
                    val alreadyNotified = if (settings.lastLimitAlertsDateIso == todayIso) {
                        settings.notifiedLimitPackagesCsv
                            .split(',')
                            .filter { it.isNotBlank() }
                            .toMutableSet()
                    } else {
                        mutableSetOf()
                    }

                    val newlyExceeded = exceededApps.filter { it.packageName !in alreadyNotified }
                    if (newlyExceeded.isNotEmpty()) {
                        val hardBlockingActive = repo.checkAccessibilityEnabled() && settings.hardBlockingEnabled
                        postAppLimitNotification(
                            appNames = newlyExceeded.map { it.appName },
                            hardBlockingActive = hardBlockingActive
                        )
                        newlyExceeded.forEach { alreadyNotified.add(it.packageName) }
                        prefs.markLimitPackagesNotified(todayIso, alreadyNotified)
                    }
                }
            }
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun ensureChannel(manager: NotificationManager) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Mindful Daily Check-In",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Gentle daily screen-time balance, Sunday recaps, and app-limit reminders"
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildMainPendingIntent(requestCode: Int): PendingIntent {
        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            appContext,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun postMindfulCheckInNotification(todayMinutes: Int, goalMinutes: Int) {
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        ensureChannel(manager)

        val message = if (todayMinutes <= goalMinutes) {
            "You are on track today with ${todayMinutes / 60}h ${todayMinutes % 60}m of screen time."
        } else {
            "Take a calm breather — consider starting a short Focus session to unwind."
        }

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mindful)
            .setContentTitle("Mindful Check-In")
            .setContentText(message)
            .setContentIntent(buildMainPendingIntent(NOTIFICATION_ID))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        }
    }

    private fun postSundayRecapNotification(headline: String) {
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        ensureChannel(manager)

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mindful)
            .setContentTitle("Your Sunday Wellbeing Recap")
            .setContentText(headline)
            .setContentIntent(buildMainPendingIntent(SUNDAY_RECAP_NOTIFICATION_ID))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(SUNDAY_RECAP_NOTIFICATION_ID, notification)
        }
    }

    private fun postAppLimitNotification(appNames: List<String>, hardBlockingActive: Boolean) {
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        ensureChannel(manager)

        val message = if (appNames.size == 1) {
            if (hardBlockingActive) {
                "Daily limit reached for ${appNames.first()} — blocking is active."
            } else {
                "You reached your daily limit for ${appNames.first()}."
            }
        } else {
            val joined = appNames.take(2).joinToString(" & ")
            if (hardBlockingActive) {
                "Daily limits reached for $joined — blocking is active."
            } else {
                "You reached your daily limits for $joined."
            }
        }

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mindful)
            .setContentTitle("Mindful App Limit")
            .setContentText(message)
            .setContentIntent(buildMainPendingIntent(LIMIT_NOTIFICATION_ID))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(LIMIT_NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val WORK_NAME = "mindful_periodic_usage_sync"
        private const val CHANNEL_ID = "mindful_daily_reminders"
        private const val NOTIFICATION_ID = 1004
        private const val LIMIT_NOTIFICATION_ID = 1005
        private const val SUNDAY_RECAP_NOTIFICATION_ID = 1006
    }
}
