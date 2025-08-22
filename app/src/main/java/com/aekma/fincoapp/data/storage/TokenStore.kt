package com.aekma.fincoapp.data.storage

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import com.google.gson.Gson
import com.aekma.fincoapp.data.network.dto.Profile

private val Context.dataStore by preferencesDataStore(name = "auth_store")

class TokenStore(private val context: Context) {
    companion object {
        private val TOKEN_KEY = stringPreferencesKey("auth_token")
    private val PROFILE_KEY = stringPreferencesKey("profile_json")
    }

    suspend fun saveToken(token: String) {
        context.dataStore.edit { prefs ->
            prefs[TOKEN_KEY] = token
        }
    }

    suspend fun getToken(): String? {
        val prefs = context.dataStore.data.first()
        return prefs[TOKEN_KEY]
    }

    suspend fun clear() {
        context.dataStore.edit {
            it.remove(TOKEN_KEY)
            it.remove(PROFILE_KEY)
        }
    }

    suspend fun saveProfile(profile: Profile) {
        val json = Gson().toJson(profile)
        context.dataStore.edit { prefs ->
            prefs[PROFILE_KEY] = json
        }
    }

    suspend fun getProfile(): Profile? {
        val prefs = context.dataStore.data.first()
        val json = prefs[PROFILE_KEY] ?: return null
        return try { Gson().fromJson(json, Profile::class.java) } catch (_: Exception) { null }
    }
}
