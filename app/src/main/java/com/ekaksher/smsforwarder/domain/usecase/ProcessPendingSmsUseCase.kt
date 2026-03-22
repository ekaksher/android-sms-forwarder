package com.ekaksher.smsforwarder.domain.usecase

import com.ekaksher.smsforwarder.data.repository.SmsRepository
import com.ekaksher.smsforwarder.domain.model.SmsMessage
import javax.inject.Inject

class ProcessPendingSmsUseCase @Inject constructor(
    private val repository: SmsRepository
) {
    suspend fun getPending(): List<SmsMessage> {
        return repository.getPendingMessages()
    }

    suspend fun markSending(id: Long) {
        repository.markSending(id)
    }

    suspend fun markSent(id: Long) {
        repository.markSent(id)
    }

    suspend fun markFailed(id: Long) {
        repository.markFailed(id)
    }
}
