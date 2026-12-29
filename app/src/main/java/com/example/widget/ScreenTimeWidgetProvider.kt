package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Log
import android.widget.RemoteViews
import androidx.core.content.edit
import com.example.MainActivity
import com.example.R
import com.example.data.local.MindfulDao
import com.example.data.local.MindfulPreferences
import com.example.data.usage.UsageStatsDataSource
import com.example.domain.model.AppUsageItem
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
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    WidgetEntryPoint::class.java
                )
                val dataSource = entryPoint.usageStatsDataSource()
                val dao = entryPoint.dao()
                val overrides = dao.getAppOverridesSync().associateBy { it.packageName }
                val today = LocalDate.now()
                val snapshot = dataSource.queryDaySnapshot(today, overrides)
                val yesterday = dataSource.queryDaySnapshot(today.minusDays(1), overrides)
                val settings = entryPoint.preferences().getSettingsSync()
                updateWidgets(
                    context = context,
                    manager = appWidgetManager,
                    ids = appWidgetIds,
                    todayMinutes = (snapshot.totalTimeMillis / 60_000L).toInt(),
                    goalMinutes = settings.dailyGoalMinutes,
                    hasUsagePermission = dataSource.hasUsageStatsPermission(),
                    yesterdayMinutes = (yesterday.totalTimeMillis / 60_000L).toInt(),
                    topApps = snapshot.apps.sortedByDescending { it.totalTimeMillis }.take(5)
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
        private const val PREFERENCES = "screen_time_widget_preferences"
        private const val STYLE_PREFIX = "widget_style_"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ScreenTimeWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                context.sendBroadcast(Intent(context, ScreenTimeWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                })
            }
        }

        fun requestRefresh(context: Context, widgetId: Int) {
            val intent = Intent(context, ScreenTimeWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
            }
            context.sendBroadcast(intent)
        }

        fun saveStyle(context: Context, widgetId: Int, style: Int) {
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit {
                    putInt("$STYLE_PREFIX$widgetId", style)
                }
        }

        fun getStyle(context: Context, widgetId: Int): Int {
            return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getInt("$STYLE_PREFIX$widgetId", WidgetStyle.OVERVIEW)
        }

        private fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray,
            todayMinutes: Int,
            goalMinutes: Int,
            hasUsagePermission: Boolean,
            yesterdayMinutes: Int,
            topApps: List<AppUsageItem>
        ) {
            if (ids.isEmpty()) return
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
            val delta = yesterdayMinutes - todayMinutes
            val yesterdayLabel = when {
                yesterdayMinutes <= 0 -> "Your screen time today"
                delta > 0 -> "${formatMinutes(delta)} less than yesterday"
                delta < 0 -> "${formatMinutes(-delta)} more than yesterday"
                else -> "Same as yesterday"
            }
            ids.forEach { id ->
                val style = getStyle(context, id)
                val layout = WidgetStyle.layoutFor(style)
                val views = RemoteViews(context.packageName, layout).apply {
                    setTextViewText(
                        R.id.widget_screen_time_value,
                        if (hasUsagePermission) formatMinutes(todayMinutes) else "--"
                    )
                    setTextViewText(
                        R.id.widget_screen_time_goal,
                        "of ${formatMinutes(goalMinutes)}"
                    )
                    setTextViewText(
                        R.id.widget_screen_time_status,
                        when {
                            !hasUsagePermission -> "Connect usage access in Mindful"
                            remaining > 0 -> "${formatMinutes(remaining)} left today"
                            else -> "Daily goal reached"
                        }
                    )
                    setProgressBar(R.id.widget_screen_time_progress, 100, progress, false)
                    setOnClickPendingIntent(R.id.widget_screen_time_root, openAppIntent)
                    when (style) {
                        WidgetStyle.OVERVIEW -> {
                            setTextViewText(R.id.widget_screen_time_comparison, yesterdayLabel)
                            topApps.forEachIndexed { index, app ->
                                val iconId = WidgetStyle.appIconIds[index]
                                try {
                                    setImageViewBitmap(iconId, appIcon(context, app.packageName))
                                    setViewVisibility(iconId, android.view.View.VISIBLE)
                                } catch (exception: PackageManager.NameNotFoundException) {
                                    Log.w(TAG, "App icon unavailable for ${app.packageName}", exception)
                                    setViewVisibility(iconId, android.view.View.GONE)
                                }
                            }
                        }
                        WidgetStyle.COMPACT ->
                            setTextViewText(R.id.widget_screen_time_status, yesterdayLabel)
                        WidgetStyle.MINIMAL ->
                            setTextViewText(R.id.widget_screen_time_status, yesterdayLabel)
                        WidgetStyle.NATURE ->
                            setTextViewText(
                                R.id.widget_screen_time_status,
                                if (hasUsagePermission) "${formatMinutes(remaining)} left to your goal"
                                else "Connect usage access in Mindful"
                            )
                        WidgetStyle.ANALOG -> {
                            setTextViewText(
                                R.id.widget_screen_time_status,
                                when {
                                    !hasUsagePermission -> "Connect usage access in Mindful"
                                    remaining > 0 -> "Under your daily goal"
                                    else -> "Daily goal reached"
                                }
                            )
                        }
                    }
                }
                manager.updateAppWidget(id, views)
            }
        }

        private fun appIcon(context: Context, packageName: String): Bitmap {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val size = (48 * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
            return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { bitmap ->
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, size, size)
                drawable.draw(canvas)
            }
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

object WidgetStyle {
    const val OVERVIEW = 0
    const val COMPACT = 2
    const val MINIMAL = 3
    const val NATURE = 4
    const val ANALOG = 5
    private const val LEGACY_GOAL = 1

    val options = listOf(OVERVIEW, COMPACT, MINIMAL, NATURE, ANALOG)

    val appIconIds = listOf(
        R.id.widget_app_icon_1,
        R.id.widget_app_icon_2,
        R.id.widget_app_icon_3,
        R.id.widget_app_icon_4,
        R.id.widget_app_icon_5
    )

    val labels = listOf(
        "Usage Overview",
        "Compact",
        "Minimal",
        "Nature",
        "Analog"
    )

    fun layoutFor(style: Int): Int = when (style) {
        COMPACT -> R.layout.widget_screen_time_compact
        MINIMAL -> R.layout.widget_screen_time_minimal
        NATURE -> R.layout.widget_screen_time_nature
        ANALOG -> R.layout.widget_screen_time_analog
        LEGACY_GOAL -> R.layout.widget_screen_time
        else -> R.layout.widget_screen_time
    }
}
