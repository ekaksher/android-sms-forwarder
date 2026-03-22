package com.ekaksher.smsforwarder.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ekaksher.smsforwarder.domain.usecase.ProcessPendingSmsUseCase
import com.ekaksher.smsforwarder.utils.EmailSender
import com.ekaksher.smsforwarder.utils.PreferencesManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber
import java.util.concurrent.TimeUnit

@HiltWorker
class SmsForwardWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val processPendingSmsUseCase: ProcessPendingSmsUseCase,
    private val preferencesManager: PreferencesManager,
    private val emailSender: EmailSender
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Timber.d("SmsForwardWorker started")

        if (!preferencesManager.isForwardingEnabledSync()) {
            Timber.d("Forwarding disabled")
            return Result.success()
        }

        val senderEmail = preferencesManager.getSenderEmailSync()
        val appPassword = preferencesManager.getAppPasswordSync()
        val recipientEmail = preferencesManager.getRecipientEmailSync()

        if (senderEmail.isBlank() || appPassword.isBlank() || recipientEmail.isBlank()) {
            Timber.w("Email config incomplete: sender=$senderEmail, recipient=$recipientEmail, hasPassword=${appPassword.isNotBlank()}")
            return Result.failure()
        }

        val pendingMessages = processPendingSmsUseCase.getPending()
        if (pendingMessages.isEmpty()) {
            Timber.d("No pending messages")
            return Result.success()
        }

        Timber.d("Processing ${pendingMessages.size} pending messages")

        for (sms in pendingMessages) {
            try {
                processPendingSmsUseCase.markSending(sms.id)
                Timber.d("Sending email for SMS id=${sms.id} from ${sms.sender}")

                val sent = emailSender.send(sms, senderEmail, appPassword, recipientEmail)

                if (sent) {
                    processPendingSmsUseCase.markSent(sms.id)
                    Timber.d("Message ${sms.id} emailed successfully")
                } else {
                    processPendingSmsUseCase.markFailed(sms.id)
                    Timber.w("Message ${sms.id} email failed")
                }
            } catch (e: Exception) {
                Timber.e(e, "Error emailing message ${sms.id}")
                processPendingSmsUseCase.markFailed(sms.id)
            }
        }

        // Process any messages that arrived while we were sending
        val remaining = processPendingSmsUseCase.getPending()
        if (remaining.isNotEmpty()) {
            Timber.d("${remaining.size} messages remaining, re-enqueueing")
            enqueue(context)
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "sms_forward_work"

        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<SmsForwardWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    30, TimeUnit.SECONDS
                )
                .build()

            WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    WORK_NAME,
                    ExistingWorkPolicy.APPEND_OR_REPLACE,
                    request
                )

            Timber.d("Worker enqueued")
        }
    }
}
