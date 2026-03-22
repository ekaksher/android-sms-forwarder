package com.ekaksher.smsforwarder.data.repository

import com.ekaksher.smsforwarder.data.local.SmsDao
import com.ekaksher.smsforwarder.data.model.toDomain
import com.ekaksher.smsforwarder.data.model.toEntity
import com.ekaksher.smsforwarder.domain.model.SmsMessage
import com.ekaksher.smsforwarder.domain.model.SmsStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

interface SmsRepository {
    suspend fun enqueue(message: SmsMessage): Long
    suspend fun getPendingMessages(): List<SmsMessage>
    suspend fun markSending(id: Long)
    suspend fun markSent(id: Long)
    suspend fun markFailed(id: Long)
    fun getAllMessages(): Flow<List<SmsMessage>>
    fun getPendingCount(): Flow<Int>
    suspend fun cleanupOldMessages(daysOld: Int = 7)
}

@Singleton
class SmsRepositoryImpl @Inject constructor(
    private val dao: SmsDao
) : SmsRepository {

    override suspend fun enqueue(message: SmsMessage): Long {
        val id = dao.insert(message.toEntity())
        if (id == -1L) {
            Timber.d("Duplicate SMS ignored: hash=${message.hash}")
        } else {
            Timber.d("SMS enqueued: id=$id, sender=${message.sender}")
        }
        return id
    }

    override suspend fun getPendingMessages(): List<SmsMessage> {
        return dao.getPendingMessages().map { it.toDomain() }
    }

    override suspend fun markSending(id: Long) {
        dao.updateStatus(id, SmsStatus.SENDING.name)
    }

    override suspend fun markSent(id: Long) {
        dao.updateStatus(id, SmsStatus.SENT.name)
    }

    override suspend fun markFailed(id: Long) {
        dao.markFailedWithRetry(id)
    }

    override fun getAllMessages(): Flow<List<SmsMessage>> {
        return dao.getAllMessages().map { list -> list.map { it.toDomain() } }
    }

    override fun getPendingCount(): Flow<Int> {
        return dao.getPendingCount()
    }

    override suspend fun cleanupOldMessages(daysOld: Int) {
        val cutoff = System.currentTimeMillis() - (daysOld * 24 * 60 * 60 * 1000L)
        dao.deleteOlderThan(cutoff)
    }
}
