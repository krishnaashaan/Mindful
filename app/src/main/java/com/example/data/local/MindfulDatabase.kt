package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DailyUsageEntity::class,
        AppCategoryOverrideEntity::class,
        FocusSessionEntity::class,
        ChallengeEntity::class,
        AchievementEntity::class,
        XpTransactionEntity::class,
        GamificationAwardEntity::class,
        PlannedBreakEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MindfulDatabase : RoomDatabase() {
    abstract fun mindfulDao(): MindfulDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `daily_usage` ADD COLUMN `socialLimitMinutes` " +
                        "INTEGER NOT NULL DEFAULT 60"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `gamification_awards` " +
                        "(`awardKey` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`awardKey`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `planned_breaks` " +
                        "(`dateIso` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`dateIso`))"
                )
            }
        }
    }
}
