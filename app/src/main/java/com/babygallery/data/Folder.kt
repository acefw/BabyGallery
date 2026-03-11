package com.babygallery.data

import kotlinx.serialization.Serializable

@Serializable
data class Folder(
    val id: String,
    val name: String,
    val uriStrings: List<String> = emptyList()
) {
    companion object {
        const val DEFAULT_ID = "default"
    }
}
