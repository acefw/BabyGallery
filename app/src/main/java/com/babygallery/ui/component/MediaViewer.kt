package com.babygallery.ui.component

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.babygallery.R
import kotlin.math.abs

@Composable
fun MediaViewer(
    uri: Uri
) {
    val context = LocalContext.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    // 화면 해상도에 맞게 이미지 로드 (원본 해상도 대신)
    val displayMetrics = context.resources.displayMetrics
    val imageRequest = remember(uri) {
        ImageRequest.Builder(context)
            .data(uri)
            .size(displayMetrics.widthPixels, displayMetrics.heightPixels)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(true)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            // 커스텀 핀치줌: 두 손가락만 처리, 한 손가락은 페이저에 넘김
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var pastTouchSlop = false
                    var zoom = 1f

                    do {
                        val event = awaitPointerEvent()
                        val canceled = event.changes.any { it.isConsumed }
                        if (canceled) break

                        val fingerCount = event.changes.count { it.pressed }

                        if (fingerCount >= 2) {
                            // 두 손가락: 핀치 줌 처리
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()

                            if (!pastTouchSlop) {
                                zoom *= zoomChange
                                val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                val zoomMotion = abs(1 - zoom) * centroidSize
                                if (zoomMotion > viewConfiguration.touchSlop) {
                                    pastTouchSlop = true
                                }
                            }

                            if (pastTouchSlop) {
                                val newScale = (scale * zoomChange).coerceIn(1f, 5f)
                                scale = newScale
                                if (newScale > 1f) {
                                    val maxPan = 500f * (newScale - 1f)
                                    offset = Offset(
                                        x = (offset.x + panChange.x).coerceIn(-maxPan, maxPan),
                                        y = (offset.y + panChange.y).coerceIn(-maxPan, maxPan)
                                    )
                                } else {
                                    offset = Offset.Zero
                                }
                                event.changes.forEach {
                                    if (it.positionChanged()) it.consume()
                                }
                            }
                        } else if (fingerCount == 1 && scale > 1.05f) {
                            // 확대 상태에서 한 손가락 드래그: 팬 이동
                            val panChange = event.calculatePan()
                            if (panChange != Offset.Zero) {
                                val maxPan = 500f * (scale - 1f)
                                val oldOffsetX = offset.x
                                val newOffsetX = (offset.x + panChange.x).coerceIn(-maxPan, maxPan)
                                val newOffsetY = (offset.y + panChange.y).coerceIn(-maxPan, maxPan)

                                offset = Offset(x = newOffsetX, y = newOffsetY)

                                // 사진 끝(edge)에 도달했는지 판단
                                val tolerance = 1f
                                val atLeftEdge = oldOffsetX >= maxPan - tolerance
                                val atRightEdge = oldOffsetX <= -maxPan + tolerance
                                val swipingToPrev = panChange.x > 0  // 손가락 오른쪽 → 이전 페이지
                                val swipingToNext = panChange.x < 0  // 손가락 왼쪽 → 다음 페이지

                                val shouldAllowPager =
                                    (atLeftEdge && swipingToPrev) || (atRightEdge && swipingToNext)

                                if (!shouldAllowPager) {
                                    // 끝이 아니면 이벤트 소비 → 페이저 스크롤 방지
                                    event.changes.forEach {
                                        if (it.positionChanged()) it.consume()
                                    }
                                }
                                // 끝이면 이벤트 소비 안 함 → 페이저가 페이지 넘김 처리
                            }
                        }
                        // 한 손가락 + 줌 없음: 소비 안 함 → 페이저가 스와이프 처리
                    } while (event.changes.any { it.pressed })
                }
            }
            // 더블탭으로 줌 토글
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = stringResource(R.string.photo),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
            contentScale = ContentScale.Fit
        )
    }
}
