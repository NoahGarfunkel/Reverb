package com.example.reverb.data.storage

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.model.TokenPair
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.io.IOException
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenStore @Inject constructor(@ApplicationContext context: Context) {
    private val dataStore = PreferenceDataStoreFactory.create {
        File(context.noBackupFilesDir, "tokens.preferences_pb")
    }

    val hasAccessToken: Flow<Boolean> = dataStore.data
        .map { preferences -> !preferences[ACCESS_TOKEN].isNullOrEmpty() }
        .catch { exception ->
            if (exception is IOException) throw DataAccessException()
            throw exception
        }

    suspend fun save(accessToken: String, refreshToken: String) {
        try {
            dataStore.edit { preferences ->
                preferences[ACCESS_TOKEN] = accessToken
                preferences[REFRESH_TOKEN] = refreshToken
            }
        } catch (_: IOException) {
            throw DataAccessException()
        }
    }

    suspend fun getTokens(): TokenPair? {
        val preferences = try {
            dataStore.data.first()
        } catch (_: IOException) {
            throw DataAccessException()
        }

        val accessToken = preferences[ACCESS_TOKEN]
        val refreshToken = preferences[REFRESH_TOKEN]

        if (accessToken == null && refreshToken == null) return null

        return TokenPair(
            accessToken ?: throw DataAccessException(),
            refreshToken ?: throw DataAccessException()
        )
    }

    suspend fun clearIfTokensMatch(expectedTokens: TokenPair): Boolean {
        var updated = false
        try {
            dataStore.edit { preferences ->
                if (preferences[ACCESS_TOKEN] == expectedTokens.accessToken &&
                    preferences[REFRESH_TOKEN] == expectedTokens.refreshToken
                ) {
                    preferences.remove(ACCESS_TOKEN)
                    preferences.remove(REFRESH_TOKEN)
                    updated = true
                }
            }
        } catch (_: IOException) {
            throw DataAccessException()
        }
        return updated
    }

    suspend fun saveIfTokensMatch(expectedTokens: TokenPair, newTokens: TokenPair): Boolean {
        var updated = false
        try {
            dataStore.edit { preferences ->
                if (preferences[ACCESS_TOKEN] == expectedTokens.accessToken &&
                    preferences[REFRESH_TOKEN] == expectedTokens.refreshToken
                ) {
                    preferences[ACCESS_TOKEN] = newTokens.accessToken
                    preferences[REFRESH_TOKEN] = newTokens.refreshToken
                    updated = true
                }
            }
        } catch (_: IOException) {
            throw DataAccessException()
        }
        return updated
    }

    suspend fun clear() {
        try {
            dataStore.edit { preferences ->
                preferences.remove(ACCESS_TOKEN)
                preferences.remove(REFRESH_TOKEN)
            }
        } catch (_: IOException) {
            throw DataAccessException()
        }
    }

    private companion object {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    }
}
