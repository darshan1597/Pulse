package com.saush.pulse.data.remote

data class RequestOtpBody(val phone: String)

data class RequestOtpResponse(
    val message: String,
    val expiresInSeconds: Int,
    val devCode: String? = null,
)

data class VerifyOtpBody(
    val phone: String,
    val code: String,
)

data class AuthUser(
    val userId: String,
    val phone: String,
    val name: String,
    val role: String,
)

data class VerifyOtpResponse(
    val accessToken: String,
    val tokenType: String,
    val expiresInSeconds: Int,
    val user: AuthUser,
)

data class CurrentUserResponse(val user: AuthUser)

