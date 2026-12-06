package com.saush.pulse.data.session

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore by preferencesDataStore(name = "pulse_session")

class SessionStore(private val context: Context) {
    private val tokenKey = stringPreferencesKey("access_token")

    val accessToken = context.sessionDataStore.data.map { preferences ->
        preferences[tokenKey]
    }

    suspend fun saveAccessToken(token: String) {
        context.sessionDataStore.edit { preferences -> preferences[tokenKey] = token }
    }

    suspend fun clear() {
        context.sessionDataStore.edit { preferences -> preferences.remove(tokenKey) }
    }
}

