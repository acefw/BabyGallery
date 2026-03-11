package com.babygallery.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.babygallery.data.Folder
import com.babygallery.data.MediaPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class GalleryViewModel(application: Application) : AndroidViewModel(application) {

    private val mediaPreferences = MediaPreferences(application)

    private val _folders = MutableStateFlow<List<Folder>>(emptyList())
    val folders: StateFlow<List<Folder>> = _folders.asStateFlow()

    private val _selectedFolderId = MutableStateFlow(Folder.DEFAULT_ID)
    val selectedFolderId: StateFlow<String> = _selectedFolderId.asStateFlow()

    // mediaUris is derived from the selected folder
    val mediaUris: StateFlow<List<Uri>> = combine(_folders, _selectedFolderId) { folders, folderId ->
        val folder = folders.find { it.id == folderId } ?: folders.find { it.id == Folder.DEFAULT_ID }
        folder?.uriStrings?.map { Uri.parse(it) } ?: emptyList()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        viewModelScope.launch {
            val loadedFolders = mediaPreferences.getFolders().first()
            val selectedId = mediaPreferences.getSelectedFolderId().first()

            _folders.value = loadedFolders
            _selectedFolderId.value = if (loadedFolders.any { it.id == selectedId }) selectedId else Folder.DEFAULT_ID

            // Persist folders (important for migration from old format)
            mediaPreferences.saveFolders(loadedFolders)
            _isLoading.value = false

            // Validate URIs in background
            withContext(Dispatchers.IO) {
                var changed = false
                val validatedFolders = loadedFolders.map { folder ->
                    val validUris = folder.uriStrings.filter { uriString ->
                        isUriAccessible(Uri.parse(uriString))
                    }
                    if (validUris.size != folder.uriStrings.size) {
                        changed = true
                        folder.copy(uriStrings = validUris)
                    } else {
                        folder
                    }
                }
                if (changed) {
                    _folders.value = validatedFolders
                    mediaPreferences.saveFolders(validatedFolders)
                }
            }
        }
    }

    // --- Folder Management ---

    fun selectFolder(folderId: String) {
        _selectedFolderId.value = folderId
        viewModelScope.launch {
            mediaPreferences.saveSelectedFolderId(folderId)
            mediaPreferences.saveLastViewedPage(0)
        }
    }

    fun addFolder(name: String) {
        viewModelScope.launch {
            val newFolder = Folder(id = UUID.randomUUID().toString(), name = name)
            val updated = _folders.value + newFolder
            _folders.value = updated
            mediaPreferences.saveFolders(updated)
        }
    }

    fun renameFolder(folderId: String, newName: String) {
        viewModelScope.launch {
            val updated = _folders.value.map { folder ->
                if (folder.id == folderId) folder.copy(name = newName) else folder
            }
            _folders.value = updated
            mediaPreferences.saveFolders(updated)
        }
    }

    fun deleteFolder(folderId: String) {
        if (folderId == Folder.DEFAULT_ID) return
        viewModelScope.launch {
            val folderToDelete = _folders.value.find { it.id == folderId } ?: return@launch
            val otherFolderUris = _folders.value
                .filter { it.id != folderId }
                .flatMap { it.uriStrings }
                .toSet()

            // Release permissions for URIs not referenced by other folders
            folderToDelete.uriStrings.forEach { uriString ->
                if (uriString !in otherFolderUris) {
                    try {
                        getApplication<Application>().contentResolver.releasePersistableUriPermission(
                            Uri.parse(uriString), Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: SecurityException) { }
                }
            }

            val updated = _folders.value.filter { it.id != folderId }
            _folders.value = updated
            mediaPreferences.saveFolders(updated)

            if (_selectedFolderId.value == folderId) {
                selectFolder(Folder.DEFAULT_ID)
            }
        }
    }

    // --- Media in Folder ---

    fun addMediaUris(uris: List<Uri>) {
        viewModelScope.launch {
            val folderId = _selectedFolderId.value
            val currentFolder = _folders.value.find { it.id == folderId } ?: return@launch
            val currentUriStrings = currentFolder.uriStrings.toSet()
            val newUris = uris.filter { it.toString() !in currentUriStrings }

            newUris.forEach { uri ->
                try {
                    getApplication<Application>().contentResolver.takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) { }
            }

            val updatedUriStrings = currentFolder.uriStrings + newUris.map { it.toString() }
            val updated = _folders.value.map { folder ->
                if (folder.id == folderId) folder.copy(uriStrings = updatedUriStrings) else folder
            }
            _folders.value = updated
            mediaPreferences.saveFolders(updated)
        }
    }

    fun removeMediaUri(uri: Uri) {
        viewModelScope.launch {
            val folderId = _selectedFolderId.value
            val uriString = uri.toString()

            val updated = _folders.value.map { folder ->
                if (folder.id == folderId) {
                    folder.copy(uriStrings = folder.uriStrings.filter { it != uriString })
                } else folder
            }
            _folders.value = updated
            mediaPreferences.saveFolders(updated)

            // Release permission if no folder references this URI
            val stillReferenced = updated.any { uriString in it.uriStrings }
            if (!stillReferenced) {
                try {
                    getApplication<Application>().contentResolver.releasePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) { }
            }
        }
    }

    fun replaceMediaUris(uris: List<Uri>) {
        viewModelScope.launch {
            val folderId = _selectedFolderId.value
            val newUriStrings = uris.map { it.toString() }

            // Take permissions for new URIs
            uris.forEach { uri ->
                try {
                    getApplication<Application>().contentResolver.takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) { }
            }

            val updated = _folders.value.map { folder ->
                if (folder.id == folderId) folder.copy(uriStrings = newUriStrings) else folder
            }
            _folders.value = updated
            mediaPreferences.saveFolders(updated)
        }
    }

    fun clearAllMediaUris() {
        viewModelScope.launch {
            val folderId = _selectedFolderId.value
            val currentFolder = _folders.value.find { it.id == folderId } ?: return@launch

            val updated = _folders.value.map { folder ->
                if (folder.id == folderId) folder.copy(uriStrings = emptyList()) else folder
            }

            // Release permissions for URIs not referenced by other folders
            val otherFolderUris = updated.filter { it.id != folderId }.flatMap { it.uriStrings }.toSet()
            currentFolder.uriStrings.forEach { uriString ->
                if (uriString !in otherFolderUris) {
                    try {
                        getApplication<Application>().contentResolver.releasePersistableUriPermission(
                            Uri.parse(uriString), Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: SecurityException) { }
                }
            }

            _folders.value = updated
            mediaPreferences.saveFolders(updated)
        }
    }

    // --- PIN ---
    fun getPin() = mediaPreferences.getPin()
    fun savePin(pin: String) { viewModelScope.launch { mediaPreferences.savePin(pin) } }

    // --- Language ---
    fun getLanguage() = mediaPreferences.getLanguage()
    fun saveLanguage(language: String) { viewModelScope.launch { mediaPreferences.saveLanguage(language) } }

    // --- Slideshow ---
    fun getSlideshowEnabled() = mediaPreferences.getSlideshowEnabled()
    fun saveSlideshowEnabled(enabled: Boolean) { viewModelScope.launch { mediaPreferences.saveSlideshowEnabled(enabled) } }
    fun getSlideshowInterval() = mediaPreferences.getSlideshowInterval()
    fun saveSlideshowInterval(seconds: Int) { viewModelScope.launch { mediaPreferences.saveSlideshowInterval(seconds) } }

    // --- Last Viewed Page ---
    fun getLastViewedPage() = mediaPreferences.getLastViewedPage()
    fun saveLastViewedPage(page: Int) { viewModelScope.launch { mediaPreferences.saveLastViewedPage(page) } }

    private fun isUriAccessible(uri: Uri): Boolean {
        return try {
            getApplication<Application>().contentResolver.openInputStream(uri)?.close()
            true
        } catch (e: Exception) {
            false
        }
    }
}
