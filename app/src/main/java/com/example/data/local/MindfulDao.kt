package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MindfulDao {

    // Daily Usage
    @Query("SELECT * FROM daily_usage ORDER BY dateIso DESC LIMIT :limit")
    fun observeRecentDailyUsage(limit: Int = 60): Flow<List<DailyUsageEntity>>

    @Query("SELECT * FROM daily_usage WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    suspend fun getDailyUsageBetween(startIso: String, endIso: String): List<DailyUsageEntity>

    @Query("SELECT COUNT(*) FROM daily_usage WHERE goalMet = 1")
    fun observeGoalsMetCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM daily_usage WHERE goalMet = 1")
    suspend fun getGoalsMetCountSync(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyUsage(entity: DailyUsageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllDailyUsage(entities: List<DailyUsageEntity>)

    @Query(
        "UPDATE daily_usage SET goalMinutes = :goalMinutes, " +
            "goalMet = CASE WHEN totalMinutes >= 1 AND totalMinutes <= :goalMinutes THEN 1 ELSE 0 END " +
            "WHERE dateIso = :dateIso"
    )
    suspend fun recalculateDailyGoal(dateIso: String, goalMinutes: Int)

    // App Category & Limits
    @Query("SELECT * FROM app_category_overrides ORDER BY appName ASC")
    fun observeAppOverrides(): Flow<List<AppCategoryOverrideEntity>>

    @Query("SELECT * FROM app_category_overrides")
    suspend fun getAppOverridesSync(): List<AppCategoryOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppOverride(entity: AppCategoryOverrideEntity)

    @Query("DELETE FROM app_category_overrides WHERE packageName = :packageName")
    suspend fun deleteAppOverride(packageName: String)

    // Focus Sessions
    @Query("SELECT * FROM focus_sessions ORDER BY completedAtMillis DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT COALESCE(SUM(completedMinutes), 0) FROM focus_sessions WHERE completed = 1")
    fun observeTotalFocusMinutes(): Flow<Int>

    @Query("SELECT COUNT(*) FROM focus_sessions WHERE completed = 1")
    suspend fun getCompletedFocusSessionCountSync(): Int

    @Query("SELECT COUNT(*) FROM focus_sessions WHERE completed = 1 AND completedAtMillis >= :sinceMillis")
    suspend fun getCompletedFocusSessionsSince(sinceMillis: Long): Int

    @Query(
        "SELECT COUNT(*) FROM focus_sessions WHERE completed = 1 " +
            "AND sessionType = :sessionType AND completedAtMillis >= :sinceMillis"
    )
    suspend fun getCompletedFocusSessionsByTypeSince(sessionType: String, sinceMillis: Long): Int

    @Query(
        "SELECT COALESCE(SUM(completedMinutes), 0) FROM focus_sessions WHERE completed = 1 " +
            "AND sessionType != :excludedType AND completedAtMillis >= :startMillis " +
            "AND completedAtMillis < :endMillis"
    )
    suspend fun getDeepFocusMinutesBetween(
        excludedType: String,
        startMillis: Long,
        endMillis: Long
    ): Int

    @Query("SELECT COALESCE(SUM(completedMinutes), 0) FROM focus_sessions WHERE completed = 1")
    suspend fun getTotalFocusMinutesSync(): Int

    @Query(
        "SELECT COALESCE(SUM(completedMinutes), 0) FROM focus_sessions " +
            "WHERE completed = 1 AND completedAtMillis >= :startMillis AND completedAtMillis < :endMillis"
    )
    suspend fun getCompletedFocusMinutesBetween(startMillis: Long, endMillis: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity): Long

    // Challenges
    @Query("SELECT * FROM challenges ORDER BY type ASC, xpReward DESC")
    fun observeChallenges(): Flow<List<ChallengeEntity>>

    @Query("SELECT * FROM challenges")
    suspend fun getChallengesSync(): List<ChallengeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChallenges(challenges: List<ChallengeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChallenge(challenge: ChallengeEntity)

    @Query("DELETE FROM challenges WHERE periodKey != :dailyKey AND type = 'DAILY'")
    suspend fun pruneOldDailyChallenges(dailyKey: String)

    @Query("DELETE FROM challenges WHERE periodKey != :weeklyKey AND type = 'WEEKLY'")
    suspend fun pruneOldWeeklyChallenges(weeklyKey: String)

    // Achievements
    @Query("SELECT * FROM achievements ORDER BY unlocked DESC, category ASC, xpReward ASC")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAchievementsSync(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievementsIgnore(achievements: List<AchievementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(achievement: AchievementEntity)

    // XP Transactions
    @Query("SELECT COALESCE(SUM(amount), 0) FROM xp_transactions")
    fun observeTotalXp(): Flow<Int>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM xp_transactions")
    suspend fun getTotalXpSync(): Int

    @Query("SELECT * FROM xp_transactions ORDER BY timestampMillis DESC LIMIT 20")
    fun observeRecentXpTransactions(): Flow<List<XpTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertXpTransaction(tx: XpTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGamificationAward(award: GamificationAwardEntity): Long

    @androidx.room.Transaction
    suspend fun awardXpOnce(award: GamificationAwardEntity, tx: XpTransactionEntity): Boolean {
        if (insertGamificationAward(award) == -1L) return false
        insertXpTransaction(tx)
        return true
    }

    @androidx.room.Transaction
    suspend fun recordFocusSessionAndAwardOnce(
        award: GamificationAwardEntity,
        session: FocusSessionEntity,
        tx: XpTransactionEntity
    ): Boolean {
        if (insertGamificationAward(award) == -1L) return false
        insertFocusSession(session)
        insertXpTransaction(tx)
        return true
    }

    @Query("SELECT * FROM planned_breaks ORDER BY dateIso ASC")
    fun observePlannedBreaks(): Flow<List<PlannedBreakEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlannedBreak(plannedBreak: PlannedBreakEntity)

    @Query("DELETE FROM planned_breaks WHERE dateIso = :dateIso")
    suspend fun deletePlannedBreak(dateIso: String)

    @Query("DELETE FROM planned_breaks WHERE dateIso < :cutoffDateIso")
    suspend fun pruneOldPlannedBreaks(cutoffDateIso: String)

    // Clear all local data (Privacy reset)
    @Query("DELETE FROM daily_usage")
    suspend fun clearDailyUsage()

    @Query("DELETE FROM app_category_overrides")
    suspend fun clearAppOverrides()

    @Query("DELETE FROM focus_sessions")
    suspend fun clearFocusSessions()

    @Query("DELETE FROM challenges")
    suspend fun clearChallenges()

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()

    @Query("DELETE FROM xp_transactions")
    suspend fun clearXpTransactions()

    @Query("DELETE FROM gamification_awards")
    suspend fun clearGamificationAwards()

    @Query("DELETE FROM planned_breaks")
    suspend fun clearPlannedBreaks()
}
