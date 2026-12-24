package com.example.reverb.data.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.model.TokenPair
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.io.IOException
import java.io.File

@SingleIn(AppScope::class)
class TokenStore internal constructor(private val dataStore: DataStore<Preferences>) {
    @Inject
    constructor(context: Context) : this(PreferenceDataStoreFactory.create {
        File(context.noBackupFilesDir, "tokens.preferences_pb")
    })

    val storedSessionId = dataStore.data.catch { exception ->
        if (exception is IOException) throw DataAccessException()
        throw exception
    }.map { preferences -> preferences[SESSION_ID] }.distinctUntilChanged()

    suspend fun saveSessionCredentials(sessionId: String, tokens: TokenPair) {
        editPreferences { preferences ->
            preferences[SESSION_ID] = sessionId
            preferences[ACCESS_TOKEN] = tokens.accessToken
            preferences[REFRESH_TOKEN] = tokens.refreshToken
        }
    }

    suspend fun getSessionTokens(sessionId: String): TokenPair? {
        val preferences = readPreferences()
        if (preferences[SESSION_ID] != sessionId) return null

        val accessToken = preferences[ACCESS_TOKEN]
        val refreshToken = preferences[REFRESH_TOKEN]
        if (accessToken.isNullOrEmpty() || refreshToken.isNullOrEmpty()) throw DataAccessException()

        return TokenPair(accessToken, refreshToken)
    }

    /**
     * Atomically saves new tokens only if the stored session and tokens match [sessionId] and [expectedTokens].
     *
     * Returns false without saving when either differs.
     */
    suspend fun saveSessionTokens(
        sessionId: String,
        expectedTokens: TokenPair,
        newTokens: TokenPair
    ): Boolean {
        var saved = false
        editPreferences { preferences ->
            if (preferences.matchesSessionAndTokens(sessionId, expectedTokens)) {
                preferences[ACCESS_TOKEN] = newTokens.accessToken
                preferences[REFRESH_TOKEN] = newTokens.refreshToken
                saved = true
            }
        }
        return saved
    }

    /** Atomically clears credentials only if the stored session and tokens match [sessionId] and [expectedTokens]. */
    suspend fun clearSessionCredentials(sessionId: String, expectedTokens: TokenPair) {
        editPreferences { preferences ->
            if (preferences.matchesSessionAndTokens(sessionId, expectedTokens)) {
                preferences.remove(SESSION_ID)
                preferences.remove(ACCESS_TOKEN)
                preferences.remove(REFRESH_TOKEN)
            }
        }
    }

    suspend fun clearSessionCredentials() {
        editPreferences { preferences ->
            preferences.remove(SESSION_ID)
            preferences.remove(ACCESS_TOKEN)
            preferences.remove(REFRESH_TOKEN)
        }
    }

    private suspend fun readPreferences(): Preferences = try {
        dataStore.data.first()
    } catch (_: IOException) {
        throw DataAccessException()
    }

    private suspend fun editPreferences(transform: suspend (MutablePreferences) -> Unit) {
        try {
            dataStore.edit(transform)
        } catch (_: IOException) {
            throw DataAccessException()
        }
    }

    private fun Preferences.matchesSessionAndTokens(sessionId: String, tokens: TokenPair) =
        this[SESSION_ID] == sessionId &&
            this[ACCESS_TOKEN] == tokens.accessToken &&
            this[REFRESH_TOKEN] == tokens.refreshToken

    private companion object {
        val SESSION_ID = stringPreferencesKey("session_id")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    }
}
