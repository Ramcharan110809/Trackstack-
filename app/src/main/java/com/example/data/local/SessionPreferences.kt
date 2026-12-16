package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SupabaseSession
import com.example.data.model.SupabaseUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.trackStackDataStore by preferencesDataStore(name = "trackstack_prefs")

class SessionPreferences(private val context: Context) {
    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val EXPIRES_AT = longPreferencesKey("expires_at")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
    }

    val darkModeFlow: Flow<Boolean> = context.trackStackDataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: true
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.trackStackDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun saveSession(session: SupabaseSession) {
        context.trackStackDataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.USER_ID] = session.user?.id.orEmpty()
            prefs[Keys.USER_EMAIL] = session.user?.email.orEmpty()
            val computedExpiry = if (session.expiresAt > 0L) {
                session.expiresAt
            } else {
                (System.currentTimeMillis() / 1000L) + session.expiresIn
            }
            prefs[Keys.EXPIRES_AT] = computedExpiry
        }
    }

    suspend fun loadSession(): SupabaseSession? {
        val prefs = context.trackStackDataStore.data.first()
        val token = prefs[Keys.ACCESS_TOKEN].orEmpty()
        val userId = prefs[Keys.USER_ID].orEmpty()
        if (token.isBlank() || userId.isBlank()) return null
        return SupabaseSession(
            accessToken = token,
            refreshToken = prefs[Keys.REFRESH_TOKEN].orEmpty(),
            expiresAt = prefs[Keys.EXPIRES_AT] ?: 0L,
            user = SupabaseUser(
                id = userId,
                email = prefs[Keys.USER_EMAIL].orEmpty()
            )
        )
    }

    suspend fun clearSession() {
        context.trackStackDataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.EXPIRES_AT)
        }
    }
}
