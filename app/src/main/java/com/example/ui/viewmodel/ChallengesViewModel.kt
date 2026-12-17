package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChallengeEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.repository.MindfulRepository
import com.example.domain.model.ChallengeType
import com.example.domain.model.FocusPreset
import com.example.domain.model.FocusSessionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class FocusTimerState(
    val preset: FocusPreset = FocusPreset.FOCUS_25,
    val sessionType: FocusSessionType = FocusSessionType.DEEP_WORK,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val ambientCalmMode: Boolean = true,
    val customMinutes: Int = 20,
    val lastCompletedXp: Int? = null,
    val lastCompletedMinutes: Int? = null
) {
    val progress: Float
        get() = if (totalSeconds > 0) {
            1f - (remainingSeconds.toFloat() / totalSeconds.toFloat())
        } else 0f

    val formattedTime: String
        get() {
            val mins = remainingSeconds.coerceAtLeast(0) / 60
            val secs = remainingSeconds.coerceAtLeast(0) % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }
}

data class ChallengesUiState(
    val selectedTab: ChallengeType = ChallengeType.DAILY,
    val dailyChallenges: List<ChallengeEntity> = emptyList(),
    val weeklyChallenges: List<ChallengeEntity> = emptyList(),
    val recentFocusSessions: List<FocusSessionEntity> = emptyList(),
    val totalFocusMinutes: Int = 0
)

@HiltViewModel
class ChallengesViewModel @Inject constructor(
    private val repository: MindfulRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(ChallengeType.DAILY)

    val challengesState: StateFlow<ChallengesUiState> = combine(
        _selectedTab,
        repository.challengesFlow,
        repository.focusSessionsFlow,
        repository.totalFocusMinutesFlow
    ) { tab, challenges, sessions, focusMins ->
        ChallengesUiState(
            selectedTab = tab,
            dailyChallenges = challenges.filter { it.type == "DAILY" },
            weeklyChallenges = challenges.filter { it.type == "WEEKLY" },
            recentFocusSessions = sessions.take(5),
            totalFocusMinutes = focusMins
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChallengesUiState()
    )

    private val _focusState = MutableStateFlow(FocusTimerState())
    val focusState: StateFlow<FocusTimerState> = _focusState.asStateFlow()

    private var timerJob: Job? = null
    private var isCompletingSession: Boolean = false

    init {
        viewModelScope.launch {
            val settings = repository.settingsFlow.first()
            _focusState.update { it.copy(customMinutes = settings.customFocusMinutes) }

            // Recover an in-progress focus session if the process was terminated while running
            val savedEnd = settings.activeFocusEndMillis
            val savedTotal = settings.activeFocusTotalSeconds
            if (savedEnd > 0L && savedTotal > 0) {
                val restoredType = runCatching {
                    FocusSessionType.valueOf(settings.activeFocusSessionType)
                }.getOrDefault(FocusSessionType.DEEP_WORK)
                val remaining = ((savedEnd - System.currentTimeMillis() + 999L) / 1_000L).toInt()
                if (remaining > 0) {
                    _focusState.update {
                        it.copy(
                            sessionType = restoredType,
                            totalSeconds = savedTotal,
                            remainingSeconds = remaining.coerceAtMost(savedTotal),
                            isRunning = true
                        )
                    }
                    launchCountdownLoop(savedEnd)
                } else {
                    repository.clearActiveFocusSession()
                    val mins = (savedTotal / 60).coerceAtLeast(1)
                    completeSession(restoredType, mins, mins)
                }
            }
        }
    }

    fun selectChallengeTab(tab: ChallengeType) {
        _selectedTab.value = tab
    }

    fun claimChallenge(challengeId: String) {
        viewModelScope.launch {
            repository.claimChallengeReward(challengeId)
        }
    }

    fun selectPreset(preset: FocusPreset) {
        pauseTimer()
        val mins = if (preset == FocusPreset.CUSTOM) _focusState.value.customMinutes else preset.focusMinutes
        _focusState.update {
            it.copy(
                preset = preset,
                totalSeconds = mins * 60,
                remainingSeconds = mins * 60,
                isRunning = false
            )
        }
    }

    fun setCustomMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(5, 120)
        pauseTimer()
        _focusState.update {
            it.copy(
                preset = FocusPreset.CUSTOM,
                customMinutes = clamped,
                totalSeconds = clamped * 60,
                remainingSeconds = clamped * 60,
                isRunning = false
            )
        }
        viewModelScope.launch {
            repository.setCustomFocusMinutes(clamped)
        }
    }

    fun selectSessionType(type: FocusSessionType) {
        _focusState.update { it.copy(sessionType = type) }
    }

    fun toggleAmbientCalmMode() {
        _focusState.update { it.copy(ambientCalmMode = !it.ambientCalmMode) }
    }

    fun toggleStartPause() {
        if (_focusState.value.isRunning) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    fun resetTimer() {
        pauseTimer()
        _focusState.update { it.copy(remainingSeconds = it.totalSeconds, isRunning = false) }
    }

    fun finishEarlyAndLog() {
        val state = _focusState.value
        if (isCompletingSession || state.remainingSeconds >= state.totalSeconds) return
        val elapsedMins = ((state.totalSeconds - state.remainingSeconds) / 60).coerceAtLeast(1)
        pauseTimer()
        _focusState.update { it.copy(remainingSeconds = it.totalSeconds, isRunning = false) }
        completeSession(state.sessionType, (state.totalSeconds / 60).coerceAtLeast(1), elapsedMins)
    }

    fun dismissCompletionDialog() {
        _focusState.update { it.copy(lastCompletedXp = null, lastCompletedMinutes = null) }
    }

    private fun startTimer() {
        if (_focusState.value.remainingSeconds <= 0) {
            _focusState.update { it.copy(remainingSeconds = it.totalSeconds) }
        }
        timerJob?.cancel()
        val current = _focusState.value
        val endTimeMillis = System.currentTimeMillis() + (current.remainingSeconds * 1_000L)
        _focusState.update { it.copy(isRunning = true) }
        viewModelScope.launch {
            repository.saveActiveFocusSession(
                endMillis = endTimeMillis,
                totalSeconds = current.totalSeconds,
                sessionTypeName = current.sessionType.name
            )
        }
        launchCountdownLoop(endTimeMillis)
    }

    private fun launchCountdownLoop(endTimeMillis: Long) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_focusState.value.isRunning) {
                delay(500L)
                val remaining = ((endTimeMillis - System.currentTimeMillis() + 999L) / 1_000L)
                    .toInt()
                    .coerceAtLeast(0)
                if (remaining != _focusState.value.remainingSeconds) {
                    _focusState.update { it.copy(remainingSeconds = remaining) }
                }
                if (remaining <= 0) {
                    val finished = _focusState.value
                    _focusState.update { it.copy(isRunning = false, remainingSeconds = it.totalSeconds) }
                    repository.clearActiveFocusSession()
                    completeSession(
                        sessionType = finished.sessionType,
                        plannedMinutes = (finished.totalSeconds / 60).coerceAtLeast(1),
                        completedMinutes = (finished.totalSeconds / 60).coerceAtLeast(1)
                    )
                    break
                }
            }
        }
    }

    private fun pauseTimer() {
        timerJob?.cancel()
        timerJob = null
        _focusState.update { it.copy(isRunning = false) }
        viewModelScope.launch {
            repository.clearActiveFocusSession()
        }
    }

    private fun completeSession(
        sessionType: FocusSessionType,
        plannedMinutes: Int,
        completedMinutes: Int
    ) {
        if (isCompletingSession) return
        isCompletingSession = true
        viewModelScope.launch {
            try {
                repository.clearActiveFocusSession()
                val xp = repository.recordCompletedFocusSession(sessionType, plannedMinutes, completedMinutes)
                _focusState.update {
                    it.copy(
                        remainingSeconds = it.totalSeconds,
                        isRunning = false,
                        lastCompletedXp = xp,
                        lastCompletedMinutes = completedMinutes
                    )
                }
            } finally {
                isCompletingSession = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
