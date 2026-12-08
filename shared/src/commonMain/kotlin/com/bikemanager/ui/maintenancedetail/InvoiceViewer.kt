package com.bikemanager.ui.maintenancedetail

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import bikemanager.shared.generated.resources.Res
import bikemanager.shared.generated.resources.close
import bikemanager.shared.generated.resources.invoice_page_position
import bikemanager.shared.generated.resources.invoice_share
import io.github.aakira.napier.Napier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen invoice viewer: swipe between pages, pinch or double-tap to zoom.
 */
@Composable
fun InvoiceViewer(
    pages: List<ByteArray>,
    initialPage: Int,
    onShareClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        InvoiceViewerContent(pages, initialPage, onShareClick, onDismiss)
    }
}

@Composable
internal fun InvoiceViewerContent(
    pages: List<ByteArray>,
    initialPage: Int,
    onShareClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialPage.coerceIn(0, pages.lastIndex)) { pages.size }
    var zoomed by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(
            state = pagerState,
            // Swiping to the next page would fight with panning a zoomed page
            userScrollEnabled = !zoomed,
            modifier = Modifier.fillMaxSize()
        ) { index ->
            ZoomablePage(
                bytes = pages[index],
                isCurrent = pagerState.currentPage == index,
                onZoomChange = { if (pagerState.currentPage == index) zoomed = it }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ViewerButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, stringResource(Res.string.close), tint = Color.White)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (pages.size > 1) {
                    Text(
                        stringResource(Res.string.invoice_page_position, pagerState.currentPage + 1, pages.size),
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
            ViewerButton(onClick = onShareClick) {
                Icon(Icons.Default.Share, stringResource(Res.string.invoice_share), tint = Color.White)
            }
        }
    }
}

@Composable
private fun ViewerButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp).background(Color.White.copy(alpha = 0.12f), CircleShape)
    ) { content() }
}

@Composable
private fun ZoomablePage(bytes: ByteArray, isCurrent: Boolean, onZoomChange: (Boolean) -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    // Reset the zoom when the page is swiped away
    LaunchedEffect(isCurrent) {
        if (!isCurrent) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offset = if (scale == 1f) Offset.Zero else offset + panChange * scale
        onZoomChange(scale > 1f)
    }

    InvoicePageImage(
        bytes = bytes,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    val zoomIn = scale == 1f
                    scale = if (zoomIn) 2.5f else 1f
                    offset = Offset.Zero
                    onZoomChange(zoomIn)
                })
            }
            // Single-finger pan only when zoomed, so the pager can still be swiped
            .transformable(transformState, canPan = { scale > 1f }, lockRotationOnZoomPan = true)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            }
    )
}

/**
 * Decodes a JPEG page. Runs on a background dispatcher, except in inspection mode
 * (previews, screenshot tests) where it decodes synchronously so the image is rendered.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
internal fun rememberDecodedPage(bytes: ByteArray): ImageBitmap? {
    if (LocalInspectionMode.current) {
        return remember(bytes) { decodeOrNull(bytes) }
    }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, bytes) {
        value = withContext(Dispatchers.Default) { decodeOrNull(bytes) }
    }
    return bitmap
}

@OptIn(ExperimentalResourceApi::class)
private fun decodeOrNull(bytes: ByteArray): ImageBitmap? =
    try {
        bytes.decodeToImageBitmap()
    } catch (e: Exception) {
        Napier.e(e) { "Unreadable invoice page" }
        null
    }
