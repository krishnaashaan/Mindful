package com.example.data.local

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "daily_usage")
data class DailyUsageEntity(
    @PrimaryKey val dateIso: String, // YYYY-MM-DD
    val totalMinutes: Int,
    val productiveMinutes: Int,
    val distractingMinutes: Int,
    val goalMinutes: Int,
    val goalMet: Boolean,
    val lastSyncedAtMillis: Long,
    @ColumnInfo(defaultValue = "60") val socialLimitMinutes: Int = 60
)

@Entity(tableName = "app_category_overrides")
data class AppCategoryOverrideEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val category: String, // PRODUCTIVE, NEUTRAL, DISTRACTING
    val dailyLimitMinutes: Int? = null
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionType: String,
    val plannedMinutes: Int,
    val completedMinutes: Int,
    val completed: Boolean,
    val xpEarned: Int,
    val startedAtMillis: Long,
    val completedAtMillis: Long
)

@Entity(tableName = "challenges")
data class ChallengeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val type: String, // DAILY or WEEKLY
    val metricKey: String,
    val currentValue: Int,
    val targetValue: Int,
    val unitLabel: String,
    val xpReward: Int,
    val completed: Boolean,
    val claimed: Boolean,
    val periodKey: String
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String, // USAGE, FOCUS, STREAKS, SPECIAL
    val iconKey: String,
    val xpReward: Int,
    val unlocked: Boolean,
    val unlockedAtMillis: Long? = null,
    val progressCurrent: Int = 0,
    val progressTarget: Int = 1
)

@Entity(tableName = "xp_transactions")
data class XpTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val source: String,
    val amount: Int,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "gamification_awards")
data class GamificationAwardEntity(
    @PrimaryKey val awardKey: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "planned_breaks")
data class PlannedBreakEntity(
    @PrimaryKey val dateIso: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)
