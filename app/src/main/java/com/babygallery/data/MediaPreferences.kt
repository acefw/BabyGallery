package com.babygallery.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "baby_gallery_prefs")

class MediaPreferences(private val context: Context) {

    companion object {
        private val MEDIA_URIS_KEY = stringPreferencesKey("media_uris")
        private val PIN_KEY = stringPreferencesKey("pin")
        const val DEFAULT_PIN = "1234"
    }

    fun getMediaUris(): Flow<List<Uri>> = context.dataStore.data.map { preferences ->
        val jsonString = preferences[MEDIA_URIS_KEY] ?: "[]"
        try {
            val uriStrings: List<String> = Json.decodeFromString(jsonString)
            uriStrings.map { Uri.parse(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun saveMediaUris(uris: List<Uri>) {
        val uriStrings = uris.map { it.toString() }
        val jsonString = Json.encodeToString(uriStrings)
        context.dataStore.edit { preferences ->
            preferences[MEDIA_URIS_KEY] = jsonString
        }
    }

    fun getPin(): Flow<String> = context.dataStore.data.map { preferences ->
        preferences[PIN_KEY] ?: DEFAULT_PIN
    }

    suspend fun savePin(pin: String) {
        context.dataStore.edit { preferences ->
            preferences[PIN_KEY] = pin
        }
    }
}
