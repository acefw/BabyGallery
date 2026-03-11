package com.babygallery.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "baby_gallery_prefs")

class MediaPreferences(private val context: Context) {

    companion object {
        private val MEDIA_URIS_KEY = stringPreferencesKey("media_uris")
        private val PIN_KEY = stringPreferencesKey("pin")
        private val LANGUAGE_KEY = stringPreferencesKey("language")
        private val SLIDESHOW_ENABLED_KEY = booleanPreferencesKey("slideshow_enabled")
        private val SLIDESHOW_INTERVAL_KEY = intPreferencesKey("slideshow_interval")
        private val LAST_VIEWED_PAGE_KEY = intPreferencesKey("last_viewed_page")
        private val FOLDERS_KEY = stringPreferencesKey("folders")
        private val SELECTED_FOLDER_ID_KEY = stringPreferencesKey("selected_folder_id")
        const val DEFAULT_PIN = "1234"
        const val LANGUAGE_SYSTEM = "system"
        const val DEFAULT_SLIDESHOW_INTERVAL = 5
    }

    // --- Folders ---

    fun getFolders(): Flow<List<Folder>> = context.dataStore.data.map { preferences ->
        val jsonString = preferences[FOLDERS_KEY]
        if (jsonString != null) {
            try {
                Json.decodeFromString<List<Folder>>(jsonString)
            } catch (_: Exception) {
                listOf(Folder(id = Folder.DEFAULT_ID, name = ""))
            }
        } else {
            // Migration: read old media_uris into default folder
            val oldJson = preferences[MEDIA_URIS_KEY] ?: "[]"
            val oldUris: List<String> = try {
                Json.decodeFromString(oldJson)
            } catch (_: Exception) {
                emptyList()
            }
            listOf(Folder(id = Folder.DEFAULT_ID, name = "", uriStrings = oldUris))
        }
    }

    suspend fun saveFolders(folders: List<Folder>) {
        val jsonString = Json.encodeToString(folders)
        context.dataStore.edit { preferences ->
            preferences[FOLDERS_KEY] = jsonString
        }
    }

    fun getSelectedFolderId(): Flow<String> = context.dataStore.data.map { preferences ->
        preferences[SELECTED_FOLDER_ID_KEY] ?: Folder.DEFAULT_ID
    }

    suspend fun saveSelectedFolderId(folderId: String) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_FOLDER_ID_KEY] = folderId
        }
    }

    // --- Legacy Media URIs (kept for migration) ---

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

    // --- PIN ---

    fun getPin(): Flow<String> = context.dataStore.data.map { preferences ->
        preferences[PIN_KEY] ?: DEFAULT_PIN
    }

    suspend fun savePin(pin: String) {
        context.dataStore.edit { preferences ->
            preferences[PIN_KEY] = pin
        }
    }

    // --- Language ---

    fun getLanguage(): Flow<String> = context.dataStore.data.map { preferences ->
        preferences[LANGUAGE_KEY] ?: LANGUAGE_SYSTEM
    }

    suspend fun saveLanguage(language: String) {
        context.dataStore.edit { preferences ->
            preferences[LANGUAGE_KEY] = language
        }
    }

    // --- Slideshow ---

    fun getSlideshowEnabled(): Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[SLIDESHOW_ENABLED_KEY] ?: false
    }

    suspend fun saveSlideshowEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SLIDESHOW_ENABLED_KEY] = enabled
        }
    }

    fun getSlideshowInterval(): Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[SLIDESHOW_INTERVAL_KEY] ?: DEFAULT_SLIDESHOW_INTERVAL
    }

    suspend fun saveSlideshowInterval(seconds: Int) {
        context.dataStore.edit { preferences ->
            preferences[SLIDESHOW_INTERVAL_KEY] = seconds
        }
    }

    // --- Last Viewed Page ---

    fun getLastViewedPage(): Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[LAST_VIEWED_PAGE_KEY] ?: 0
    }

    suspend fun saveLastViewedPage(page: Int) {
        context.dataStore.edit { preferences ->
            preferences[LAST_VIEWED_PAGE_KEY] = page
        }
    }
}
