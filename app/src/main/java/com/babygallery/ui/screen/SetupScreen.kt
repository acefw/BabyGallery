package com.babygallery.ui.screen

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.babygallery.R
import com.babygallery.data.Folder
import com.babygallery.ui.component.MediaThumbnail
import com.babygallery.viewmodel.GalleryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    viewModel: GalleryViewModel,
    onStartBabyView: () -> Unit,
    onNavigateToPicker: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val mediaUris by viewModel.mediaUris.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val selectedFolderId by viewModel.selectedFolderId.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val noMediaText = stringResource(R.string.no_media_toast)
    var showClearAllDialog by remember { mutableStateOf(false) }
    var showAddFolderDialog by remember { mutableStateOf(false) }
    var showRenameFolderDialog by remember { mutableStateOf<Folder?>(null) }
    var showDeleteFolderDialog by remember { mutableStateOf<Folder?>(null) }
    var folderMenuTarget by remember { mutableStateOf<Folder?>(null) }

    val defaultFolderName = stringResource(R.string.folder_default)

    // Pre-compute video flags off the UI thread (incremental: only check new URIs)
    var videoFlags by remember { mutableStateOf<Map<Uri, Boolean>>(emptyMap()) }
    LaunchedEffect(mediaUris) {
        val newUris = mediaUris.filter { it !in videoFlags }
        if (newUris.isNotEmpty()) {
            val newFlags = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                newUris.associateWith { uri ->
                    context.contentResolver.getType(uri)?.startsWith("video/") == true
                }
            }
            videoFlags = videoFlags + newFlags
        }
    }

    // Scroll-aware image loading: skip I/O during fast scroll
    // 이미 로드된 URI는 스크롤 중에도 캐시에서 표시
    val gridState = rememberLazyGridState()
    val isScrolling by remember { derivedStateOf { gridState.isScrollInProgress } }
    val loadedUris = remember { mutableSetOf<Uri>() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.setup_title)) },
                actions = {
                    if (mediaUris.isNotEmpty()) {
                        IconButton(onClick = { showClearAllDialog = true }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(R.string.clear_all))
                        }
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToPicker,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_media))
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Folder chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                folders.forEach { folder ->
                    val displayName = if (folder.id == Folder.DEFAULT_ID) {
                        defaultFolderName
                    } else {
                        folder.name
                    }
                    val count = folder.uriStrings.size

                    Box {
                        FilterChip(
                            selected = folder.id == selectedFolderId,
                            onClick = {
                                if (folder.id == selectedFolderId && folder.id != Folder.DEFAULT_ID) {
                                    folderMenuTarget = folder
                                } else {
                                    viewModel.selectFolder(folder.id)
                                }
                            },
                            label = {
                                Text(
                                    if (count > 0) "$displayName ($count)" else displayName,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )

                        // Context menu for non-default folders
                        if (folderMenuTarget?.id == folder.id) {
                            DropdownMenu(
                                expanded = true,
                                onDismissRequest = { folderMenuTarget = null }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.folder_rename)) },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                    onClick = {
                                        showRenameFolderDialog = folder
                                        folderMenuTarget = null
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.folder_delete)) },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                    onClick = {
                                        showDeleteFolderDialog = folder
                                        folderMenuTarget = null
                                    }
                                )
                            }
                        }
                    }
                }

                // Add folder chip
                FilterChip(
                    selected = false,
                    onClick = { showAddFolderDialog = true },
                    label = { Icon(Icons.Default.CreateNewFolder, contentDescription = stringResource(R.string.folder_add), modifier = Modifier.size(18.dp)) },
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                )
            }

            if (mediaUris.isEmpty()) {
                // Empty state
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(80.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.empty_media_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.empty_media_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Selected count info
                Text(
                    text = stringResource(R.string.current_selected_count, mediaUris.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )

                // Media grid
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(mediaUris, key = { _, uri -> uri.toString() }) { index, uri ->
                        val isVideo = videoFlags[uri] ?: false

                        MediaThumbnail(
                            uri = uri,
                            isVideo = isVideo,
                            index = index,
                            onRemove = { viewModel.removeMediaUri(uri) },
                            onClick = {
                                viewModel.saveLastViewedPage(index)
                                onStartBabyView()
                            },
                            loadImage = !isScrolling || uri in loadedUris,
                            onImageLoaded = { loadedUris.add(uri) },
                            modifier = Modifier.aspectRatio(1f)
                        )
                    }
                }

                // Start button
                Button(
                    onClick = {
                        if (mediaUris.isNotEmpty()) {
                            onStartBabyView()
                        } else {
                            Toast.makeText(context, noMediaText, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.start_baby_view_count, mediaUris.size),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }

    // Clear all dialog
    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text(stringResource(R.string.clear_all_confirm_title)) },
            text = { Text(stringResource(R.string.clear_all_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllMediaUris()
                    showClearAllDialog = false
                }) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Add folder dialog
    if (showAddFolderDialog) {
        FolderNameDialog(
            title = stringResource(R.string.folder_add),
            initialName = "",
            onDismiss = { showAddFolderDialog = false },
            onConfirm = { name ->
                viewModel.addFolder(name)
                showAddFolderDialog = false
            }
        )
    }

    // Rename folder dialog
    showRenameFolderDialog?.let { folder ->
        FolderNameDialog(
            title = stringResource(R.string.folder_rename),
            initialName = folder.name,
            onDismiss = { showRenameFolderDialog = null },
            onConfirm = { name ->
                viewModel.renameFolder(folder.id, name)
                showRenameFolderDialog = null
            }
        )
    }

    // Delete folder dialog
    showDeleteFolderDialog?.let { folder ->
        AlertDialog(
            onDismissRequest = { showDeleteFolderDialog = null },
            title = { Text(stringResource(R.string.folder_delete_confirm_title)) },
            text = { Text(stringResource(R.string.folder_delete_confirm_message, folder.name)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteFolder(folder.id)
                    showDeleteFolderDialog = null
                }) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteFolderDialog = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun FolderNameDialog(
    title: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.folder_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim()) },
                enabled = name.trim().isNotEmpty()
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
