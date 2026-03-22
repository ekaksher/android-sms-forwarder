package com.ekaksher.smsforwarder.domain.model

enum class SmsStatus {
    PENDING,
    SENDING,
    SENT,
    FAILED
}

data class SmsMessage(
    val id: Long = 0,
    val sender: String,
    val body: String,
    val timestamp: Long,
    val status: SmsStatus = SmsStatus.PENDING,
    val retryCount: Int = 0,
    val hash: String = ""
)
