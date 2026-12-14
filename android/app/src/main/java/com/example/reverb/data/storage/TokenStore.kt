package com.example.reverb.data.storage

import android.content.Context
import android.util.Log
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
            Log.w("TokenStore", "Unable to save tokens.")
            throw DataAccessException()
        }
    }

    suspend fun getAccessToken(): String {
        val accessToken = try {
            dataStore.data.first()[ACCESS_TOKEN]
        } catch (_: IOException) {
            Log.w("TokenStore", "Unable to read stored access token.")
            throw DataAccessException()
        }
        return checkNotNull(accessToken) {
            "An access token is required."
        }
    }

    private companion object {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    }
}
