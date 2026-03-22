package com.ekaksher.smsforwarder.domain.usecase

import com.ekaksher.smsforwarder.data.repository.SmsRepository
import com.ekaksher.smsforwarder.domain.model.SmsMessage
import com.ekaksher.smsforwarder.domain.model.SmsStatus
import java.security.MessageDigest
import javax.inject.Inject

class EnqueueSmsUseCase @Inject constructor(
    private val repository: SmsRepository
) {
    suspend operator fun invoke(sender: String, body: String, timestamp: Long): Long {
        val hash = computeHash(sender, body, timestamp)
        val message = SmsMessage(
            sender = sender,
            body = body,
            timestamp = timestamp,
            status = SmsStatus.PENDING,
            hash = hash
        )
        return repository.enqueue(message)
    }

    private fun computeHash(sender: String, body: String, timestamp: Long): String {
        // Round timestamp to nearest minute to deduplicate near-simultaneous duplicates
        val roundedTs = (timestamp / 60_000) * 60_000
        val input = "$sender|$body|$roundedTs"
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(input.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(32)
    }
}
