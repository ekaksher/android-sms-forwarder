package com.ekaksher.smsforwarder.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.ekaksher.smsforwarder.domain.usecase.EnqueueSmsUseCase
import com.ekaksher.smsforwarder.domain.usecase.SmsFilterUseCase
import com.ekaksher.smsforwarder.utils.PreferencesManager
import com.ekaksher.smsforwarder.utils.SmsParser
import com.ekaksher.smsforwarder.workers.SmsForwardWorker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class SmsReceiver : BroadcastReceiver() {

    @Inject lateinit var enqueueSmsUseCase: EnqueueSmsUseCase
    @Inject lateinit var smsFilterUseCase: SmsFilterUseCase
    @Inject lateinit var preferencesManager: PreferencesManager

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        Timber.d("SMS received broadcast")

        val pendingResult = goAsync()

        scope.launch {
            try {
                val enabled = preferencesManager.isForwardingEnabledSync()
                if (!enabled) {
                    Timber.d("Forwarding disabled, ignoring SMS")
                    return@launch
                }

                val filterRegex = preferencesManager.getFilterRegexSync()
                val messages = SmsParser.parse(intent)

                var enqueued = false
                for (parsed in messages) {
                    Timber.d("SMS received from ${parsed.sender}: ${parsed.body.take(50)}")

                    if (!smsFilterUseCase.shouldForward(parsed.body, filterRegex)) {
                        Timber.d("SMS from ${parsed.sender} filtered out")
                        continue
                    }

                    val id = enqueueSmsUseCase(parsed.sender, parsed.body, parsed.timestamp)
                    Timber.d("Enqueue result: id=$id")
                    if (id > 0) enqueued = true
                }

                // Always trigger worker — there may be pending messages from before
                Timber.d("Triggering worker (enqueued new=$enqueued)")
                SmsForwardWorker.enqueue(context)
            } catch (e: Exception) {
                Timber.e(e, "Error processing SMS")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
