package com.example.data.blocker

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.R
import com.example.domain.model.AccentPalette
import com.example.domain.model.ThemePreference

/**
 * Instant, zero-extra-permission modal popup rendered via `TYPE_ACCESSIBILITY_OVERLAY`.
 *
 * Unlike launching an Activity from the background (which Android 10–16 BAL restrictions can
 * delay or suppress), `TYPE_ACCESSIBILITY_OVERLAY` is natively granted to any enabled
 * AccessibilityService and guarantees an immediate "App Limit Reached" popup whenever the
 * user attempts to open a hard-limited app.
 */
class AppLimitPopupOverlay(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager: WindowManager? =
        context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

    @Volatile
    private var overlayView: View? = null

    @Volatile
    private var currentBlockedPackage: String? = null

    val isShowing: Boolean
        get() = overlayView != null

    fun isShowingFor(packageName: String): Boolean =
        overlayView != null && currentBlockedPackage == packageName

    fun show(
        packageName: String,
        appName: String,
        reason: BlockReason,
        usedMinutes: Int,
        limitMinutes: Int?,
        focusRemainingMinutes: Int,
        themePreference: ThemePreference,
        accentPalette: AccentPalette,
        onGoHome: () -> Unit,
        onOpenMindful: () -> Unit
    ): Boolean {
        val wm = windowManager ?: return false
        var shown = true
        mainHandler.post {
            runCatching {
                dismissImmediate()
                val view = buildPopupView(
                    packageName = packageName,
                    appName = appName,
                    reason = reason,
                    usedMinutes = usedMinutes,
                    limitMinutes = limitMinutes,
                    focusRemainingMinutes = focusRemainingMinutes,
                    themePreference = themePreference,
                    accentPalette = accentPalette,
                    onGoHome = {
                        dismissImmediate()
                        onGoHome()
                    },
                    onOpenMindful = {
                        dismissImmediate()
                        onOpenMindful()
                    }
                )

                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_DIM_BEHIND,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.CENTER
                    dimAmount = 0.62f
                }

                wm.addView(view, params)
                overlayView = view
                currentBlockedPackage = packageName
            }.onFailure {
                shown = false
            }
        }
        return shown
    }

    fun dismiss() {
        mainHandler.post { dismissImmediate() }
    }

    private fun dismissImmediate() {
        val existing = overlayView ?: return
        runCatching { windowManager?.removeViewImmediate(existing) }
        overlayView = null
        currentBlockedPackage = null
    }

    private fun buildPopupView(
        packageName: String,
        appName: String,
        reason: BlockReason,
        usedMinutes: Int,
        limitMinutes: Int?,
        focusRemainingMinutes: Int,
        themePreference: ThemePreference,
        accentPalette: AccentPalette,
        onGoHome: () -> Unit,
        onOpenMindful: () -> Unit
    ): View {
        val isDark = when (themePreference) {
            ThemePreference.DARK -> true
            ThemePreference.LIGHT -> false
            ThemePreference.SYSTEM -> {
                val uiMode = context.resources.configuration.uiMode and
                    android.content.res.Configuration.UI_MODE_NIGHT_MASK
                uiMode == android.content.res.Configuration.UI_MODE_NIGHT_YES
            }
        }

        val isLavender = accentPalette == AccentPalette.TWILIGHT_LAVENDER
        val cardBg = when {
            isDark && isLavender -> Color.parseColor("#211D2D")
            isDark -> Color.parseColor("#243028")
            else -> Color.parseColor("#FFFFFF")
        }
        val cardBorder = when {
            isDark && isLavender -> Color.parseColor("#3B3350")
            isDark -> Color.parseColor("#37483D")
            else -> Color.parseColor("#E3E6DF")
        }
        val accentColor = when {
            isDark && isLavender -> Color.parseColor("#CBB2F9")
            !isDark && isLavender -> Color.parseColor("#7E57C2")
            isDark -> Color.parseColor("#A5C5A5")
            else -> Color.parseColor("#729477")
        }
        val onAccentColor = if (isDark) Color.parseColor("#181322") else Color.parseColor("#FFFFFF")
        val dangerColor = Color.parseColor("#E57A6D")
        val dangerBg = if (isDark) Color.parseColor("#3B2428") else Color.parseColor("#FDECEC")
        val titleColor = if (isDark) Color.parseColor("#F3EFFA") else Color.parseColor("#1F2A24")
        val bodyColor = if (isDark) Color.parseColor("#B5AFC2") else Color.parseColor("#5C6660")
        val pillBg = if (isDark) Color.parseColor("#2D273B") else Color.parseColor("#F3F4F0")

        val isCustomGoal = reason == BlockReason.CUSTOM_GOAL_ACTIVE
        val isTimedSession = reason != BlockReason.DAILY_LIMIT_REACHED

        val root = object : FrameLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    onGoHome()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            isFocusable = true
            isFocusableInTouchMode = true
            setBackgroundColor(Color.parseColor("#990B0A10"))
            isClickable = true
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(28).toFloat()
                setColor(cardBg)
                setStroke(dp(1), cardBorder)
            }
            elevation = dp(12).toFloat()
            setPadding(dp(24), dp(26), dp(24), dp(22))
        }

        // Top badge pill: "APP LIMIT REACHED" or "FOCUS SESSION ACTIVE"
        val badgeText = TextView(context).apply {
            text = when {
                isCustomGoal -> "CUSTOM GOAL ACTIVE"
                isTimedSession -> "FOCUS MODE ACTIVE"
                else -> "APP LIMIT REACHED"
            }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            setTextColor(if (isTimedSession) accentColor else dangerColor)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(100).toFloat()
                setColor(if (isTimedSession) pillBg else dangerBg)
            }
            setPadding(dp(14), dp(6), dp(14), dp(6))
        }
        card.addView(badgeText)

        // App icon container
        val appDrawable = runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
        val iconFrame = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(68), dp(68)).apply {
                topMargin = dp(18)
                bottomMargin = dp(14)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(pillBg)
            }
        }
        if (appDrawable != null) {
            val iconView = ImageView(context).apply {
                setImageDrawable(appDrawable)
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = FrameLayout.LayoutParams(dp(48), dp(48), Gravity.CENTER)
            }
            iconFrame.addView(iconView)
        } else {
            val initialView = TextView(context).apply {
                text = appName.take(1).uppercase()
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(accentColor)
                gravity = Gravity.CENTER
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }
            iconFrame.addView(initialView)
        }
        card.addView(iconFrame)

        // Headline
        val headline = TextView(context).apply {
            text = if (isTimedSession) "$appName is paused" else "App Limit Reached"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(titleColor)
            gravity = Gravity.CENTER
        }
        card.addView(headline)

        // Usage summary subtitle
        val bodyText = TextView(context).apply {
            text = if (isTimedSession) {
                val sessionName = if (isCustomGoal) "your custom goal session" else "a Focus session"
                "You're in $sessionName with ${formatMins(focusRemainingMinutes)} remaining. $appName will unlock when your session ends."
            } else {
                val limitStr = limitMinutes?.let { formatMins(it) } ?: "your daily limit"
                "You've reached your $limitStr daily limit for $appName (${formatMins(usedMinutes)} used today). You cannot open it again until midnight."
            }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            setTextColor(bodyColor)
            gravity = Gravity.CENTER
            setLineSpacing(dp(3).toFloat(), 1f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(10)
            }
        }
        card.addView(bodyText)

        // Usage stat pill
        val statPill = TextView(context).apply {
            text = if (isTimedSession) {
                "${if (isCustomGoal) "Goal" else "Focus"} timer: ${formatMins(focusRemainingMinutes)} left"
            } else {
                val limitStr = limitMinutes?.let { formatMins(it) } ?: "Limit"
                "Today's usage: ${formatMins(usedMinutes)} / $limitStr • Locked until 12:00 AM"
            }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(titleColor)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(pillBg)
            }
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(16)
            }
        }
        card.addView(statPill)

        // Primary CTA: Return to Home
        val homeBtn = TextView(context).apply {
            text = context.getString(R.string.blocked_home_button)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(onAccentColor)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(100).toFloat()
                setColor(accentColor)
            }
            setPadding(dp(20), dp(14), dp(20), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(20)
            }
            setOnClickListener { onGoHome() }
        }
        card.addView(homeBtn)

        // Secondary CTA: Open Mindful
        val mindfulBtn = TextView(context).apply {
            text = context.getString(R.string.blocked_open_button)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(100).toFloat()
                setColor(Color.TRANSPARENT)
                setStroke(dp(1), cardBorder)
            }
            setPadding(dp(20), dp(12), dp(20), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(10)
            }
            setOnClickListener { onOpenMindful() }
        }
        card.addView(mindfulBtn)

        val maxCardWidth = minOf(context.resources.displayMetrics.widthPixels - dp(48), dp(400))
        root.addView(
            card,
            FrameLayout.LayoutParams(
                maxCardWidth,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
        root.requestFocus()
        return root
    }

    private fun formatMins(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()
}
