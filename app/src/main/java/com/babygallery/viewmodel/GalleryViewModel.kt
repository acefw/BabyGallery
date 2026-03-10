package com.babygallery.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.babygallery.data.MediaPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class GalleryViewModel(application: Application) : AndroidViewModel(application) {

    private val mediaPreferences = MediaPreferences(application)

    private val _mediaUris = MutableStateFlow<List<Uri>>(emptyList())
    val mediaUris: StateFlow<List<Uri>> = _mediaUris.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        viewModelScope.launch {
            val uris = mediaPreferences.getMediaUris().first()
            val validUris = uris.filter { uri -> isUriAccessible(uri) }
            val sortedUris = sortUrisByDate(validUris)
            _mediaUris.value = sortedUris
            if (sortedUris.map { it.toString() } != uris.map { it.toString() }) {
                mediaPreferences.saveMediaUris(sortedUris)
            }
            _isLoading.value = false
        }
    }

    fun addMediaUris(uris: List<Uri>) {
        viewModelScope.launch {
            val current = _mediaUris.value.toMutableList()
            val newUris = uris.filter { it !in current }
            // Take persistable permission for each new URI
            newUris.forEach { uri ->
                try {
                    getApplication<Application>().contentResolver.takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                    // Photo picker may not always grant persistable permissions
                }
            }
            current.addAll(newUris)
            _mediaUris.value = current
            mediaPreferences.saveMediaUris(current)
        }
    }

    fun removeMediaUri(uri: Uri) {
        viewModelScope.launch {
            val current = _mediaUris.value.toMutableList()
            current.remove(uri)
            _mediaUris.value = current
            mediaPreferences.saveMediaUris(current)
            try {
                getApplication<Application>().contentResolver.releasePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) { }
        }
    }

    fun replaceMediaUris(uris: List<Uri>) {
        viewModelScope.launch {
            _mediaUris.value = uris
            mediaPreferences.saveMediaUris(uris)
        }
    }

    fun getPin() = mediaPreferences.getPin()

    fun savePin(pin: String) {
        viewModelScope.launch {
            mediaPreferences.savePin(pin)
        }
    }

    private fun sortUrisByDate(uris: List<Uri>): List<Uri> {
        val app = getApplication<Application>()
        return uris.sortedByDescending { uri ->
            try {
                app.contentResolver.query(
                    uri,
                    arrayOf(MediaStore.MediaColumns.DATE_ADDED),
                    null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getLong(0) else 0L
                } ?: 0L
            } catch (_: Exception) { 0L }
        }
    }

    private fun isUriAccessible(uri: Uri): Boolean {
        return try {
            getApplication<Application>().contentResolver.openInputStream(uri)?.close()
            true
        } catch (e: Exception) {
            false
        }
    }
}
