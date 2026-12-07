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
