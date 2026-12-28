package com.example.core.ui.media

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.theme.VoidTheme
import com.example.domain.model.VoidMedia

/**
 * Unified VOID post media gallery handling single images, multi-attachment carousels,
 * videos, and mixed image+video posts with aspect-preserving rendering.
 */
@Composable
fun VoidMediaGallery(
    media: List<VoidMedia>,
    postId: String,
    mode: VoidMediaPresentationMode,
    onOpenFullscreenImage: (images: List<VoidMedia.Image>, initialIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (media.isEmpty()) return

    val colors = VoidTheme.colors
    val coordinator = LocalVoidVideoCoordinator.current
    val imageAttachments = remember(media) {
        media.filterIsInstance<VoidMedia.Image>()
    }

    if (media.size == 1) {
        val single = media.first()
        when (single) {
            is VoidMedia.Image -> {
                VoidImageFrame(
                    media = single,
                    mode = mode,
                    onClick = { onOpenFullscreenImage(listOf(single), 0) },
                    testTag = "post_media_${postId}_0",
                    modifier = modifier
                )
            }
            is VoidMedia.Video -> {
                VoidVideoPlayerCard(
                    media = single,
                    videoKey = "${postId}_${single.id}",
                    mode = mode,
                    modifier = modifier
                )
            }
        }
        return
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { media.size })

    // Pause/release video if user swipes off a video page in a multi-attachment carousel
    LaunchedEffect(pagerState.currentPage, media) {
        val currentId = media.getOrNull(pagerState.currentPage)?.id
        media.filterIsInstance<VoidMedia.Video>().forEach { video ->
            if (video.id != currentId) {
                coordinator.release("${postId}_${video.id}")
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("media_gallery_$postId"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val item = media[page]
                when (item) {
                    is VoidMedia.Image -> {
                        val imageIndex = remember(item.id, imageAttachments) {
                            imageAttachments.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
                        }
                        VoidImageFrame(
                            media = item,
                            mode = mode,
                            onClick = {
                                if (imageAttachments.isNotEmpty()) {
                                    onOpenFullscreenImage(imageAttachments, imageIndex)
                                }
                            },
                            testTag = "post_media_${postId}_$page"
                        )
                    }
                    is VoidMedia.Video -> {
                        VoidVideoPlayerCard(
                            media = item,
                            videoKey = "${postId}_${item.id}",
                            mode = mode
                        )
                    }
                }
            }

            // Counter pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .border(BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)), RoundedCornerShape(12.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${media.size}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("media_gallery_counter_$postId")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(media.size) { index ->
                    val selected = index == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .size(if (selected) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) colors.accentBright
                                else colors.mutedText.copy(alpha = 0.45f)
                            )
                    )
                }
            }
        }
    }
}
