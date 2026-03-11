package com.babygallery.ui.screen

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.babygallery.R

private data class OssLibrary(
    val name: String,
    val description: String,
    val url: String,
    val license: String
)

private val libraries = listOf(
    OssLibrary(
        name = "Jetpack Compose",
        description = "Android's modern toolkit for building native UI",
        url = "https://developer.android.com/jetpack/compose",
        license = "Apache License 2.0"
    ),
    OssLibrary(
        name = "AndroidX (Core, Lifecycle, Navigation, DataStore)",
        description = "Android Jetpack libraries for app development",
        url = "https://developer.android.com/jetpack",
        license = "Apache License 2.0"
    ),
    OssLibrary(
        name = "Material3",
        description = "Material Design 3 components for Compose",
        url = "https://m3.material.io/",
        license = "Apache License 2.0"
    ),
    OssLibrary(
        name = "Coil",
        description = "Image loading library for Android backed by Kotlin Coroutines",
        url = "https://coil-kt.github.io/coil/",
        license = "Apache License 2.0"
    ),
    OssLibrary(
        name = "Media3 / ExoPlayer",
        description = "Media playback library for Android",
        url = "https://developer.android.com/media/media3",
        license = "Apache License 2.0"
    ),
    OssLibrary(
        name = "Kotlin Serialization",
        description = "Kotlin multiplatform serialization library",
        url = "https://github.com/Kotlin/kotlinx.serialization",
        license = "Apache License 2.0"
    ),
    OssLibrary(
        name = "AppCompat",
        description = "Backward-compatible versions of Android framework APIs",
        url = "https://developer.android.com/jetpack/androidx/releases/appcompat",
        license = "Apache License 2.0"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OssLicensesScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.oss_licenses_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.oss_all_apache),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            items(libraries) { lib ->
                OssLibraryItem(lib)
                Spacer(modifier = Modifier.height(8.dp))
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun OssLibraryItem(library: OssLibrary) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = library.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = library.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = library.license,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = library.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                )
            }
        }
    }
}
