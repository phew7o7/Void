package com.example.core.ui.media

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.core.ui.components.SingularityIndicator
import com.example.core.ui.theme.VoidTheme
import com.example.domain.model.VoidMedia

enum class VoidVideoPlaybackStatus {
    IDLE,
    BUFFERING,
    READY,
    PLAYING,
    PAUSED,
    ENDED,
    ERROR
}

data class VoidVideoPlayerState(
    val status: VoidVideoPlaybackStatus = VoidVideoPlaybackStatus.IDLE,
    val isMuted: Boolean = false,
    val errorMessage: String? = null
) {
    val isActivelyAttached: Boolean
        get() = status == VoidVideoPlaybackStatus.BUFFERING ||
            status == VoidVideoPlaybackStatus.READY ||
            status == VoidVideoPlaybackStatus.PLAYING ||
            status == VoidVideoPlaybackStatus.PAUSED ||
            status == VoidVideoPlaybackStatus.ENDED
}

/**
 * Pure, JVM-testable state transitions for VOID video playback lifecycle.
 */
object VoidVideoLifecycleReducer {
    fun onPlaybackRequested(state: VoidVideoPlayerState): VoidVideoPlayerState {
        return state.copy(
            status = VoidVideoPlaybackStatus.BUFFERING,
            errorMessage = null
        )
    }

    fun onBuffering(state: VoidVideoPlayerState): VoidVideoPlayerState {
        return state.copy(
            status = VoidVideoPlaybackStatus.BUFFERING,
            errorMessage = null
        )
    }

    fun onReady(state: VoidVideoPlayerState, isPlaying: Boolean): VoidVideoPlayerState {
        return state.copy(
            status = if (isPlaying) VoidVideoPlaybackStatus.PLAYING else VoidVideoPlaybackStatus.READY,
            errorMessage = null
        )
    }

    fun onIsPlayingChanged(state: VoidVideoPlayerState, isPlaying: Boolean): VoidVideoPlayerState {
        if (state.status == VoidVideoPlaybackStatus.ERROR || state.status == VoidVideoPlaybackStatus.ENDED) {
            return state
        }
        return state.copy(
            status = if (isPlaying) VoidVideoPlaybackStatus.PLAYING else VoidVideoPlaybackStatus.PAUSED
        )
    }

    fun onEnded(state: VoidVideoPlayerState): VoidVideoPlayerState {
        return state.copy(status = VoidVideoPlaybackStatus.ENDED)
    }

    fun onToggleMute(state: VoidVideoPlayerState): VoidVideoPlayerState {
        return state.copy(isMuted = !state.isMuted)
    }

    fun onLifecyclePauseOrStop(state: VoidVideoPlayerState): VoidVideoPlayerState {
        return when (state.status) {
            VoidVideoPlaybackStatus.PLAYING,
            VoidVideoPlaybackStatus.BUFFERING,
            VoidVideoPlaybackStatus.READY -> state.copy(status = VoidVideoPlaybackStatus.PAUSED)
            else -> state
        }
    }

    fun onPreemptedByOtherVideo(state: VoidVideoPlayerState): VoidVideoPlayerState {
        return state.copy(
            status = VoidVideoPlaybackStatus.IDLE,
            errorMessage = null
        )
    }

    fun onError(state: VoidVideoPlayerState, message: String?): VoidVideoPlayerState {
        return state.copy(
            status = VoidVideoPlaybackStatus.ERROR,
            errorMessage = message?.takeIf { it.isNotBlank() } ?: "Unable to play video."
        )
    }

    fun onRetry(state: VoidVideoPlayerState): VoidVideoPlayerState {
        return state.copy(
            status = VoidVideoPlaybackStatus.BUFFERING,
            errorMessage = null
        )
    }

    fun onRelease(state: VoidVideoPlayerState): VoidVideoPlayerState {
        return state.copy(
            status = VoidVideoPlaybackStatus.IDLE,
            errorMessage = null
        )
    }
}

/**
 * Lifecycle-aware Media3 video player card that defers ExoPlayer allocation until user playback,
 * yields automatically when another video becomes active via [VoidVideoPlaybackCoordinator],
 * and releases cleanly on lifecycle stop or composition disposal.
 */
@OptIn(UnstableApi::class)
@Composable
fun VoidVideoPlayerCard(
    media: VoidMedia.Video,
    videoKey: String,
    mode: VoidMediaPresentationMode,
    modifier: Modifier = Modifier
) {
    val colors = VoidTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coordinator = LocalVoidVideoCoordinator.current
    val activeVideoKey by coordinator.activeVideoKey.collectAsStateWithLifecycle()

    val playableSource = media.displayModel()
    val posterSource = media.thumbnailUrl?.takeIf { it.isNotBlank() }

    var playerState by remember(videoKey, playableSource) {
        mutableStateOf(VoidVideoPlayerState())
    }
    var playbackRequested by remember(videoKey, playableSource) {
        mutableStateOf(false)
    }
    var retryNonce by remember(videoKey, playableSource) {
        mutableIntStateOf(0)
    }
    var activeExoPlayer by remember(videoKey) {
        mutableStateOf<ExoPlayer?>(null)
    }

    // If another post/video took ownership of playback, release this slot immediately
    LaunchedEffect(activeVideoKey, videoKey) {
        if (playbackRequested && activeVideoKey != videoKey) {
            playbackRequested = false
            playerState = VoidVideoLifecycleReducer.onPreemptedByOtherVideo(playerState)
        }
    }

    val isCurrentOwner = playbackRequested && activeVideoKey == videoKey && !playableSource.isNullOrBlank()

    // Allocate ExoPlayer only while this card owns playback
    DisposableEffect(isCurrentOwner, playableSource, retryNonce) {
        if (!isCurrentOwner || playableSource.isNullOrBlank()) {
            activeExoPlayer = null
            onDispose { }
        } else {
            val player = ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(playableSource))
                volume = if (playerState.isMuted) 0f else 1f
                playWhenReady = true
                prepare()
            }
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    playerState = when (playbackState) {
                        Player.STATE_BUFFERING -> VoidVideoLifecycleReducer.onBuffering(playerState)
                        Player.STATE_READY -> VoidVideoLifecycleReducer.onReady(playerState, player.isPlaying)
                        Player.STATE_ENDED -> VoidVideoLifecycleReducer.onEnded(playerState)
                        else -> playerState
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    playerState = VoidVideoLifecycleReducer.onIsPlayingChanged(playerState, isPlaying)
                }

                override fun onPlayerError(error: PlaybackException) {
                    playerState = VoidVideoLifecycleReducer.onError(
                        playerState,
                        error.localizedMessage ?: "Video playback failed."
                    )
                }
            }
            player.addListener(listener)
            activeExoPlayer = player

            onDispose {
                player.removeListener(listener)
                player.playWhenReady = false
                player.release()
                activeExoPlayer = null
                coordinator.release(videoKey)
                playerState = VoidVideoLifecycleReducer.onRelease(playerState)
            }
        }
    }

    // Sync mute volume updates without recreating ExoPlayer
    LaunchedEffect(activeExoPlayer, playerState.isMuted) {
        activeExoPlayer?.volume = if (playerState.isMuted) 0f else 1f
    }

    // Pause cleanly on lifecycle pause/stop
    DisposableEffect(lifecycleOwner, activeExoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                activeExoPlayer?.playWhenReady = false
                playerState = VoidVideoLifecycleReducer.onLifecyclePauseOrStop(playerState)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val aspectRatio = remember(media.dimensions, mode) {
        when (mode) {
            VoidMediaPresentationMode.COMPACT_THUMBNAIL -> 1f
            VoidMediaPresentationMode.FEED_PREVIEW ->
                media.dimensions.constrainedAspectRatio(minRatio = 0.7f, maxRatio = 1.9f, defaultRatio = 16f / 9f)
            VoidMediaPresentationMode.POST_DETAIL ->
                media.dimensions.constrainedAspectRatio(minRatio = 0.5f, maxRatio = 2.2f, defaultRatio = 16f / 9f)
        }
    }

    val cornerRadius = if (mode == VoidMediaPresentationMode.POST_DETAIL) 16.dp else 14.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        colors.elevatedSurface.copy(alpha = 0.9f),
                        colors.background.copy(alpha = 0.95f)
                    )
                )
            )
            .border(BorderStroke(0.7.dp, colors.borderSubtle.copy(alpha = 0.45f)), RoundedCornerShape(cornerRadius))
            .semantics {
                contentDescription = media.altText?.ifBlank { null }
                    ?: "Video attachment${media.formattedDuration()?.let { ", duration $it" } ?: ""}"
            }
            .testTag("void_video_${media.id}"),
        contentAlignment = Alignment.Center
    ) {
        when {
            playableSource.isNullOrBlank() -> {
                VoidMediaErrorFallback(
                    message = "Video source unavailable",
                    compact = mode == VoidMediaPresentationMode.COMPACT_THUMBNAIL,
                    onRetry = null
                )
            }

            playerState.status == VoidVideoPlaybackStatus.ERROR -> {
                VoidMediaErrorFallback(
                    message = playerState.errorMessage ?: "Video playback failed",
                    compact = mode == VoidMediaPresentationMode.COMPACT_THUMBNAIL,
                    onRetry = {
                        retryNonce++
                        playerState = VoidVideoLifecycleReducer.onRetry(playerState)
                        playbackRequested = true
                        coordinator.requestPlayback(videoKey)
                    },
                    retryTag = "video_retry_${media.id}"
                )
            }

            activeExoPlayer != null -> {
                val playerInstance = activeExoPlayer!!
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            player = playerInstance
                        }
                    },
                    update = { view ->
                        if (view.player !== playerInstance) {
                            view.player = playerInstance
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (playerState.status == VoidVideoPlaybackStatus.BUFFERING) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        SingularityIndicator(size = 36.dp)
                    }
                }

                // Bottom-right Mute + Play/Pause/Replay controls with >= 48dp touch targets
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { playerState = VoidVideoLifecycleReducer.onToggleMute(playerState) },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.62f))
                            .testTag("video_mute_${media.id}")
                    ) {
                        Icon(
                            imageVector = if (playerState.isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = if (playerState.isMuted) "Unmute video" else "Mute video",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (playerState.status == VoidVideoPlaybackStatus.ENDED) {
                                playerInstance.seekTo(0)
                                playerInstance.playWhenReady = true
                                playerState = VoidVideoLifecycleReducer.onPlaybackRequested(playerState)
                            } else {
                                val nextPlay = !playerInstance.isPlaying
                                playerInstance.playWhenReady = nextPlay
                                playerState = VoidVideoLifecycleReducer.onIsPlayingChanged(playerState, nextPlay)
                            }
                        },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.68f))
                            .testTag("video_toggle_${media.id}")
                    ) {
                        val icon = when {
                            playerState.status == VoidVideoPlaybackStatus.ENDED -> Icons.Default.Replay
                            playerState.status == VoidVideoPlaybackStatus.PLAYING -> Icons.Default.Pause
                            else -> Icons.Default.PlayArrow
                        }
                        val label = when {
                            playerState.status == VoidVideoPlaybackStatus.ENDED -> "Replay video"
                            playerState.status == VoidVideoPlaybackStatus.PLAYING -> "Pause video"
                            else -> "Play video"
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            else -> {
                // Idle video preview state (poster image if available + VOID gradient + accessible Play CTA)
                if (!posterSource.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context).data(posterSource).size(1080).build(),
                        contentDescription = media.altText?.ifBlank { null } ?: "Video preview frame",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = colors.accentBright.copy(alpha = 0.25f),
                        modifier = Modifier.size(48.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                )

                // Duration / Video badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .border(BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f)), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = media.formattedDuration() ?: "VIDEO",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(
                    onClick = {
                        playerState = VoidVideoLifecycleReducer.onPlaybackRequested(playerState)
                        playbackRequested = true
                        coordinator.requestPlayback(videoKey)
                    },
                    modifier = Modifier
                        .sizeIn(minWidth = 56.dp, minHeight = 56.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(BorderStroke(1.dp, colors.accentBright.copy(alpha = 0.7f)), CircleShape)
                        .semantics {
                            role = Role.Button
                            contentDescription = "Play video${media.formattedDuration()?.let { ", duration $it" } ?: ""}"
                        }
                        .testTag("video_play_${media.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}
