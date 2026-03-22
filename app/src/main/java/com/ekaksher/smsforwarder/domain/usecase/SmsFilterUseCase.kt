package com.ekaksher.smsforwarder.domain.usecase

import javax.inject.Inject

class SmsFilterUseCase @Inject constructor() {

    /**
     * Returns true if the message should be forwarded based on the filter regex.
     * If no filter is set, all messages pass.
     */
    fun shouldForward(body: String, filterRegex: String?): Boolean {
        if (filterRegex.isNullOrBlank()) return true
        return try {
            Regex(filterRegex, RegexOption.IGNORE_CASE).containsMatchIn(body)
        } catch (e: Exception) {
            // Invalid regex → forward everything as safety fallback
            true
        }
    }
}
