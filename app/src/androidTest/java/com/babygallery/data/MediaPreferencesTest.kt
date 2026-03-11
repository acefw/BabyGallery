package com.babygallery.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaPreferencesTest {

    private lateinit var prefs: MediaPreferences

    // Save originals to restore after test
    private var originalPin: String = MediaPreferences.DEFAULT_PIN
    private var originalLanguage: String = MediaPreferences.LANGUAGE_SYSTEM
    private var originalSlideshowEnabled: Boolean = false
    private var originalSlideshowInterval: Int = MediaPreferences.DEFAULT_SLIDESHOW_INTERVAL
    private var originalLastViewedPage: Int = 0
    private var originalSelectedFolderId: String = Folder.DEFAULT_ID

    @Before
    fun setup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        prefs = MediaPreferences(context)
        // Save current values
        originalPin = prefs.getPin().first()
        originalLanguage = prefs.getLanguage().first()
        originalSlideshowEnabled = prefs.getSlideshowEnabled().first()
        originalSlideshowInterval = prefs.getSlideshowInterval().first()
        originalLastViewedPage = prefs.getLastViewedPage().first()
        originalSelectedFolderId = prefs.getSelectedFolderId().first()
    }

    @After
    fun cleanup() = runBlocking {
        // Restore original values
        prefs.savePin(originalPin)
        prefs.saveLanguage(originalLanguage)
        prefs.saveSlideshowEnabled(originalSlideshowEnabled)
        prefs.saveSlideshowInterval(originalSlideshowInterval)
        prefs.saveLastViewedPage(originalLastViewedPage)
        prefs.saveSelectedFolderId(originalSelectedFolderId)
    }

    @Test
    fun defaultPinConstant() {
        assertEquals("1234", MediaPreferences.DEFAULT_PIN)
    }

    @Test
    fun defaultLanguageConstant() {
        assertEquals("system", MediaPreferences.LANGUAGE_SYSTEM)
    }

    @Test
    fun defaultSlideshowIntervalConstant() {
        assertEquals(5, MediaPreferences.DEFAULT_SLIDESHOW_INTERVAL)
    }

    @Test
    fun savePinAndRead() = runTest {
        prefs.savePin("9999")
        val pin = prefs.getPin().first()
        assertEquals("9999", pin)
    }

    @Test
    fun saveLanguageAndRead() = runTest {
        prefs.saveLanguage("ko")
        val lang = prefs.getLanguage().first()
        assertEquals("ko", lang)
    }

    @Test
    fun saveSlideshowEnabledAndRead() = runTest {
        prefs.saveSlideshowEnabled(true)
        val enabled = prefs.getSlideshowEnabled().first()
        assertTrue(enabled)
    }

    @Test
    fun saveSlideshowIntervalAndRead() = runTest {
        prefs.saveSlideshowInterval(30)
        val interval = prefs.getSlideshowInterval().first()
        assertEquals(30, interval)
    }

    @Test
    fun saveLastViewedPageAndRead() = runTest {
        prefs.saveLastViewedPage(7)
        val page = prefs.getLastViewedPage().first()
        assertEquals(7, page)
    }

    @Test
    fun saveFoldersAndRead() = runTest {
        val folders = listOf(
            Folder(id = Folder.DEFAULT_ID, name = "", uriStrings = listOf("uri1")),
            Folder(id = "custom", name = "Custom Folder", uriStrings = listOf("uri2"))
        )
        prefs.saveFolders(folders)
        val loaded = prefs.getFolders().first()
        assertEquals(2, loaded.size)
        assertEquals(Folder.DEFAULT_ID, loaded[0].id)
        assertEquals("Custom Folder", loaded[1].name)
        assertEquals(listOf("uri2"), loaded[1].uriStrings)
    }

    @Test
    fun saveSelectedFolderIdAndRead() = runTest {
        prefs.saveSelectedFolderId("my-folder")
        val id = prefs.getSelectedFolderId().first()
        assertEquals("my-folder", id)
    }
}
