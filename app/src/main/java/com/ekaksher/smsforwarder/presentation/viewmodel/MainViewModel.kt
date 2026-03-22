package com.ekaksher.smsforwarder.presentation.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ekaksher.smsforwarder.data.repository.SmsRepository
import com.ekaksher.smsforwarder.domain.model.SmsMessage
import com.ekaksher.smsforwarder.domain.usecase.EnqueueSmsUseCase
import com.ekaksher.smsforwarder.services.ForwarderForegroundService
import com.ekaksher.smsforwarder.utils.PreferencesManager
import com.ekaksher.smsforwarder.workers.SmsForwardWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val application: Application,
    private val preferencesManager: PreferencesManager,
    private val repository: SmsRepository,
    private val enqueueSmsUseCase: EnqueueSmsUseCase
) : AndroidViewModel(application) {

    val messages: StateFlow<List<SmsMessage>> = repository.getAllMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingCount: StateFlow<Int> = repository.getPendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val isForwardingEnabled: StateFlow<Boolean> = preferencesManager.isForwardingEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val senderEmail: StateFlow<String> = preferencesManager.senderEmail
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val appPassword: StateFlow<String> = preferencesManager.appPassword
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val recipientEmail: StateFlow<String> = preferencesManager.recipientEmail
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val filterRegex: StateFlow<String?> = preferencesManager.filterRegex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setSenderEmail(email: String) {
        viewModelScope.launch { preferencesManager.setSenderEmail(email) }
    }

    fun setAppPassword(password: String) {
        viewModelScope.launch { preferencesManager.setAppPassword(password) }
    }

    fun setRecipientEmail(email: String) {
        viewModelScope.launch { preferencesManager.setRecipientEmail(email) }
    }

    fun setFilterRegex(regex: String?) {
        viewModelScope.launch { preferencesManager.setFilterRegex(regex) }
    }

    fun toggleForwarding() {
        viewModelScope.launch {
            val newState = !isForwardingEnabled.value
            preferencesManager.setForwardingEnabled(newState)

            if (newState) {
                ForwarderForegroundService.start(application)
            } else {
                ForwarderForegroundService.stop(application)
            }
        }
    }

    fun sendTestSms() {
        viewModelScope.launch {
            val otp = (100000..999999).random()
            enqueueSmsUseCase(
                sender = "+91TEST${(1000..9999).random()}",
                body = "Test SMS. OTP: $otp. Time: ${System.currentTimeMillis()}",
                timestamp = System.currentTimeMillis()
            )
            SmsForwardWorker.enqueue(application)
        }
    }
}
