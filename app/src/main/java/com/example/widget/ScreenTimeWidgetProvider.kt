package com.example.widget

import android.app.PendingIntent
import android.app.usage.UsageStatsManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import java.time.LocalDate
import java.time.ZoneId

/** A lightweight, privacy-preserving snapshot of today's device usage. */
class ScreenTimeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            onUpdate(context, manager, manager.getAppWidgetIds(ComponentName(context, javaClass)))
        }
    }

    private fun update(context: Context, manager: AppWidgetManager, id: Int) {
        val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val usage = context.getSystemService(UsageStatsManager::class.java)
            ?.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, System.currentTimeMillis())
            ?.sumOf { it.totalTimeInForeground } ?: 0L
        val minutes = (usage / 60_000L).toInt()
        val time = if (minutes >= 60) "%dh %dm".format(minutes / 60, minutes % 60) else "${minutes}m"
        val views = RemoteViews(context.packageName, R.layout.screen_time_widget).apply {
            setTextViewText(R.id.widget_time, time)
            setTextViewText(R.id.widget_caption, "Screen time today • Tap to open Mindful")
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_refresh, refreshIntent(context))
        }
        manager.updateAppWidget(id, views)
    }

    private fun openAppIntent(context: Context) = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    private fun refreshIntent(context: Context) = PendingIntent.getBroadcast(
        context, 1, Intent(context, javaClass).setAction(ACTION_REFRESH), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    companion object { const val ACTION_REFRESH = "com.example.widget.REFRESH" }
}
