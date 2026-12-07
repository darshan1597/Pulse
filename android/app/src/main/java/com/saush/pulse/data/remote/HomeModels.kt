package com.saush.pulse.data.remote

data class WalletResponse(
    val balancePaise: Int,
    val currency: String,
    val updatedAt: String? = null,
    val creditedAmountPaise: Int? = null,
    val idempotentReplay: Boolean? = null,
)

data class TopUpBody(val amountPaise: Int)

data class Listener(
    val id: String,
    val name: String,
)

data class ListenersResponse(val listeners: List<Listener>)

data class StartCallBody(val listenerId: String)

data class CallResponse(
    val id: String,
    val callerId: String,
    val listener: Listener,
    val status: String,
    val ratePerMinutePaise: Int,
    val startedAt: String,
    val endedAt: String? = null,
    val endReason: String? = null,
    val elapsedSeconds: Int,
    val billedMinutes: Int,
    val balancePaise: Int,
    val currency: String,
    val idempotentReplay: Boolean,
)
