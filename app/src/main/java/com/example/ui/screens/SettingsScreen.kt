package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.ui.draw.clip
import com.example.BuildConfig
import com.example.R
import com.example.domain.model.AccentPalette
import com.example.domain.model.CelebrationFrequency
import com.example.domain.model.MotionIntensity
import com.example.domain.model.ThemePreference
import com.example.ui.components.LocalMindfulFeedback
import com.example.ui.components.MindfulFeedbackEvent
import com.example.ui.components.MindfulCard
import com.example.ui.components.formatDurationMinutes
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.DuskDarkPrimary
import com.example.ui.theme.LavenderDarkPrimary
import com.example.ui.theme.MindfulTheme
import com.example.ui.viewmodel.ProfileUiState

@Composable
fun SettingsScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectPalette: (AccentPalette) -> Unit,
    onSetMotionIntensity: (MotionIntensity) -> Unit,
    onSetSoundEffects: (Boolean) -> Unit,
    onSetHapticFeedback: (Boolean) -> Unit,
    onSetCelebrationFrequency: (CelebrationFrequency) -> Unit,
    onUpdateGoals: (dailyMinutes: Int, socialMinutes: Int, adaptive: Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onUpdateReminderHour: (Int) -> Unit,
    onToggleHardBlocking: (Boolean) -> Unit,
    onToggleBlockDuringFocus: (Boolean) -> Unit,
    onToggleStrictMode: (Boolean) -> Unit,
    onRequestAccessibilitySetup: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onResetData: () -> Unit
) {
    val context = LocalContext.current
    val feedback = LocalMindfulFeedback.current
    var showAppearanceDialog by remember { mutableStateOf(false) }
    var showGoalsDialog by remember { mutableStateOf(false) }
    var showReminderHourDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    val effectiveNotificationsEnabled = state.settings.notificationsEnabled && hasNotificationPermission

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleNotifications(granted)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            item {
                val modeText = when (state.settings.themePreference) {
                    ThemePreference.DARK -> "Dark"
                    ThemePreference.LIGHT -> "Light"
                    ThemePreference.SYSTEM -> "System"
                }
                SettingsRowCard(
                    icon = Icons.Rounded.DarkMode,
                    title = "Appearance",
                    subtitle = "$modeText • ${state.settings.accentPalette.displayName}",
                    testTag = "settings_appearance_card",
                    onClick = { showAppearanceDialog = true }
                )
            }

            item {
                MindfulCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_motion_feedback"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Motion & feedback",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Choose how Mindful responds to your actions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MindfulTheme.colors.mutedText
                                )
                            }
                        }
                        Text("Motion intensity", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MotionIntensity.entries.forEach { intensity ->
                                val selected = state.settings.motionIntensity == intensity
                                Surface(
                                    onClick = {
                                        feedback?.perform(MindfulFeedbackEvent.TOGGLE)
                                        onSetMotionIntensity(intensity)
                                    },
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.weight(1f)
                                        .testTag("motion_${intensity.name.lowercase()}")
                                ) {
                                    Text(
                                        intensity.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                        FeedbackSwitchRow(
                            title = "Sound effects",
                            subtitle = "Short, quiet interaction and reward tones.",
                            checked = state.settings.soundEffectsEnabled,
                            testTag = "settings_sound_effects",
                            onChange = {
                                onSetSoundEffects(it)
                                if (it) feedback?.perform(MindfulFeedbackEvent.TAP)
                            }
                        )
                        FeedbackSwitchRow(
                            title = "Haptic feedback",
                            subtitle = "Uses Android's system haptic setting.",
                            checked = state.settings.hapticFeedbackEnabled,
                            testTag = "settings_haptic_feedback",
                            onChange = {
                                if (it) feedback?.perform(MindfulFeedbackEvent.TOGGLE)
                                onSetHapticFeedback(it)
                            }
                        )
                        Text("Celebration frequency", style = MaterialTheme.typography.labelLarge)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            CelebrationFrequency.entries.forEach { frequency ->
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable {
                                            feedback?.perform(MindfulFeedbackEvent.TOGGLE)
                                            onSetCelebrationFrequency(frequency)
                                        }
                                        .padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = state.settings.celebrationFrequency == frequency,
                                        onClick = {
                                            feedback?.perform(MindfulFeedbackEvent.TOGGLE)
                                            onSetCelebrationFrequency(frequency)
                                        }
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(frequency.label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            item {
                SettingsRowCard(
                    icon = Icons.Rounded.TrackChanges,
                    title = "Goals",
                    subtitle = "${if (state.settings.adaptiveGoalsEnabled) "Adaptive" else "Daily"} goal ${formatDurationMinutes(state.settings.dailyGoalMinutes)} • Leisure limit ${formatDurationMinutes(state.settings.socialLimitMinutes)}",
                    testTag = "settings_goals_card",
                    onClick = { showGoalsDialog = true }
                )
            }

            item {
                val reminderFormatted = formatHourLabel(state.settings.reminderHour)
                MindfulCard(
                    onClick = if (effectiveNotificationsEnabled) {
                        { showReminderHourDialog = true }
                    } else null,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_notifications_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Notifications",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    effectiveNotificationsEnabled ->
                                        "Daily check-in at $reminderFormatted & soft limit alerts (tap to change time)"
                                    state.settings.notificationsEnabled && !hasNotificationPermission ->
                                        "Notification permission revoked in Settings — toggle to re-enable"
                                    else ->
                                        "Daily balance & app-limit reminders are off"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MindfulTheme.colors.mutedText
                            )
                        }
                        Switch(
                            checked = effectiveNotificationsEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleNotifications(enable)
                                }
                            },
                            modifier = Modifier.testTag("settings_notifications_switch")
                        )
                    }
                }
            }

            item {
                val hardBlockActive = state.settings.hardBlockingEnabled && state.isAccessibilityEnabled
                MindfulCard(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_hard_blocking_card")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "App Blocker (Hard Limits)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        hardBlockActive ->
                                            "Active via Accessibility — locks apps once daily limit is reached"
                                        state.settings.hardBlockingEnabled && !state.isAccessibilityEnabled ->
                                            "Accessibility service off — tap below to enable in Settings"
                                        state.isAccessibilityEnabled ->
                                            "Accessibility granted — toggle on to hard-block apps"
                                        else ->
                                            "Requires Accessibility Service to pause blocked apps"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MindfulTheme.colors.mutedText
                                )
                            }
                            Switch(
                                checked = hardBlockActive,
                                onCheckedChange = { enable ->
                                    if (enable && !state.isAccessibilityEnabled) {
                                        onRequestAccessibilitySetup()
                                    } else {
                                        onToggleHardBlocking(enable)
                                    }
                                },
                                modifier = Modifier.testTag("settings_hard_blocking_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MindfulTheme.colors.cardBorder)
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Block distracting apps during Focus",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Automatically pause distracting apps while timer runs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MindfulTheme.colors.mutedText
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = state.settings.blockDistractingDuringFocus,
                                onCheckedChange = { enable ->
                                    if (enable && !state.isAccessibilityEnabled) {
                                        onRequestAccessibilitySetup()
                                    }
                                    onToggleBlockDuringFocus(enable)
                                },
                                modifier = Modifier.testTag("settings_focus_blocking_switch")
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Strict Mode",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Hide the 5-minute snooze during Focus sessions (daily limits stay locked)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MindfulTheme.colors.mutedText
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = state.settings.strictBlockMode,
                                onCheckedChange = onToggleStrictMode,
                                modifier = Modifier.testTag("settings_strict_mode_switch")
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onRequestAccessibilitySetup() }
                                .padding(vertical = 6.dp)
                                .testTag("settings_accessibility_service_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (state.isAccessibilityEnabled) {
                                    "Manage Accessibility Service"
                                } else {
                                    "Grant Accessibility Access"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open Accessibility Settings",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            item {
                SettingsRowCard(
                    icon = Icons.Rounded.Shield,
                    title = "Usage Access",
                    subtitle = if (state.hasUsagePermission) {
                        "Granted — automatic screen-time tracking active"
                    } else {
                        "Not granted — tap to open Android Settings"
                    },
                    trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                    testTag = "settings_usage_access_card",
                    onClick = onOpenUsageAccess
                )
            }

            item {
                SettingsRowCard(
                    icon = Icons.Rounded.Lock,
                    title = "Data & Privacy",
                    subtitle = "All usage history stays 100% private on this device",
                    testTag = "settings_privacy_card",
                    onClick = { showPrivacyDialog = true }
                )
            }

            item {
                SettingsRowCard(
                    icon = Icons.Rounded.Info,
                    title = "About",
                    subtitle = "Mindful v${BuildConfig.VERSION_NAME} • Offline-first digital wellbeing",
                    testTag = "settings_about_card",
                    onClick = { showAboutDialog = true }
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showAppearanceDialog) {
        AlertDialog(
            onDismissRequest = { showAppearanceDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Appearance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Theme Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = MindfulTheme.colors.mutedText
                    )
                    ThemePreference.entries.forEach { option ->
                        val label = when (option) {
                            ThemePreference.DARK -> "Dark"
                            ThemePreference.LIGHT -> "Light"
                            ThemePreference.SYSTEM -> "Match System"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectTheme(option) }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = state.settings.themePreference == option,
                                onClick = { onSelectTheme(option) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Color Palette",
                        style = MaterialTheme.typography.labelLarge,
                        color = MindfulTheme.colors.mutedText
                    )
                    AccentPalette.entries.forEach { palette ->
                        val swatch = when (palette) {
                            AccentPalette.TWILIGHT_LAVENDER -> LavenderDarkPrimary
                            AccentPalette.NORDIC_SAGE -> DarkPrimary
                            AccentPalette.DUSK -> DuskDarkPrimary
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectPalette(palette) }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = state.settings.accentPalette == palette,
                                onClick = { onSelectPalette(palette) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(palette.displayName, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppearanceDialog = false }) { Text("Done") }
            }
        )
    }

    if (showGoalsDialog) {
        var dailySlider by remember { mutableFloatStateOf(state.settings.dailyGoalMinutes.toFloat()) }
        var socialSlider by remember { mutableFloatStateOf(state.settings.socialLimitMinutes.toFloat()) }
        var adaptiveGoalsEnabled by remember { mutableStateOf(state.settings.adaptiveGoalsEnabled) }
        AlertDialog(
            onDismissRequest = { showGoalsDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Screen Time Goals") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val dailyMins = (dailySlider.toInt() / 15) * 15
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Daily Screen Time Goal", style = MaterialTheme.typography.labelLarge)
                        Text(
                            formatDurationMinutes(dailyMins),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = dailySlider,
                        onValueChange = { dailySlider = it },
                        valueRange = 60f..480f,
                        steps = 27,
                        enabled = !adaptiveGoalsEnabled
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Adapt this goal weekly", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "Use your recent screen time and make gentle 15-minute adjustments.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MindfulTheme.colors.mutedText
                            )
                        }
                        Switch(
                            checked = adaptiveGoalsEnabled,
                            onCheckedChange = { adaptiveGoalsEnabled = it },
                            modifier = Modifier.testTag("settings_adaptive_goals_switch")
                        )
                    }

                    val socialMins = (socialSlider.toInt() / 15) * 15
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Leisure / Social Limit", style = MaterialTheme.typography.labelLarge)
                        Text(
                            formatDurationMinutes(socialMins),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = socialSlider,
                        onValueChange = { socialSlider = it },
                        valueRange = 15f..240f,
                        steps = 14
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateGoals(
                            (dailySlider.toInt() / 15) * 15,
                            (socialSlider.toInt() / 15) * 15,
                            adaptiveGoalsEnabled
                        )
                        showGoalsDialog = false
                    },
                    modifier = Modifier.testTag("settings_goals_save_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showGoalsDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Data & Privacy") },
            text = {
                Text(
                    text = "Mindful operates 100% offline-first. Your screen-time history, focus sessions, and app limits are stored exclusively in local device storage and never leave your phone.\n\nYou can reset all local Mindful progress at any time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindfulTheme.colors.mutedText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetData()
                        showPrivacyDialog = false
                    }
                ) { Text("Reset Local Data", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Keep Data") }
            }
        )
    }

    if (showReminderHourDialog) {
        var hourSlider by remember { mutableFloatStateOf(state.settings.reminderHour.toFloat()) }
        AlertDialog(
            onDismissRequest = { showReminderHourDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Daily Check-In Time") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val chosenHour = hourSlider.toInt().coerceIn(7, 22)
                    Text(
                        text = "Mindful will send at most one gentle summary reminder after ${formatHourLabel(chosenHour)}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindfulTheme.colors.mutedText
                    )
                    Text(
                        text = formatHourLabel(chosenHour),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Slider(
                        value = hourSlider,
                        onValueChange = { hourSlider = it },
                        valueRange = 7f..22f,
                        steps = 14
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateReminderHour(hourSlider.toInt().coerceIn(7, 22))
                        showReminderHourDialog = false
                    },
                    modifier = Modifier.testTag("settings_reminder_save_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showReminderHourDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("About Mindful") },
            text = {
                Text(
                    text = "Mindful v${BuildConfig.VERSION_NAME} combines automatic Android UsageStatsManager analytics, mindful focus sessions, soft app limits, and calm digital wellbeing tools — 100% offline-first.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindfulTheme.colors.mutedText
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun FeedbackSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MindfulTheme.colors.mutedText
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun formatHourLabel(hour24: Int): String {
    val h = hour24.coerceIn(0, 23)
    val amPm = if (h < 12) "AM" else "PM"
    val h12 = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return "$h12:00 $amPm"
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingIcon: ImageVector = Icons.Rounded.ChevronRight,
    testTag: String,
    onClick: () -> Unit
) {
    MindfulCard(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MindfulTheme.colors.mutedText
                )
            }
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = MindfulTheme.colors.subtleText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
