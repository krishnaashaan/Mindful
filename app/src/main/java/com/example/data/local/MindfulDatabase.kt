package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        DailyUsageEntity::class,
        AppCategoryOverrideEntity::class,
        FocusSessionEntity::class,
        ChallengeEntity::class,
        AchievementEntity::class,
        XpTransactionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MindfulDatabase : RoomDatabase() {
    abstract fun mindfulDao(): MindfulDao
}
