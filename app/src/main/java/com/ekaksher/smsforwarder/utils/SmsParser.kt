package com.ekaksher.smsforwarder.utils

import android.content.Intent
import android.provider.Telephony
import timber.log.Timber

data class ParsedSms(
    val sender: String,
    val body: String,
    val timestamp: Long
)

object SmsParser {

    fun parse(intent: Intent): List<ParsedSms> {
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) {
            Timber.w("No SMS messages found in intent")
            return emptyList()
        }

        // Group multipart messages by sender
        val grouped = mutableMapOf<String, StringBuilder>()
        var timestamp = System.currentTimeMillis()

        for (sms in messages) {
            val sender = sms.displayOriginatingAddress ?: "Unknown"
            grouped.getOrPut(sender) { StringBuilder() }.append(sms.displayMessageBody ?: "")
            timestamp = sms.timestampMillis
        }

        return grouped.map { (sender, body) ->
            ParsedSms(
                sender = sender,
                body = body.toString(),
                timestamp = timestamp
            )
        }
    }
}
