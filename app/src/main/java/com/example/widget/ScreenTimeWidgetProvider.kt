package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.MindfulDao
import com.example.data.local.MindfulPreferences
import com.example.data.usage.UsageStatsDataSource
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class ScreenTimeWidgetProvider : AppWidgetProvider() {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun dao(): MindfulDao
        fun preferences(): MindfulPreferences
        fun usageStatsDataSource(): UsageStatsDataSource
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    WidgetEntryPoint::class.java
                )
                val usageStatsDataSource = entryPoint.usageStatsDataSource()
                val overrides = entryPoint.dao().getAppOverridesSync().associateBy { it.packageName }
                val todaySnapshot = usageStatsDataSource.queryDaySnapshot(LocalDate.now(), overrides)
                val settings = entryPoint.preferences().getSettingsSync()
                updateWidgets(
                    context = context,
                    appWidgetManager = appWidgetManager,
                    appWidgetIds = appWidgetIds,
                    todayMinutes = (todaySnapshot.totalTimeMillis / 60_000L).toInt(),
                    goalMinutes = settings.dailyGoalMinutes,
                    hasUsagePermission = usageStatsDataSource.hasUsageStatsPermission()
                )
            } catch (exception: Exception) {
                Log.e(TAG, "Unable to refresh screen-time widget", exception)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "ScreenTimeWidget"

        fun updateAll(
            context: Context,
            todayMinutes: Int,
            goalMinutes: Int,
            hasUsagePermission: Boolean
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ScreenTimeWidgetProvider::class.java)
            updateWidgets(
                context = context,
                appWidgetManager = manager,
                appWidgetIds = manager.getAppWidgetIds(component),
                todayMinutes = todayMinutes,
                goalMinutes = goalMinutes,
                hasUsagePermission = hasUsagePermission
            )
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            todayMinutes: Int,
            goalMinutes: Int,
            hasUsagePermission: Boolean
        ) {
            if (appWidgetIds.isEmpty()) return

            val openAppIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val safeGoal = goalMinutes.coerceAtLeast(1)
            val progress = (todayMinutes * 100 / safeGoal).coerceIn(0, 100)
            val remaining = (goalMinutes - todayMinutes).coerceAtLeast(0)
            val views = RemoteViews(context.packageName, R.layout.widget_screen_time).apply {
                setTextViewText(
                    R.id.widget_screen_time_value,
                    if (hasUsagePermission) formatMinutes(todayMinutes) else "--"
                )
                setTextViewText(
                    R.id.widget_screen_time_goal,
                    "of ${formatMinutes(goalMinutes)} daily goal"
                )
                setTextViewText(
                    R.id.widget_screen_time_status,
                    when {
                        !hasUsagePermission -> "Open Mindful to connect usage access"
                        remaining > 0 -> "${formatMinutes(remaining)} remaining today"
                        else -> "Daily goal reached — take a mindful break"
                    }
                )
                setProgressBar(R.id.widget_screen_time_progress, 100, progress, false)
                setOnClickPendingIntent(R.id.widget_screen_time_root, openAppIntent)
            }
            appWidgetManager.updateAppWidget(appWidgetIds, views)
        }

        private fun formatMinutes(minutes: Int): String {
            val safeMinutes = minutes.coerceAtLeast(0)
            val hours = safeMinutes / 60
            val remainder = safeMinutes % 60
            return when {
                hours == 0 -> "$remainder min"
                remainder == 0 -> "${hours}h"
                else -> "${hours}h ${remainder}m"
            }
        }
    }
}
