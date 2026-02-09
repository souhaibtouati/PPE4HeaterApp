package com.touati.ppe4heaterapp.di

import android.content.Context
import androidx.room.Room
import com.touati.ppe4heaterapp.data.local.AppDatabase
import com.touati.ppe4heaterapp.data.local.dao.ConsumptionDao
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
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "heater_database"
        ).build()
    }
    
    @Provides
    fun provideConsumptionDao(database: AppDatabase): ConsumptionDao {
        return database.consumptionDao()
    }
}
