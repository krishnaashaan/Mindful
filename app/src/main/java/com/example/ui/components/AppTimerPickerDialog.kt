package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.AppCategory
import com.example.domain.model.AppUsageItem
import com.example.ui.theme.MindfulTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Digital Wellbeing–inspired "Set app timer" modal with dual snapping scroll wheels (hours &
 * 5-minute steps), crisp center selection divider bars, smooth spring wheel animation, haptic
 * tick feedback, and optional habit classification chips.
 */
@Composable
fun AppTimerPickerDialog(
    app: AppUsageItem,
    isHardBlockingActive: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (AppCategory, Int?) -> Unit
) {
    val hourOptions = remember { (0..12).toList() }
    val minuteOptions = remember { (0..55 step 5).toList() }

    val initialMinutes = (app.dailyLimitMinutes ?: 30).coerceIn(0, 12 * 60 + 55)
    val initialHourIndex = (initialMinutes / 60).coerceIn(0, hourOptions.lastIndex)
    val initialMinIndex = ((initialMinutes % 60) / 5).coerceIn(0, minuteOptions.lastIndex)

    var selectedHourIndex by remember(app.packageName) { mutableIntStateOf(initialHourIndex) }
    var selectedMinIndex by remember(app.packageName) { mutableIntStateOf(initialMinIndex) }
    var selectedCategory by remember(app.packageName) { mutableStateOf(app.category) }
    var entered by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { entered = true }

    val dialogScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "timerDialogScale"
    )
    val dialogAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "timerDialogAlpha"
    )

    val totalSelectedMinutes = hourOptions[selectedHourIndex] * 60 + minuteOptions[selectedMinIndex]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MindfulTheme.colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    scaleX = dialogScale
                    scaleY = dialogScale
                    alpha = dialogAlpha
                }
                .testTag("set_app_timer_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                // Header: Title + App Icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Set app timer",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    AppIconAvatar(
                        packageName = app.packageName,
                        appName = app.appName,
                        category = selectedCategory,
                        size = 36.dp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "This app timer for ${app.appName} will reset at midnight",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindfulTheme.colors.mutedText
                )

                if (app.totalTimeMillis > 0L || isHardBlockingActive) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (app.totalTimeMillis > 0L) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "Used ${formatDurationMillis(app.totalTimeMillis)} today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (isHardBlockingActive) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Hard limit",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Dual Vertical Snapping Scroll Wheels (Hours | Minutes)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimerWheelColumn(
                        items = hourOptions.map { "$it hr" },
                        selectedIndex = selectedHourIndex,
                        onSelectedIndexChanged = { selectedHourIndex = it },
                        testTag = "timer_wheel_hours",
                        modifier = Modifier.width(106.dp)
                    )
                    TimerWheelColumn(
                        items = minuteOptions.map { "$it min" },
                        selectedIndex = selectedMinIndex,
                        onSelectedIndexChanged = { selectedMinIndex = it },
                        testTag = "timer_wheel_minutes",
                        modifier = Modifier.width(106.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Live animated summary pill
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = totalSelectedMinutes,
                        transitionSpec = {
                            (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith fadeOut()
                        },
                        label = "selectedTimerSummary"
                    ) { mins ->
                        Surface(
                            shape = CircleShape,
                            color = if (mins > 0) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HourglassBottom,
                                    contentDescription = null,
                                    tint = if (mins > 0) MaterialTheme.colorScheme.primary else MindfulTheme.colors.mutedText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (mins > 0) {
                                        "Daily timer: ${formatDurationMinutes(mins)}"
                                    } else {
                                        "No daily limit"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (mins > 0) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MindfulTheme.colors.mutedText
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Compact Habit Classification Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        Surface(
                            onClick = { selectedCategory = cat },
                            shape = CircleShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                } else {
                                    Color.Transparent
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = cat.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MindfulTheme.colors.mutedText
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Footer Actions: Delete timer (if set) | Cancel | OK
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (app.dailyLimitMinutes != null) {
                        TextButton(
                            onClick = { onSave(selectedCategory, null) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("app_limit_remove_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove timer",
                                tint = MindfulTheme.colors.distractingWarm,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Remove",
                                style = MaterialTheme.typography.labelLarge,
                                color = MindfulTheme.colors.distractingWarm
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("app_limit_cancel_button")
                        ) {
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        TextButton(
                            onClick = {
                                onSave(selectedCategory, totalSelectedMinutes.takeIf { it > 0 })
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("app_limit_save_button")
                        ) {
                            Text(
                                text = "OK",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerWheelColumn(
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChanged: (Int) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val itemHeight = 52.dp
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex.coerceIn(0, items.lastIndex))
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val surfaceColor = MaterialTheme.colorScheme.surface

    val centeredIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2) - viewportCenter)
            }?.index ?: listState.firstVisibleItemIndex
        }
    }

    LaunchedEffect(centeredIndex) {
        if (centeredIndex in items.indices && centeredIndex != selectedIndex) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectedIndexChanged(centeredIndex)
        }
    }

    Box(
        modifier = modifier
            .height(itemHeight * 3)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(vertical = itemHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(items) { idx, label ->
                val isSelected = idx == centeredIndex
                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1.06f else 0.88f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "wheelItemScale"
                )
                val alpha by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0.44f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "wheelItemAlpha"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            coroutineScope.launch {
                                listState.animateScrollToItem(idx)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                        }
                    )
                }
            }
        }

        // Top & bottom subtle surface fade for wheel depth
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(surfaceColor.copy(alpha = 0.85f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, surfaceColor.copy(alpha = 0.85f))
                    )
                )
        )

        // Crisp top & bottom center selection divider bars matching Android Digital Wellbeing
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            HorizontalDivider(
                thickness = 1.5.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.48f)
            )
            HorizontalDivider(
                thickness = 1.5.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.48f)
            )
        }
    }
}
