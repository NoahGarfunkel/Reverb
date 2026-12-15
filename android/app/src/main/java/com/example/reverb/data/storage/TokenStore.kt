package com.example.reverb.data.storage

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.reverb.data.DataAccessException
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenStore @Inject constructor(@ApplicationContext context: Context) {
    private val dataStore = PreferenceDataStoreFactory.create {
        File(context.noBackupFilesDir, "tokens.preferences_pb")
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

    suspend fun getAccessToken(): String {
        val accessToken = try {
            dataStore.data.first()[ACCESS_TOKEN]
        } catch (_: IOException) {
            throw DataAccessException()
        }
        return checkNotNull(accessToken) {
            "An access token is required."
        }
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
