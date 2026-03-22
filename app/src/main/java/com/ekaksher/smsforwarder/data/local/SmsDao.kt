package com.ekaksher.smsforwarder.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ekaksher.smsforwarder.data.model.SmsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: SmsEntity): Long

    @Query("SELECT * FROM sms_messages WHERE status = 'PENDING' OR (status = 'FAILED' AND retryCount < 3) ORDER BY timestamp ASC LIMIT 10")
    suspend fun getPendingMessages(): List<SmsEntity>

    @Query("UPDATE sms_messages SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("UPDATE sms_messages SET status = :status, retryCount = retryCount + 1 WHERE id = :id")
    suspend fun markFailedWithRetry(id: Long, status: String = "FAILED")

    @Query("SELECT * FROM sms_messages ORDER BY timestamp DESC")
    fun getAllMessages(): Flow<List<SmsEntity>>

    @Query("SELECT COUNT(*) FROM sms_messages WHERE status = 'PENDING' OR (status = 'FAILED' AND retryCount < 3)")
    fun getPendingCount(): Flow<Int>

    @Query("DELETE FROM sms_messages WHERE timestamp < :before")
    suspend fun deleteOlderThan(before: Long)
}
