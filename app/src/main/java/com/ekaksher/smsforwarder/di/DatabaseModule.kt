package com.ekaksher.smsforwarder.di

import android.content.Context
import androidx.room.Room
import com.ekaksher.smsforwarder.data.local.SmsDao
import com.ekaksher.smsforwarder.data.local.SmsDatabase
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
    fun provideDatabase(@ApplicationContext context: Context): SmsDatabase {
        return Room.databaseBuilder(
            context,
            SmsDatabase::class.java,
            "sms_forwarder_db"
        ).build()
    }

    @Provides
    fun provideDao(database: SmsDatabase): SmsDao {
        return database.smsDao()
    }
}
