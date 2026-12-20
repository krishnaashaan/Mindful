package com.example.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.app.AlertDialog

class ScreenTimeWidgetConfigureActivity : Activity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var selectedStyle = WidgetStyle.OVERVIEW

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        selectedStyle = WidgetStyle.options.indexOf(
            ScreenTimeWidgetProvider.getStyle(this, widgetId)
        ).coerceAtLeast(0)

        setResult(RESULT_CANCELED)
        AlertDialog.Builder(this)
            .setTitle("Choose a widget style")
            .setSingleChoiceItems(WidgetStyle.labels.toTypedArray(), selectedStyle) { _, which ->
                selectedStyle = which
            }
            .setPositiveButton("Add widget") { _, _ ->
                ScreenTimeWidgetProvider.saveStyle(
                    this,
                    widgetId,
                    WidgetStyle.options[selectedStyle]
                )
                val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                setResult(RESULT_OK, result)
                ScreenTimeWidgetProvider.requestRefresh(this, widgetId)
                finish()
            }
            .setNegativeButton("Cancel") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }
}
