package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AchievementEntity
import com.example.data.repository.MindfulRepository
import com.example.domain.model.AchievementCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AchievementsUiState(
    val selectedCategory: AchievementCategory = AchievementCategory.ALL,
    val allAchievements: List<AchievementEntity> = emptyList(),
    val filteredAchievements: List<AchievementEntity> = emptyList(),
    val unlockedCount: Int = 0,
    val totalCount: Int = 0
) {
    val completionPercent: Int
        get() = if (totalCount > 0) ((unlockedCount.toFloat() / totalCount.toFloat()) * 100f).toInt() else 0

    val completionFraction: Float
        get() = if (totalCount > 0) unlockedCount.toFloat() / totalCount.toFloat() else 0f
}

@HiltViewModel
class AchievementsViewModel @Inject constructor(
    repository: MindfulRepository
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow(AchievementCategory.ALL)

    val uiState: StateFlow<AchievementsUiState> = combine(
        _selectedCategory,
        repository.achievementsFlow
    ) { category, list ->
        val filtered = when (category) {
            AchievementCategory.ALL -> list
            else -> list.filter { it.category.equals(category.name, ignoreCase = true) }
        }
        AchievementsUiState(
            selectedCategory = category,
            allAchievements = list,
            filteredAchievements = filtered,
            unlockedCount = list.count { it.unlocked },
            totalCount = list.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AchievementsUiState()
    )

    fun selectCategory(category: AchievementCategory) {
        _selectedCategory.value = category
    }
}
