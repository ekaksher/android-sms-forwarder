package com.ekaksher.smsforwarder.utils

import com.ekaksher.smsforwarder.domain.model.SmsMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties
import javax.inject.Inject
import javax.inject.Singleton
import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage

@Singleton
class EmailSender @Inject constructor() {

    /**
     * Send an SMS as email via Gmail SMTP.
     * Runs on IO dispatcher — safe to call from coroutines.
     */
    suspend fun send(
        sms: SmsMessage,
        senderEmail: String,
        appPassword: String,
        recipientEmail: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val timeStr = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault())
                .format(Date(sms.timestamp))

            val subject = "SMS from ${sms.sender} at $timeStr"
            val body = buildString {
                append("You received an SMS:\n\n")
                append("From: ${sms.sender}\n")
                append("Time: $timeStr\n")
                append("─────────────────────\n\n")
                append(sms.body)
                append("\n\n─────────────────────\n")
                append("Forwarded by SMS Forwarder")
            }

            val props = Properties().apply {
                put("mail.smtp.auth", "true")
                put("mail.smtp.starttls.enable", "true")
                put("mail.smtp.host", "smtp.gmail.com")
                put("mail.smtp.port", "587")
                put("mail.smtp.connectiontimeout", "10000")
                put("mail.smtp.timeout", "10000")
                put("mail.smtp.writetimeout", "10000")
            }

            val session = Session.getInstance(props, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(senderEmail, appPassword)
                }
            })

            val message = MimeMessage(session).apply {
                setFrom(InternetAddress(senderEmail, "SMS Forwarder"))
                setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail))
                setSubject(subject)
                setText(body)
            }

            Transport.send(message)
            Timber.d("Email sent for SMS id=${sms.id} from ${sms.sender}")
            true
        } catch (e: Exception) {
            Timber.e(e, "Failed to send email for SMS id=${sms.id}")
            false
        }
    }
}
