package com.example.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.View
import android.animation.ValueAnimator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.UserSettings
import com.example.domain.model.CelebrationFrequency
import com.example.domain.model.MotionIntensity

enum class MindfulFeedbackEvent {
    TAP,
    TOGGLE,
    GOAL_COMPLETE,
    XP_REWARD,
    STREAK_MILESTONE,
    ACHIEVEMENT_UNLOCK,
    LEVEL_UP,
    APP_LOCK,
    APP_UNLOCK,
    MISSED_GOAL
}

class MindfulFeedbackController internal constructor(
    private val view: View,
    settings: UserSettings
) : AutoCloseable {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var hapticsEnabled = settings.hapticFeedbackEnabled
    private var soundsEnabled = settings.soundEffectsEnabled
    private var celebrationFrequency = settings.celebrationFrequency
    private var audioTrack: AudioTrack? = null
    private var isForeground = false

    fun setForeground(foreground: Boolean) {
        isForeground = foreground
        if (!foreground) releaseAudio()
    }

    fun update(settings: UserSettings) {
        hapticsEnabled = settings.hapticFeedbackEnabled
        celebrationFrequency = settings.celebrationFrequency
        if (soundsEnabled != settings.soundEffectsEnabled) {
            soundsEnabled = settings.soundEffectsEnabled
            if (!soundsEnabled) releaseAudio()
        }
    }

    fun perform(event: MindfulFeedbackEvent) {
        if (!isForeground) return
        if (hapticsEnabled && shouldPerformHaptic(event)) {
            val constant = when (event) {
                MindfulFeedbackEvent.TAP -> HapticFeedbackConstants.VIRTUAL_KEY
                MindfulFeedbackEvent.TOGGLE -> HapticFeedbackConstants.CONTEXT_CLICK
                MindfulFeedbackEvent.GOAL_COMPLETE,
                MindfulFeedbackEvent.XP_REWARD,
                MindfulFeedbackEvent.STREAK_MILESTONE -> HapticFeedbackConstants.CONFIRM
                MindfulFeedbackEvent.ACHIEVEMENT_UNLOCK,
                MindfulFeedbackEvent.LEVEL_UP -> HapticFeedbackConstants.LONG_PRESS
                MindfulFeedbackEvent.APP_LOCK -> HapticFeedbackConstants.GESTURE_START
                MindfulFeedbackEvent.APP_UNLOCK -> HapticFeedbackConstants.GESTURE_END
                MindfulFeedbackEvent.MISSED_GOAL -> HapticFeedbackConstants.REJECT
            }
            view.performHapticFeedback(constant)
        }
        if (!soundsEnabled || !shouldPlaySound(event)) return

        val notes = when (event) {
            MindfulFeedbackEvent.TAP -> intArrayOf(660)
            MindfulFeedbackEvent.TOGGLE -> intArrayOf(540)
            MindfulFeedbackEvent.GOAL_COMPLETE -> intArrayOf(660, 880)
            MindfulFeedbackEvent.XP_REWARD -> intArrayOf(587, 740)
            MindfulFeedbackEvent.STREAK_MILESTONE -> intArrayOf(494, 659, 784)
            MindfulFeedbackEvent.ACHIEVEMENT_UNLOCK -> intArrayOf(587, 740, 988)
            MindfulFeedbackEvent.LEVEL_UP -> intArrayOf(523, 659, 784, 1_047)
            MindfulFeedbackEvent.APP_LOCK -> intArrayOf(440, 349)
            MindfulFeedbackEvent.APP_UNLOCK -> intArrayOf(440, 587)
            MindfulFeedbackEvent.MISSED_GOAL -> intArrayOf(392)
        }
        playNotes(notes, if (isMajorCelebration(event)) 82 else 65)
    }

    private fun shouldPlaySound(event: MindfulFeedbackEvent): Boolean = when (event) {
        MindfulFeedbackEvent.ACHIEVEMENT_UNLOCK, MindfulFeedbackEvent.LEVEL_UP ->
            celebrationFrequency != CelebrationFrequency.OFF
        MindfulFeedbackEvent.XP_REWARD ->
            celebrationFrequency == CelebrationFrequency.EVERY_REWARD
        MindfulFeedbackEvent.STREAK_MILESTONE ->
            celebrationFrequency != CelebrationFrequency.OFF
        MindfulFeedbackEvent.GOAL_COMPLETE ->
            celebrationFrequency == CelebrationFrequency.EVERY_REWARD
        MindfulFeedbackEvent.MISSED_GOAL ->
            celebrationFrequency == CelebrationFrequency.EVERY_REWARD
        else -> true
    }

    private fun shouldPerformHaptic(event: MindfulFeedbackEvent): Boolean = when (event) {
        MindfulFeedbackEvent.XP_REWARD,
        MindfulFeedbackEvent.MISSED_GOAL ->
            celebrationFrequency == CelebrationFrequency.EVERY_REWARD
        MindfulFeedbackEvent.GOAL_COMPLETE -> true
        MindfulFeedbackEvent.STREAK_MILESTONE,
        MindfulFeedbackEvent.ACHIEVEMENT_UNLOCK,
        MindfulFeedbackEvent.LEVEL_UP ->
            celebrationFrequency != CelebrationFrequency.OFF
        else -> true
    }

    private fun isMajorCelebration(event: MindfulFeedbackEvent): Boolean =
        event == MindfulFeedbackEvent.ACHIEVEMENT_UNLOCK || event == MindfulFeedbackEvent.LEVEL_UP

    private fun playNotes(frequencies: IntArray, noteDurationMillis: Int) {
        releaseAudio()
        val sampleRate = 22_050
        val samplesPerNote = sampleRate * noteDurationMillis / 1_000
        val pcm = ShortArray(samplesPerNote * frequencies.size)
        frequencies.forEachIndexed { noteIndex, frequency ->
            repeat(samplesPerNote) { sampleIndex ->
                val progress = sampleIndex.toFloat() / samplesPerNote
                val attack = (progress / 0.08f).coerceIn(0f, 1f)
                val release = ((1f - progress) / 0.22f).coerceIn(0f, 1f)
                val envelope = minOf(attack, release)
                val time = sampleIndex.toDouble() / sampleRate
                val sample = kotlin.math.sin(2.0 * Math.PI * frequency * time) * envelope * 0.13
                pcm[noteIndex * samplesPerNote + sampleIndex] =
                    (sample * Short.MAX_VALUE).toInt().toShort()
            }
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * Short.SIZE_BYTES)
            .build()
        audioTrack = track
        track.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
        track.play()
        mainHandler.postDelayed({
            if (audioTrack === track) releaseAudio()
        }, frequencies.size * noteDurationMillis + 100L)
    }

    private fun releaseAudio() {
        audioTrack?.release()
        audioTrack = null
    }

    override fun close() {
        releaseAudio()
    }
}

val LocalMindfulFeedback = compositionLocalOf<MindfulFeedbackController?> { null }
val LocalMotionIntensity = compositionLocalOf { MotionIntensity.EXPRESSIVE }
val LocalMotionEnabled = compositionLocalOf { true }

@Composable
fun MindfulFeedbackProvider(
    settings: UserSettings,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val controller = remember(view) { MindfulFeedbackController(view, settings) }
    SideEffect { controller.update(settings) }
    DisposableEffect(controller, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> controller.setForeground(true)
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY -> controller.setForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        controller.setForeground(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.setForeground(false)
        }
    }
    DisposableEffect(controller) {
        onDispose { controller.close() }
    }
    val motionEnabled = ValueAnimator.areAnimatorsEnabled()
    CompositionLocalProvider(
        LocalMindfulFeedback provides controller,
        LocalMotionIntensity provides settings.motionIntensity,
        LocalMotionEnabled provides motionEnabled,
        content = content
    )
}
