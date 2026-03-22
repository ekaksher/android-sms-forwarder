package com.ekaksher.smsforwarder.data.model

import com.ekaksher.smsforwarder.domain.model.SmsMessage
import com.ekaksher.smsforwarder.domain.model.SmsStatus

fun SmsEntity.toDomain(): SmsMessage = SmsMessage(
    id = id,
    sender = sender,
    body = body,
    timestamp = timestamp,
    status = SmsStatus.valueOf(status),
    retryCount = retryCount,
    hash = hash
)

fun SmsMessage.toEntity(): SmsEntity = SmsEntity(
    id = id,
    sender = sender,
    body = body,
    timestamp = timestamp,
    status = status.name,
    retryCount = retryCount,
    hash = hash
)
