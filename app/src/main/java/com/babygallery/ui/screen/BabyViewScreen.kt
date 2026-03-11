package com.babygallery.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.babygallery.R
import com.babygallery.data.MediaPreferences
import com.babygallery.ui.component.MediaViewer
import com.babygallery.ui.component.PinUnlockDialog
import com.babygallery.ui.component.VideoPlayer
import com.babygallery.viewmodel.GalleryViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.sqrt
import androidx.compose.runtime.mutableIntStateOf

@Composable
fun BabyViewScreen(
    viewModel: GalleryViewModel,
    onNavigateToSetup: () -> Unit
) {
    val mediaUris by viewModel.mediaUris.collectAsStateWithLifecycle()
    val pin by viewModel.getPin().collectAsStateWithLifecycle(initialValue = MediaPreferences.DEFAULT_PIN)
    val slideshowEnabled by viewModel.getSlideshowEnabled().collectAsStateWithLifecycle(initialValue = false)
    val slideshowInterval by viewModel.getSlideshowInterval().collectAsStateWithLifecycle(initialValue = MediaPreferences.DEFAULT_SLIDESHOW_INTERVAL)
    val context = LocalContext.current
    var showUnlockDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val touchSlop = LocalViewConfiguration.current.touchSlop

    // Disable back button completely
    BackHandler(enabled = true) { /* do nothing */ }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                awaitEachGesture {
                    // Observe the down event without consuming it (Initial pass)
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    val startPosition = down.position

                    // Start a 3-second timer
                    var longPressJob: Job? = coroutineScope.launch {
                        delay(3000L)
                        showUnlockDialog = true
                    }

                    // Monitor pointer events - cancel timer if finger moves or lifts
                    while (longPressJob?.isActive == true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val anyUp = event.changes.all { !it.pressed }
                        if (anyUp) {
                            longPressJob?.cancel()
                            break
                        }
                        // Cancel if finger moved beyond touch slop (it's a swipe)
                        val movedTooFar = event.changes.any { change ->
                            val dx = change.position.x - startPosition.x
                            val dy = change.position.y - startPosition.y
                            sqrt(dx * dx + dy * dy) > touchSlop
                        }
                        if (movedTooFar) {
                            longPressJob?.cancel()
                            break
                        }
                    }
                }
            }
    ) {
        if (mediaUris.isNotEmpty()) {
            // Restore last viewed page
            val initialPage = remember {
                val saved = kotlinx.coroutines.runBlocking {
                    viewModel.getLastViewedPage().first()
                }
                saved.coerceIn(0, (mediaUris.size - 1).coerceAtLeast(0))
            }

            val pagerState = rememberPagerState(
                initialPage = initialPage,
                pageCount = { mediaUris.size }
            )

            // Slideshow reset key — incremented on video end or page change
            var slideshowResetKey by remember { mutableIntStateOf(0) }

            // Save current page & reset slideshow timer on page change
            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.settledPage }
                    .distinctUntilChanged()
                    .collect { page ->
                        viewModel.saveLastViewedPage(page)
                        slideshowResetKey++ // reset slideshow timer
                    }
            }

            // Slideshow auto-advance (photos only — videos use onVideoEnded)
            if (slideshowEnabled && mediaUris.size > 1) {
                LaunchedEffect(slideshowInterval, slideshowResetKey) {
                    val currentUri = mediaUris.getOrNull(pagerState.settledPage) ?: return@LaunchedEffect
                    val mimeType = context.contentResolver.getType(currentUri)
                    val isCurrentVideo = mimeType?.startsWith("video/") == true

                    if (!isCurrentVideo) {
                        delay(slideshowInterval * 1000L)
                        if (!pagerState.isScrollInProgress) {
                            val nextPage = (pagerState.currentPage + 1) % mediaUris.size
                            pagerState.animateScrollToPage(nextPage)
                        }
                    }
                    // Videos are handled by onVideoEnded callback
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 0
            ) { page ->
                val uri = mediaUris[page]
                val mimeType = context.contentResolver.getType(uri)
                val isVideo = mimeType?.startsWith("video/") == true

                if (isVideo) {
                    VideoPlayer(
                        uri = uri,
                        isVisible = pagerState.currentPage == page,
                        slideshowMode = slideshowEnabled,
                        onVideoEnded = {
                            if (slideshowEnabled && mediaUris.size > 1) {
                                coroutineScope.launch {
                                    delay(500L) // 0.5s after video ends
                                    val nextPage = (pagerState.currentPage + 1) % mediaUris.size
                                    pagerState.animateScrollToPage(nextPage)
                                }
                            }
                        }
                    )
                } else {
                    MediaViewer(uri = uri)
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.no_photos),
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }

    if (showUnlockDialog) {
        PinUnlockDialog(
            correctPin = pin,
            onUnlocked = {
                showUnlockDialog = false
                onNavigateToSetup()
            },
            onDismiss = { showUnlockDialog = false }
        )
    }
}
