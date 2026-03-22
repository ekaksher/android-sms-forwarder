package com.ekaksher.smsforwarder.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.ekaksher.smsforwarder.data.model.SmsEntity

@Database(
    entities = [SmsEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SmsDatabase : RoomDatabase() {
    abstract fun smsDao(): SmsDao
}
