package com.saush.pulse.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface PulseApi {
    @POST("auth/otp/request")
    suspend fun requestOtp(@Body body: RequestOtpBody): RequestOtpResponse

    @POST("auth/otp/verify")
    suspend fun verifyOtp(@Body body: VerifyOtpBody): VerifyOtpResponse

    @GET("auth/me")
    suspend fun getCurrentUser(): CurrentUserResponse

    @GET("wallet")
    suspend fun getWallet(): WalletResponse

    @POST("wallet/topups")
    suspend fun topUp(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: TopUpBody,
    ): WalletResponse

    @GET("calls/listeners")
    suspend fun getListeners(): ListenersResponse
}

