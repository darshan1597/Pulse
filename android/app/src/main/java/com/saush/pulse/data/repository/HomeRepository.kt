package com.saush.pulse.data.repository

import com.saush.pulse.data.remote.PulseApi
import com.saush.pulse.data.remote.TopUpBody
import com.saush.pulse.data.remote.StartCallBody
import java.util.UUID

class HomeRepository(private val api: PulseApi) {
    suspend fun loadWallet() = api.getWallet()

    suspend fun loadListeners() = api.getListeners()

    suspend fun topUp(amountPaise: Int, idempotencyKey: String = UUID.randomUUID().toString()) =
        api.topUp(idempotencyKey, TopUpBody(amountPaise))

    suspend fun startCall(listenerId: String, idempotencyKey: String = UUID.randomUUID().toString()) =
        api.startCall(idempotencyKey, StartCallBody(listenerId))

    suspend fun heartbeat(callId: String) = api.heartbeat(callId)

    suspend fun endCall(callId: String) = api.endCall(callId)
}
