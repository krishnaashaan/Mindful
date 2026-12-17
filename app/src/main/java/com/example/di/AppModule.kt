package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.MindfulDao
import com.example.data.local.MindfulDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideMindfulDatabase(
        @ApplicationContext context: Context
    ): MindfulDatabase {
        return Room.databaseBuilder(
            context,
            MindfulDatabase::class.java,
            "mindful_db"
        ).fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides
    @Singleton
    fun provideMindfulDao(database: MindfulDatabase): MindfulDao {
        return database.mindfulDao()
    }
}
