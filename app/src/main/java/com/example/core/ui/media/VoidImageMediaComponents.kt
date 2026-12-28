package com.example.core.ui.media

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.core.ui.components.SingularityIndicator
import com.example.core.ui.theme.VoidTheme
import com.example.domain.model.VoidMedia

enum class VoidMediaPresentationMode {
    FEED_PREVIEW,
    POST_DETAIL,
    COMPACT_THUMBNAIL
}

/**
 * Aspect-preserving VOID image renderer with capped feed decode resolution,
 * loading state, and retryable error fallback.
 */
@Composable
fun VoidImageFrame(
    media: VoidMedia,
    mode: VoidMediaPresentationMode,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    testTag: String = "void_image_${media.id}"
) {
    val colors = VoidTheme.colors
    val borders = VoidTheme.borders
    val context = LocalContext.current
    val modelData = media.displayModel()

    var retryNonce by remember(media.id, modelData) { mutableIntStateOf(0) }

    val frameAspectModifier = remember(media.dimensions, mode) {
        when (mode) {
            VoidMediaPresentationMode.COMPACT_THUMBNAIL -> Modifier
            VoidMediaPresentationMode.FEED_PREVIEW -> {
                if (media.dimensions.isKnown) {
                    Modifier.aspectRatio(
                        media.dimensions.constrainedAspectRatio(minRatio = 0.65f, maxRatio = 2.1f)
                    )
                } else {
                    Modifier
                }
            }
            VoidMediaPresentationMode.POST_DETAIL -> {
                if (media.dimensions.isKnown) {
                    Modifier.aspectRatio(
                        media.dimensions.constrainedAspectRatio(minRatio = 0.45f, maxRatio = 2.6f)
                    )
                } else {
                    Modifier
                }
            }
        }
    }

    val imageRequest = remember(modelData, mode, retryNonce) {
        ImageRequest.Builder(context)
            .data(modelData)
            .apply {
                when (mode) {
                    VoidMediaPresentationMode.COMPACT_THUMBNAIL -> size(240)
                    VoidMediaPresentationMode.FEED_PREVIEW -> size(1080)
                    VoidMediaPresentationMode.POST_DETAIL -> size(Size.ORIGINAL)
                }
            }
            .setParameter("retry_nonce", retryNonce, memoryCacheKey = null)
            .crossfade(false)
            .build()
    }

    val cornerRadius = if (mode == VoidMediaPresentationMode.POST_DETAIL) 16.dp else 14.dp
    val contentScale = when {
        mode == VoidMediaPresentationMode.COMPACT_THUMBNAIL -> ContentScale.Crop
        media.dimensions.isKnown -> ContentScale.Fit
        else -> ContentScale.FillWidth
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(frameAspectModifier)
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.background.copy(alpha = 0.45f))
            .border(BorderStroke(0.6.dp, colors.borderSubtle.copy(alpha = 0.4f)), RoundedCornerShape(cornerRadius))
            .let { m ->
                if (onClick != null) {
                    m.clickable(role = Role.Button, onClick = onClick)
                } else {
                    m
                }
            }
            .semantics {
                if (onClick != null) {
                    role = Role.Button
                }
                contentDescription = media.altText?.ifBlank { null } ?: "Post image attachment"
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        if (modelData.isNullOrBlank()) {
            VoidMediaErrorFallback(
                message = "Image source unavailable",
                compact = mode == VoidMediaPresentationMode.COMPACT_THUMBNAIL,
                onRetry = null
            )
        } else {
            SubcomposeAsyncImage(
                model = imageRequest,
                contentDescription = media.altText?.ifBlank { null } ?: "Post image attachment",
                contentScale = contentScale,
                modifier = Modifier.fillMaxWidth(),
                loading = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (mode == VoidMediaPresentationMode.COMPACT_THUMBNAIL) 60.dp else 180.dp)
                            .testTag("media_loading_${media.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        SingularityIndicator(size = if (mode == VoidMediaPresentationMode.COMPACT_THUMBNAIL) 20.dp else 32.dp)
                    }
                },
                error = {
                    VoidMediaErrorFallback(
                        message = "Unable to load image",
                        compact = mode == VoidMediaPresentationMode.COMPACT_THUMBNAIL,
                        onRetry = { retryNonce++ },
                        retryTag = "media_retry_${media.id}"
                    )
                }
            )
        }
    }
}

@Composable
fun VoidMediaErrorFallback(
    message: String,
    compact: Boolean,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
    retryTag: String = "media_retry_button"
) {
    val colors = VoidTheme.colors
    if (compact) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.elevatedSurface.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.BrokenImage,
                contentDescription = message,
                tint = colors.mutedText,
                modifier = Modifier.size(20.dp)
            )
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.BrokenImage,
                contentDescription = null,
                tint = colors.mutedText,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                color = colors.secondaryText,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRetry,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag(retryTag)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = colors.primaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retry", color = colors.primaryText, fontSize = 12.5.sp)
                }
            }
        }
    }
}

/**
 * Immersive full-screen image viewer supporting swipe navigation across multiple images,
 * pinch-to-zoom, panning when zoomed, double-tap zoom, and accessible +/- zoom controls.
 */
@Composable
fun VoidFullscreenImageViewer(
    images: List<VoidMedia.Image>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit
) {
    if (images.isEmpty()) {
        onDismiss()
        return
    }
    val safeInitial = initialIndex.coerceIn(0, images.lastIndex)
    val colors = VoidTheme.colors
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { images.size })
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var retryNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(pagerState.currentPage) {
        zoomScale = 1f
        panOffset = Offset.Zero
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .onSizeChanged { containerSize = it }
                .testTag("fullscreen_image_viewer")
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = zoomScale <= 1.05f,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val item = images[page]
                val modelData = item.displayModel()
                val request = remember(modelData, retryNonce) {
                    ImageRequest.Builder(context)
                        .data(modelData)
                        .size(Size.ORIGINAL)
                        .setParameter("retry_nonce", retryNonce, memoryCacheKey = null)
                        .build()
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(page) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (zoomScale > 1.05f) {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    } else {
                                        zoomScale = 2.2f
                                    }
                                }
                            )
                        }
                        .pointerInput(page, containerSize) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                if (nextScale <= 1.02f) {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                } else {
                                    zoomScale = nextScale
                                    val maxX = ((containerSize.width * (nextScale - 1f)) / 2f).coerceAtLeast(0f)
                                    val maxY = ((containerSize.height * (nextScale - 1f)) / 2f).coerceAtLeast(0f)
                                    val candidate = panOffset + pan
                                    panOffset = Offset(
                                        x = candidate.x.coerceIn(-maxX, maxX),
                                        y = candidate.y.coerceIn(-maxY, maxY)
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (modelData.isNullOrBlank()) {
                        VoidMediaErrorFallback(
                            message = "Image unavailable",
                            compact = false,
                            onRetry = null
                        )
                    } else {
                        SubcomposeAsyncImage(
                            model = request,
                            contentDescription = item.altText?.ifBlank { null } ?: "Full screen image ${page + 1} of ${images.size}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = zoomScale
                                    scaleY = zoomScale
                                    translationX = panOffset.x
                                    translationY = panOffset.y
                                },
                            loading = {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    SingularityIndicator(size = 44.dp)
                                }
                            },
                            error = {
                                VoidMediaErrorFallback(
                                    message = "Failed to load full-resolution image",
                                    compact = false,
                                    onRetry = { retryNonce++ },
                                    retryTag = "fullscreen_retry_button"
                                )
                            }
                        )
                    }
                }
            }

            // Top Chrome: Counter & Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .border(BorderStroke(0.6.dp, Color.White.copy(alpha = 0.25f)), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${images.size}",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("fullscreen_viewer_counter")
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .testTag("fullscreen_viewer_close")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close full-screen viewer",
                        tint = Color.White
                    )
                }
            }

            // Bottom Accessible Zoom & Metadata Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activeImage = images[pagerState.currentPage]
                val captionMeta = listOfNotNull(
                    activeImage.altText?.takeIf { it.isNotBlank() },
                    activeImage.dimensions.formatLabel()
                ).joinToString(" • ")

                if (captionMeta.isNotBlank()) {
                    Text(
                        text = captionMeta,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(BorderStroke(0.6.dp, Color.White.copy(alpha = 0.22f)), RoundedCornerShape(20.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = (zoomScale - 0.5f).coerceAtLeast(1f)
                            zoomScale = next
                            if (next <= 1.02f) panOffset = Offset.Zero
                        },
                        enabled = zoomScale > 1.02f,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("fullscreen_zoom_out")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ZoomOut,
                            contentDescription = "Zoom out",
                            tint = if (zoomScale > 1.02f) Color.White else Color.White.copy(alpha = 0.4f)
                        )
                    }

                    Text(
                        text = "${(zoomScale * 100).toInt()}%",
                        color = colors.accentBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    IconButton(
                        onClick = { zoomScale = (zoomScale + 0.5f).coerceAtMost(4f) },
                        enabled = zoomScale < 3.95f,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("fullscreen_zoom_in")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ZoomIn,
                            contentDescription = "Zoom in",
                            tint = if (zoomScale < 3.95f) Color.White else Color.White.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        }
    }
}
