package com.babygallery.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class FolderTest {

    @Test
    fun defaultIdConstant() {
        assertEquals("default", Folder.DEFAULT_ID)
    }

    @Test
    fun creationWithDefaultUriStrings() {
        val folder = Folder(id = "test", name = "Test Folder")
        assertEquals("test", folder.id)
        assertEquals("Test Folder", folder.name)
        assertEquals(emptyList<String>(), folder.uriStrings)
    }

    @Test
    fun creationWithUriStrings() {
        val uris = listOf("content://media/1", "content://media/2")
        val folder = Folder(id = "test", name = "Test", uriStrings = uris)
        assertEquals(2, folder.uriStrings.size)
        assertEquals("content://media/1", folder.uriStrings[0])
        assertEquals("content://media/2", folder.uriStrings[1])
    }

    @Test
    fun serializationRoundtrip() {
        val folder = Folder(id = "abc", name = "My Folder", uriStrings = listOf("uri1", "uri2"))
        val json = Json.encodeToString(folder)
        val decoded = Json.decodeFromString<Folder>(json)
        assertEquals(folder, decoded)
    }

    @Test
    fun listSerializationRoundtrip() {
        val folders = listOf(
            Folder(id = Folder.DEFAULT_ID, name = "", uriStrings = listOf("uri1")),
            Folder(id = "custom", name = "Custom", uriStrings = listOf("uri2", "uri3"))
        )
        val json = Json.encodeToString(folders)
        val decoded = Json.decodeFromString<List<Folder>>(json)
        assertEquals(folders, decoded)
    }

    @Test
    fun emptyListSerialization() {
        val folders = emptyList<Folder>()
        val json = Json.encodeToString(folders)
        val decoded = Json.decodeFromString<List<Folder>>(json)
        assertEquals(folders, decoded)
    }

    @Test
    fun copyModifiesName() {
        val original = Folder(id = "1", name = "Original", uriStrings = listOf("a", "b"))
        val renamed = original.copy(name = "Renamed")
        assertEquals("Renamed", renamed.name)
        assertEquals(original.id, renamed.id)
        assertEquals(original.uriStrings, renamed.uriStrings)
    }

    @Test
    fun copyModifiesUris() {
        val original = Folder(id = "1", name = "Test", uriStrings = listOf("a", "b", "c"))
        val modified = original.copy(uriStrings = original.uriStrings.filter { it != "b" })
        assertEquals(listOf("a", "c"), modified.uriStrings)
    }

    @Test
    fun deserializationFromJsonString() {
        val json = """{"id":"test-id","name":"Test Name","uriStrings":["uri1","uri2"]}"""
        val folder = Json.decodeFromString<Folder>(json)
        assertEquals("test-id", folder.id)
        assertEquals("Test Name", folder.name)
        assertEquals(2, folder.uriStrings.size)
    }

    @Test
    fun deserializationMissingUrisDefaultsToEmpty() {
        val json = """{"id":"test","name":"Test"}"""
        val folder = Json.decodeFromString<Folder>(json)
        assertEquals(emptyList<String>(), folder.uriStrings)
    }

    @Test
    fun equality() {
        val f1 = Folder(id = "1", name = "Test", uriStrings = listOf("a"))
        val f2 = Folder(id = "1", name = "Test", uriStrings = listOf("a"))
        assertEquals(f1, f2)
    }

    @Test
    fun inequality() {
        val f1 = Folder(id = "1", name = "Test", uriStrings = listOf("a"))
        val f2 = Folder(id = "2", name = "Test", uriStrings = listOf("a"))
        assertNotEquals(f1, f2)
    }

    @Test
    fun emptyNameAllowed() {
        val folder = Folder(id = Folder.DEFAULT_ID, name = "")
        assertEquals("", folder.name)
    }

    @Test
    fun unicodeFolderName() {
        val folder = Folder(id = "kr", name = "아기 사진")
        val json = Json.encodeToString(folder)
        val decoded = Json.decodeFromString<Folder>(json)
        assertEquals("아기 사진", decoded.name)
    }
}
