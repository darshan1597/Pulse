package com.saush.pulse.data

import android.content.Context
import com.saush.pulse.BuildConfig
import com.saush.pulse.data.remote.PulseApi
import com.saush.pulse.data.repository.AuthRepository
import com.saush.pulse.data.repository.HomeRepository
import com.saush.pulse.data.session.SessionStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class AppContainer(context: Context) {
    private val sessionStore = SessionStore(context)

    private val api: PulseApi by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val token = runBlocking { sessionStore.accessToken.first() }
                val request = chain.request().newBuilder().apply {
                    if (!token.isNullOrBlank()) {
                        header("Authorization", "Bearer $token")
                    }
                }.build()
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .build()

        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(
                MoshiConverterFactory.create(
                    Moshi.Builder()
                        .addLast(KotlinJsonAdapterFactory())
                        .build(),
                ),
            )
            .build()
            .create(PulseApi::class.java)
    }

    val authRepository: AuthRepository by lazy { AuthRepository(api, sessionStore) }
    val homeRepository: HomeRepository by lazy { HomeRepository(api) }
}

