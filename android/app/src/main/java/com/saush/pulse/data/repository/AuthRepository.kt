package com.saush.pulse.data.repository

import com.saush.pulse.data.remote.PulseApi
import com.saush.pulse.data.remote.RequestOtpBody
import com.saush.pulse.data.remote.VerifyOtpBody
import com.saush.pulse.data.session.SessionStore
import kotlinx.coroutines.flow.first

class AuthRepository(
    private val api: PulseApi,
    private val sessionStore: SessionStore,
) {
    suspend fun requestOtp(phone: String) = api.requestOtp(RequestOtpBody(phone))

    suspend fun verifyOtp(phone: String, code: String) =
        api.verifyOtp(VerifyOtpBody(phone, code)).also { response ->
            sessionStore.saveAccessToken(response.accessToken)
        }

    suspend fun restoreSession(): Boolean {
        if (sessionStore.accessToken.first().isNullOrBlank()) return false
        return runCatching { api.getCurrentUser() }
            .onFailure { sessionStore.clear() }
            .isSuccess
    }

    suspend fun logout() = sessionStore.clear()
}

