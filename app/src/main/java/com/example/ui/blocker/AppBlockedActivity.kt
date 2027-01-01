package com.example.ui.blocker

import android.content.Context
import android.content.Intent
import android.animation.ValueAnimator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.data.blocker.AccessibilityBlockerHelper
import com.example.data.blocker.BlockReason
import com.example.data.local.MindfulPreferences
import com.example.data.local.UserSettings
import com.example.domain.model.AccentPalette
import com.example.domain.model.AppCategory
import com.example.domain.model.ThemePreference
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.MindfulCard
import com.example.ui.components.LocalMindfulFeedback
import com.example.ui.components.LocalMotionEnabled
import com.example.ui.components.LocalMotionIntensity
import com.example.ui.components.MindfulFeedbackEvent
import com.example.ui.components.MindfulFeedbackProvider
import com.example.ui.components.ScandinavianForestLandscape
import com.example.ui.components.formatDurationMinutes
import com.example.ui.theme.MindfulTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Calm Scandinavian full-screen shield shown by [com.example.data.blocker.MindfulAccessibilityService]
 * whenever a blocked app is opened after reaching its daily limit or during an active Focus session.
 */
@AndroidEntryPoint
class AppBlockedActivity : ComponentActivity() {

    @Inject lateinit var preferences: MindfulPreferences
    @Inject lateinit var blockerHelper: AccessibilityBlockerHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        renderShield(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        renderShield(intent)
    }

    private fun renderShield(shieldIntent: Intent) {
        val blockedPkg = shieldIntent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        val appName = shieldIntent.getStringExtra(EXTRA_APP_NAME).orEmpty().ifBlank { "This app" }
        val reason = runCatching {
            BlockReason.valueOf(
                shieldIntent.getStringExtra(EXTRA_REASON) ?: BlockReason.DAILY_LIMIT_REACHED.name
            )
        }.getOrDefault(BlockReason.DAILY_LIMIT_REACHED)
        val usedMinutes = shieldIntent.getIntExtra(EXTRA_USED_MINUTES, 0)
        val limitMinutes = shieldIntent.getIntExtra(EXTRA_LIMIT_MINUTES, -1).takeIf { it > 0 }
        val focusRemainingMinutes = shieldIntent.getIntExtra(EXTRA_FOCUS_REMAINING_MINUTES, 0)
        val strictMode = shieldIntent.getBooleanExtra(EXTRA_STRICT_MODE, false)

        setContent {
            val settings by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = null)
            val darkTheme = when (settings?.themePreference ?: ThemePreference.DARK) {
                ThemePreference.DARK -> true
                ThemePreference.LIGHT -> false
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
            }
            val palette = settings?.accentPalette ?: AccentPalette.TWILIGHT_LAVENDER

            MindfulTheme(darkTheme = darkTheme, accentPalette = palette) {
                MindfulFeedbackProvider(
                    settings ?: UserSettings(hapticFeedbackEnabled = false)
                ) {
                val feedback = LocalMindfulFeedback.current
                BackHandler { navigateHomeAndFinish() }

                AppBlockedShieldScreen(
                    packageName = blockedPkg,
                    appName = appName,
                    reason = reason,
                    usedMinutes = usedMinutes,
                    limitMinutes = limitMinutes,
                    focusRemainingMinutes = focusRemainingMinutes,
                    strictMode = strictMode,
                    onGoHome = { navigateHomeAndFinish() },
                    onOpenMindful = {
                        val intent = Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        }
                        runCatching { startActivity(intent) }
                        finish()
                    },
                    onSnoozeFiveMinutes = {
                        feedback?.perform(MindfulFeedbackEvent.APP_UNLOCK)
                        blockerHelper.grantTemporarySnooze(blockedPkg, AccessibilityBlockerHelper.DEFAULT_SNOOZE_MINUTES)
                        val launchIntent = packageManager.getLaunchIntentForPackage(blockedPkg)?.apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        if (launchIntent != null) {
                            runCatching { startActivity(launchIntent) }
                        }
                        finish()
                    }
                )
                }
            }
        }
    }

    private fun navigateHomeAndFinish() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(homeIntent) }
        finish()
    }

    companion object {
        private const val EXTRA_PACKAGE_NAME = "extra_package_name"
        private const val EXTRA_APP_NAME = "extra_app_name"
        private const val EXTRA_REASON = "extra_reason"
        private const val EXTRA_USED_MINUTES = "extra_used_minutes"
        private const val EXTRA_LIMIT_MINUTES = "extra_limit_minutes"
        private const val EXTRA_FOCUS_REMAINING_MINUTES = "extra_focus_remaining_minutes"
        private const val EXTRA_STRICT_MODE = "extra_strict_mode"

        fun createIntent(
            context: Context,
            packageName: String,
            appName: String,
            reason: BlockReason,
            usedMinutes: Int,
            limitMinutes: Int?,
            focusRemainingMinutes: Int,
            strictMode: Boolean
        ): Intent {
            return Intent(context, AppBlockedActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                putExtra(EXTRA_PACKAGE_NAME, packageName)
                putExtra(EXTRA_APP_NAME, appName)
                putExtra(EXTRA_REASON, reason.name)
                putExtra(EXTRA_USED_MINUTES, usedMinutes)
                putExtra(EXTRA_LIMIT_MINUTES, limitMinutes ?: -1)
                putExtra(EXTRA_FOCUS_REMAINING_MINUTES, focusRemainingMinutes)
                putExtra(EXTRA_STRICT_MODE, strictMode)
            }
        }
    }
}

@Composable
private fun AppBlockedShieldScreen(
    packageName: String,
    appName: String,
    reason: BlockReason,
    usedMinutes: Int,
    limitMinutes: Int?,
    focusRemainingMinutes: Int,
    strictMode: Boolean,
    onGoHome: () -> Unit,
    onOpenMindful: () -> Unit,
    onSnoozeFiveMinutes: () -> Unit
) {
    val feedback = LocalMindfulFeedback.current
    val motionEnabled = LocalMotionEnabled.current && ValueAnimator.areAnimatorsEnabled()
    val motionIntensity = LocalMotionIntensity.current
    val lockScale = androidx.compose.runtime.remember { Animatable(0.94f) }
    LaunchedEffect(packageName, reason) {
        feedback?.perform(MindfulFeedbackEvent.APP_LOCK)
        if (motionEnabled) {
            lockScale.animateTo(
                1f,
                spring(
                    dampingRatio = 0.88f,
                    stiffness = 520f / motionIntensity.scale.coerceAtLeast(0.5f)
                )
            )
        } else {
            lockScale.snapTo(1f)
        }
    }
    val isFocusBlock = reason != BlockReason.DAILY_LIMIT_REACHED
    val isCustomGoalBlock = reason == BlockReason.CUSTOM_GOAL_ACTIVE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
    ) {
        ScandinavianForestLandscape(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.BottomCenter),
            showSun = false,
            bottomFadeColor = MaterialTheme.colorScheme.background,
            alpha = 0.28f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Soft radial glow badge with app icon + lock overlay
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .graphicsLayer {
                        scaleX = lockScale.value
                        scaleY = lockScale.value
                    }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (packageName.isNotBlank()) {
                    AppIconAvatar(
                        packageName = packageName,
                        appName = appName,
                        category = AppCategory.DISTRACTING,
                        size = 72.dp
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFocusBlock) Icons.Rounded.SelfImprovement else Icons.Rounded.Block,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.background),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                        .size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Blocked",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = when {
                    isCustomGoalBlock -> "Custom Goal Session"
                    isFocusBlock -> "Focus Session Active"
                    else -> "Hard Limit Locked"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isFocusBlock) "$appName is paused" else "App Limit Reached",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isFocusBlock) {
                    val session = if (isCustomGoalBlock) "custom goal session" else "Mindful focus session"
                    "You're in the middle of your $session with ${formatDurationMinutes(focusRemainingMinutes)} remaining. Stay with what matters."
                } else {
                    val limitText = limitMinutes?.let { formatDurationMinutes(it) } ?: "your daily limit"
                    "You've used $appName for ${formatDurationMinutes(usedMinutes)} today (limit $limitText). $appName cannot be reopened until midnight."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MindfulTheme.colors.mutedText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            MindfulCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (isFocusBlock) Icons.Rounded.Timer else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                !isFocusBlock -> "Daily Hard Limit"
                                isCustomGoalBlock -> "Custom Goal Protection"
                                strictMode -> "Strict Mode Enabled"
                                else -> "Focus Protection"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                !isFocusBlock ->
                                    "Locked until 12:00 AM so you stay in control of your time."
                                isCustomGoalBlock ->
                                    "This app is paused until your custom goal timer finishes."
                                strictMode ->
                                    "Unlocks automatically when your focus timer finishes."
                                else ->
                                    "Take a slow breath before deciding if you really need this app right now."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MindfulTheme.colors.mutedText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onGoHome,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("block_shield_home_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Return to Home",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onOpenMindful,
                shape = CircleShape,
                border = BorderStroke(1.dp, MindfulTheme.colors.cardBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onBackground),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("block_shield_mindful_button")
            ) {
                Text(
                    text = "Open Mindful",
                    style = MaterialTheme.typography.titleSmall
                )
            }

            // Daily hard limits are strictly locked until midnight; snooze applies only to Focus sessions when Strict Mode is off.
            if (isFocusBlock && !strictMode && !isCustomGoalBlock) {
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = onSnoozeFiveMinutes,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("block_shield_snooze_button")
                ) {
                    Text(
                        text = "Allow 5 more minutes",
                        style = MaterialTheme.typography.labelLarge,
                        color = MindfulTheme.colors.mutedText
                    )
                }
            }
        }
    }
}
