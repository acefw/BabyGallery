package com.babygallery.ui.screen

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Size
import com.babygallery.R

data class DeviceMedia(
    val uri: Uri,
    val isVideo: Boolean,
    val displayName: String = "",
    val size: Long = 0,
    val dateAdded: Long = 0
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaPickerScreen(
    alreadySelectedUris: List<Uri>,
    onConfirm: (List<Uri>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var allMedia by remember { mutableStateOf<List<DeviceMedia>>(emptyList()) }
    val selectedUris = remember { mutableStateListOf<Uri>() }
    var hasPermission by remember { mutableStateOf(false) }
    var initialSelectionDone by remember { mutableStateOf(false) }
    var alreadyRegisteredUris by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    val gridState = rememberLazyGridState()
    val isScrolling by remember { derivedStateOf { gridState.isScrollInProgress } }
    val loadedPickerUris = remember { mutableSetOf<Uri>() }

    // For drag-select
    val currentAllMedia by rememberUpdatedState(allMedia)
    var dragSelectMode by remember { mutableStateOf(true) }
    val dragVisitedIndices = remember { mutableStateListOf<Int>() }

    // Permission handling
    val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasPermission = permissions.values.all { it }
    }

    LaunchedEffect(Unit) {
        hasPermission = requiredPermissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (!hasPermission) {
            permissionLauncher.launch(requiredPermissions)
        }
    }

    // Load all media from device
    LaunchedEffect(hasPermission) {
        if (!hasPermission) return@LaunchedEffect
        val mediaList = mutableListOf<DeviceMedia>()

        // Build matching keys for already-selected URIs (displayName:size)
        val alreadyKeys = mutableSetOf<String>()
        val alreadyUriStrings = alreadySelectedUris.map { it.toString() }.toSet()
        alreadySelectedUris.forEach { uri ->
            try {
                context.contentResolver.query(
                    uri,
                    arrayOf(MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE),
                    null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val name = cursor.getString(0) ?: ""
                        val sz = cursor.getLong(1)
                        if (name.isNotEmpty()) alreadyKeys.add("$name:$sz")
                    }
                }
            } catch (_: Exception) {}
        }

        // Query images
        val imageCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val imageProjection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_ADDED
        )

        context.contentResolver.query(
            imageCollection, imageProjection, null, null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(imageCollection, id)
                val name = cursor.getString(nameCol) ?: ""
                val size = cursor.getLong(sizeCol)
                val dateAdded = cursor.getLong(dateCol)
                mediaList.add(DeviceMedia(uri, isVideo = false, displayName = name, size = size, dateAdded = dateAdded))
            }
        }

        // Query videos
        val videoCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        val videoProjection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED
        )

        context.contentResolver.query(
            videoCollection, videoProjection, null, null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(videoCollection, id)
                val name = cursor.getString(nameCol) ?: ""
                val size = cursor.getLong(sizeCol)
                val dateAdded = cursor.getLong(dateCol)
                mediaList.add(DeviceMedia(uri, isVideo = true, displayName = name, size = size, dateAdded = dateAdded))
            }
        }

        // Sort combined list by date (newest first)
        val sortedMedia = mediaList.sortedByDescending { it.dateAdded }
        allMedia = sortedMedia

        // Set initial selection by matching URI string OR (displayName, size)
        if (!initialSelectionDone) {
            val matchingUris = sortedMedia.filter { media ->
                media.uri.toString() in alreadyUriStrings ||
                (media.displayName.isNotEmpty() && "${media.displayName}:${media.size}" in alreadyKeys)
            }.map { it.uri }
            selectedUris.clear()
            selectedUris.addAll(matchingUris)
            alreadyRegisteredUris = matchingUris.toSet()
            initialSelectionDone = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.select_media)) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (!hasPermission) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.permission_required),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.grant_permission_in_settings),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { permissionLauncher.launch(requiredPermissions) }) {
                            Text(stringResource(R.string.request_permission))
                        }
                    }
                }
            } else {
                // Info bar
                Text(
                    text = stringResource(R.string.selection_info, selectedUris.size),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )

                // Media grid with drag-to-select
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .weight(1f)
                        .pointerInput(Unit) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { offset ->
                                    dragVisitedIndices.clear()
                                    val index = gridState.layoutInfo.visibleItemsInfo.find { item ->
                                        offset.x >= item.offset.x &&
                                        offset.x < item.offset.x + item.size.width &&
                                        offset.y >= item.offset.y &&
                                        offset.y < item.offset.y + item.size.height
                                    }?.index
                                    if (index != null && index < currentAllMedia.size) {
                                        val media = currentAllMedia[index]
                                        dragSelectMode = media.uri !in selectedUris
                                        if (dragSelectMode) {
                                            if (media.uri !in selectedUris) selectedUris.add(media.uri)
                                        } else {
                                            selectedUris.remove(media.uri)
                                        }
                                        dragVisitedIndices.add(index)
                                    }
                                },
                                onDrag = { change, _ ->
                                    val pos = change.position
                                    val index = gridState.layoutInfo.visibleItemsInfo.find { item ->
                                        pos.x >= item.offset.x &&
                                        pos.x < item.offset.x + item.size.width &&
                                        pos.y >= item.offset.y &&
                                        pos.y < item.offset.y + item.size.height
                                    }?.index
                                    if (index != null && index < currentAllMedia.size && index !in dragVisitedIndices) {
                                        val media = currentAllMedia[index]
                                        if (dragSelectMode) {
                                            if (media.uri !in selectedUris) selectedUris.add(media.uri)
                                        } else {
                                            selectedUris.remove(media.uri)
                                        }
                                        dragVisitedIndices.add(index)
                                    }
                                },
                                onDragEnd = { dragVisitedIndices.clear() },
                                onDragCancel = { dragVisitedIndices.clear() }
                            )
                        },
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(allMedia, key = { it.uri.toString() }) { media ->
                        // derivedStateOf로 선택 상태 변경 시 해당 아이템만 리컴포지션
                        val isSelected by remember {
                            derivedStateOf { media.uri in selectedUris }
                        }
                        val isAlreadyAdded by remember {
                            derivedStateOf { media.uri in alreadyRegisteredUris }
                        }

                        MediaPickerItem(
                            media = media,
                            isSelected = isSelected,
                            isAlreadyAdded = isAlreadyAdded,
                            loadImage = !isScrolling || media.uri in loadedPickerUris,
                            onImageLoaded = { loadedPickerUris.add(media.uri) },
                            onClick = {
                                if (isSelected) {
                                    selectedUris.remove(media.uri)
                                } else {
                                    selectedUris.add(media.uri)
                                }
                            }
                        )
                    }
                }

                // Confirm button
                Button(
                    onClick = {
                        // Sort selected URIs by date (newest first)
                        val mediaMap = allMedia.associate { it.uri to it.dateAdded }
                        val sorted = selectedUris.sortedByDescending { mediaMap[it] ?: 0L }
                        onConfirm(sorted)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    enabled = selectedUris.isNotEmpty()
                ) {
                    Text(stringResource(R.string.confirm_selection, selectedUris.size))
                }
            }
        }
    }
}

@Composable
private fun MediaPickerItem(
    media: DeviceMedia,
    isSelected: Boolean,
    isAlreadyAdded: Boolean,
    loadImage: Boolean = true,
    onImageLoaded: () -> Unit = {},
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val borderColor = when {
        isAlreadyAdded && isSelected -> Color(0xFF4CAF50)
        isSelected -> MaterialTheme.colorScheme.primary
        else -> Color.Transparent
    }
    val borderWidth = if (isSelected) 3.dp else 0.dp

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(4.dp))
            .then(
                if (isSelected) Modifier.border(borderWidth, borderColor, RoundedCornerShape(4.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
    ) {
        // 스크롤 중에는 이미지 로드 스킵
        if (loadImage) {
            val imageRequest = remember(media.uri, media.isVideo) {
                ImageRequest.Builder(context)
                    .data(media.uri)
                    .apply {
                        if (media.isVideo) decoderFactory(VideoFrameDecoder.Factory())
                    }
                    .size(Size(256, 256))
                    .precision(Precision.INEXACT)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .allowRgb565(true)
                    .crossfade(false)
                    .build()
            }

            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().background(Color(0xFF1A1A1A)),
                contentScale = ContentScale.Crop,
                onSuccess = { onImageLoaded() }
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1A1A1A)))
        }

        // Video indicator
        if (media.isVideo) {
            Icon(
                imageVector = Icons.Default.PlayCircle,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier
                    .size(24.dp)
                    .align(Alignment.BottomStart)
                    .padding(2.dp)
            )
        }

        // Selection indicator
        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f))
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(24.dp)
                    .background(
                        if (isAlreadyAdded) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }

            if (isAlreadyAdded) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(2.dp)
                        .background(Color(0xFF4CAF50), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = stringResource(R.string.already_added),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
