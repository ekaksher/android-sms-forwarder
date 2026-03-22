package com.ekaksher.smsforwarder.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val senderEmailKey = stringPreferencesKey("sender_email")
    private val appPasswordKey = stringPreferencesKey("app_password")
    private val recipientEmailKey = stringPreferencesKey("recipient_email")
    private val filterRegexKey = stringPreferencesKey("filter_regex")
    private val forwardingEnabledKey = booleanPreferencesKey("forwarding_enabled")

    val senderEmail: Flow<String> = context.dataStore.data.map { it[senderEmailKey] ?: "" }
    val appPassword: Flow<String> = context.dataStore.data.map { it[appPasswordKey] ?: "" }
    val recipientEmail: Flow<String> = context.dataStore.data.map { it[recipientEmailKey] ?: "" }
    val filterRegex: Flow<String?> = context.dataStore.data.map { it[filterRegexKey] }
    val isForwardingEnabled: Flow<Boolean> = context.dataStore.data.map { it[forwardingEnabledKey] ?: false }

    suspend fun setSenderEmail(email: String) {
        context.dataStore.edit { it[senderEmailKey] = email }
    }

    suspend fun setAppPassword(password: String) {
        context.dataStore.edit { it[appPasswordKey] = password }
    }

    suspend fun setRecipientEmail(email: String) {
        context.dataStore.edit { it[recipientEmailKey] = email }
    }

    suspend fun setFilterRegex(regex: String?) {
        context.dataStore.edit {
            if (regex.isNullOrBlank()) it.remove(filterRegexKey) else it[filterRegexKey] = regex
        }
    }

    suspend fun setForwardingEnabled(enabled: Boolean) {
        context.dataStore.edit { it[forwardingEnabledKey] = enabled }
    }

    suspend fun getSenderEmailSync(): String = context.dataStore.data.first()[senderEmailKey] ?: ""
    suspend fun getAppPasswordSync(): String = context.dataStore.data.first()[appPasswordKey] ?: ""
    suspend fun getRecipientEmailSync(): String = context.dataStore.data.first()[recipientEmailKey] ?: ""
    suspend fun getFilterRegexSync(): String? = context.dataStore.data.first()[filterRegexKey]
    suspend fun isForwardingEnabledSync(): Boolean = context.dataStore.data.first()[forwardingEnabledKey] ?: false
}
