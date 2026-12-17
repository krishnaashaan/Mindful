package com.example.ui.viewmodel

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserSettings
import com.example.data.repository.MindfulRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: MindfulRepository
) : ViewModel() {

    val settings: StateFlow<UserSettings?> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val hasUsagePermission: StateFlow<Boolean> = repository.hasUsagePermission

    val isAccessibilityEnabled: StateFlow<Boolean> = repository.isAccessibilityEnabled

    val rewardBanner: StateFlow<String?> = repository.newlyUnlockedBanner

    init {
        syncUsageData()
    }

    fun syncUsageData() {
        viewModelScope.launch {
            repository.initializeAndSync()
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.setOnboardingCompleted()
            repository.initializeAndSync()
        }
    }

    fun acceptAccessibilityDisclosureAndEnable() {
        viewModelScope.launch {
            repository.setAccessibilityDisclosureAccepted(true)
            repository.setHardBlockingEnabled(true)
        }
    }

    fun createUsageAccessIntent(): Intent = repository.createUsageAccessIntent()

    fun createAccessibilitySettingsIntent(): Intent = repository.createAccessibilitySettingsIntent()

    fun dismissBanner() = repository.dismissBanner()
}
