package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.FocusPreset
import com.example.domain.model.FocusSessionType
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.LocalMindfulFeedback
import com.example.ui.components.MindfulFeedbackEvent
import com.example.ui.components.OrganicFocusShape
import com.example.ui.components.ScandinavianForestLandscape
import com.example.ui.components.XpPillBadge
import com.example.ui.theme.MindfulTheme
import com.example.ui.viewmodel.FocusTimerState

@Composable
fun FocusScreen(
    state: FocusTimerState,
    showBackButton: Boolean = false,
    isFocusShieldActive: Boolean = false,
    onRequestEnableFocusShield: () -> Unit = {},
    onBack: () -> Unit = {},
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onFinishEarly: () -> Unit,
    onSelectPreset: (FocusPreset) -> Unit,
    onSetCustomMinutes: (Int) -> Unit,
    onSelectSessionType: (FocusSessionType) -> Unit,
    onToggleAmbientMode: () -> Unit,
    onDismissCompletion: () -> Unit
) {
    var showTypeMenu by remember { mutableStateOf(false) }
    var showCustomTimeDialog by remember { mutableStateOf(false) }
    val feedback = LocalMindfulFeedback.current
    var previousCompletionXp by remember { mutableStateOf(state.lastCompletedXp) }
    LaunchedEffect(state.lastCompletedXp) {
        if (state.lastCompletedXp != null && previousCompletionXp == null) {
            feedback?.perform(MindfulFeedbackEvent.XP_REWARD)
            feedback?.perform(MindfulFeedbackEvent.APP_UNLOCK)
        }
        previousCompletionXp = state.lastCompletedXp
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Subtle Scandinavian pine-forest atmosphere behind the Focus ring
        ScandinavianForestLandscape(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.Center),
            showSun = false,
            bottomFadeColor = MaterialTheme.colorScheme.background,
            alpha = if (state.ambientCalmMode) 0.48f else 0.18f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("focus_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = if (state.isRunning) "Focus in progress" else stringResource(R.string.focus_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Text(
                text = if (state.isRunning) "Stay with one task. Your session is being saved automatically."
                else "Choose a duration, then start when you are ready.",
                style = MaterialTheme.typography.bodyMedium,
                color = MindfulTheme.colors.mutedText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Organic contour is the session's breathing companion; it rests while paused.
            Box(contentAlignment = Alignment.Center) {
                OrganicFocusShape(
                    progress = state.progress,
                    isBreathing = state.isRunning,
                    isCompleted = state.lastCompletedXp != null,
                    primary = MaterialTheme.colorScheme.primary,
                    secondary = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(292.dp)
                )
                AnimatedCircularProgressRing(
                    progress = if (state.isRunning || state.progress > 0f) state.progress else 1f,
                    modifier = Modifier.size(260.dp),
                    strokeWidth = 11.dp,
                    progressColor = MaterialTheme.colorScheme.primary,
                    secondaryAccentColor = MaterialTheme.colorScheme.secondary,
                    wavyWhenActive = state.isRunning
                ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (state.isRunning) "TIME REMAINING" else "READY TO FOCUS",
                        style = MaterialTheme.typography.labelLarge,
                        color = MindfulTheme.colors.mutedText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    AnimatedContent(
                        targetState = state.formattedTime,
                        transitionSpec = {
                            fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                        },
                        label = "focus_countdown"
                    ) { formattedTime ->
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("focus_timer_text")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Box {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, MindfulTheme.colors.cardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .testTag("focus_session_type_picker")
                                .clickable(enabled = !state.isRunning) { showTypeMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = state.sessionType.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Choose focus mode",
                                    tint = if (state.isRunning) MindfulTheme.colors.subtleText else MindfulTheme.colors.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showTypeMenu,
                            onDismissRequest = { showTypeMenu = false }
                        ) {
                            FocusSessionType.entries.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type.label) },
                                    onClick = {
                                        onSelectSessionType(type)
                                        showTypeMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Timer Controls: Reset | Play/Pause | Calm Atmosphere Toggle
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        feedback?.perform(MindfulFeedbackEvent.TOGGLE)
                        onReset()
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MindfulTheme.colors.cardBorder),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("focus_reset_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset timer",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                val playCorner by androidx.compose.animation.core.animateDpAsState(
                    targetValue = if (state.isRunning) 22.dp else 38.dp,
                    animationSpec = com.example.ui.theme.MindfulMotion.expressiveSpring(),
                    label = "play_morph"
                )
                Surface(
                    onClick = {
                        feedback?.perform(MindfulFeedbackEvent.TOGGLE)
                        onToggleStartPause()
                    },
                    shape = RoundedCornerShape(playCorner),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(76.dp)
                        .testTag("focus_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.isRunning) "Pause focus session" else "Start focus session",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Surface(
                    onClick = onToggleAmbientMode,
                    shape = CircleShape,
                    color = if (state.ambientCalmMode) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(1.dp, MindfulTheme.colors.cardBorder),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("focus_ambient_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (state.ambientCalmMode) Icons.Rounded.Landscape else Icons.Outlined.Landscape,
                            contentDescription = "Toggle calm backdrop",
                            tint = if (state.ambientCalmMode) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MindfulTheme.colors.mutedText
                            }
                        )
                    }
                }
            }

            // Optional Finish & Log button once user has focused for at least a few seconds
            if (state.remainingSeconds < state.totalSeconds && state.remainingSeconds > 0) {
                Spacer(modifier = Modifier.height(14.dp))
                TextButton(
                    onClick = onFinishEarly,
                    modifier = Modifier.testTag("focus_complete_early_button")
                ) {
                    Text(
                        text = "End session and log progress",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Session length",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (state.isRunning) "Pause your session to change this" else "Pick a focus block that fits your day",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindfulTheme.colors.mutedText
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Timer, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FocusPreset.entries.forEach { preset ->
                    val selected = state.preset == preset
                    val subtitle = if (preset == FocusPreset.CUSTOM) {
                        "${state.customMinutes} min"
                    } else {
                        preset.subtitle
                    }
                    Surface(
                        onClick = {
                            if (state.isRunning) return@Surface
                            if (preset == FocusPreset.CUSTOM) {
                                showCustomTimeDialog = true
                            } else {
                                onSelectPreset(preset)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("focus_preset_${preset.name.lowercase()}"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = if (state.isRunning) 0.55f else 1f)
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MindfulTheme.colors.cardBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MindfulTheme.colors.mutedText
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Focus Shield Hard-Blocking status chip
            Surface(
                onClick = if (!isFocusShieldActive) onRequestEnableFocusShield else ({}),
                enabled = !isFocusShieldActive,
                shape = RoundedCornerShape(18.dp),
                color = if (isFocusShieldActive) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isFocusShieldActive) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    } else {
                        MindfulTheme.colors.cardBorder
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("focus_shield_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isFocusShieldActive) Icons.Rounded.Block else Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFocusShieldActive) {
                                "Focus Shield Active"
                            } else {
                                "Hard-Block Distracting Apps"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isFocusShieldActive) {
                                "Distracting apps are automatically paused while your focus timer runs."
                            } else {
                                "Enable Accessibility access to pause distracting apps during Focus."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MindfulTheme.colors.mutedText
                        )
                    }
                    if (!isFocusShieldActive) {
                        Text(
                            text = "Enable",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showCustomTimeDialog) {
        var sliderMins by remember { mutableFloatStateOf(state.customMinutes.toFloat()) }
        AlertDialog(
            onDismissRequest = { showCustomTimeDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Custom Focus Duration") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${sliderMins.toInt()} minutes",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Slider(
                        value = sliderMins,
                        onValueChange = { sliderMins = it },
                        valueRange = 5f..120f,
                        steps = 22
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSetCustomMinutes(sliderMins.toInt())
                        showCustomTimeDialog = false
                    }
                ) { Text("Set Duration") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTimeDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (state.lastCompletedXp != null && state.lastCompletedMinutes != null) {
        AlertDialog(
            onDismissRequest = onDismissCompletion,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = { Text("Focus Session Complete") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "You stayed present for ${state.lastCompletedMinutes} minutes of ${state.sessionType.label}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MindfulTheme.colors.mutedText
                    )
                    XpPillBadge(xpAmount = state.lastCompletedXp)
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissCompletion) { Text("Continue") }
            }
        )
    }
}
