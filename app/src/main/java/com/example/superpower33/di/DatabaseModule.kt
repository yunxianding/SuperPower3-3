package com.example.superpower33.di

import android.content.Context
import androidx.room.Room
import com.example.superpower33.data.local.AppDatabase
import com.example.superpower33.data.local.SuperPowerDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "superpower_db"
        ).build()
    }

    @Provides
    fun provideSuperPowerDao(database: AppDatabase): SuperPowerDao {
        return database.superPowerDao()
    }
}