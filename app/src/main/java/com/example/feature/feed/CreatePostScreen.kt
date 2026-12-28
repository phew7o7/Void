package com.example.feature.feed

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.components.SingularityIndicator
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.media.VoidImageFrame
import com.example.core.ui.media.VoidMediaPresentationMode
import com.example.core.ui.media.VoidVideoPlayerCard
import com.example.core.ui.theme.VoidTheme
import com.example.domain.model.MediaUploadStatus
import com.example.domain.model.MediaValidator
import com.example.domain.model.VoidMedia

@Composable
fun CreatePostScreen(
    uiState: CreatePostUiState,
    onNavigateBack: () -> Unit,
    onCaptionChange: (String) -> Unit = {},
    onAddPickedUris: (List<String>, Boolean) -> Unit = { _, _ -> },
    onRemoveAttachment: (String) -> Unit = {},
    onMoveAttachment: (Int, Int) -> Unit = { _, _ -> },
    onRetryUpload: (String) -> Unit = {},
    onCancelUpload: (String) -> Unit = {},
    onClearDraft: () -> Unit = {},
    onSubmit: () -> Unit = {},
    onClearError: () -> Unit = {},
    onClearStatusMessage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = VoidTheme.colors
    val borders = VoidTheme.borders
    val shapes = VoidTheme.shapes
    val typography = VoidTheme.typography

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            onNavigateBack()
        }
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MediaValidator.MAX_ATTACHMENTS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPickedUris(uris.map { it.toString() }, false)
        }
    }

    val singleVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAddPickedUris(listOf(uri.toString()), true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("create_post_screen")
    ) {
        // VOID Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("create_post_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.primaryText
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Column {
                    Text(
                        text = "New Transmission",
                        style = typography.titleMedium,
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                    if (uiState.caption.isNotBlank() || uiState.attachments.isNotEmpty()) {
                        Text(
                            text = "Draft kept in session",
                            style = typography.labelSmall,
                            color = colors.accentBright
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (uiState.caption.isNotBlank() || uiState.attachments.isNotEmpty()) {
                    IconButton(
                        onClick = onClearDraft,
                        enabled = !uiState.isLoading,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("clear_draft_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear draft",
                            tint = colors.secondaryText
                        )
                    }
                }

                Button(
                    onClick = onSubmit,
                    enabled = uiState.canPublish,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentBright,
                        contentColor = Color.White,
                        disabledContainerColor = colors.elevatedSurface.copy(alpha = 0.6f),
                        disabledContentColor = colors.mutedText
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("publish_post_button")
                ) {
                    if (uiState.isLoading) {
                        SingularityIndicator(size = 18.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (uiState.isLoading) "Publishing" else "Publish",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("create_post_scroll_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!uiState.errorMessage.isNullOrBlank()) {
                item(key = "error_banner") {
                    GlassSurface(
                        shape = shapes.cornerMedium,
                        border = BorderStroke(1.dp, Color(0xFFE53935).copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_post_error_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = Color(0xFFFF6B6B),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = uiState.errorMessage,
                                color = colors.primaryText,
                                style = typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onClearError,
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss error",
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (!uiState.statusMessage.isNullOrBlank()) {
                item(key = "status_banner") {
                    GlassSurface(
                        shape = shapes.cornerMedium,
                        border = borders.subtle,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.statusMessage,
                                color = colors.secondaryText,
                                style = typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onClearStatusMessage,
                                modifier = Modifier.sizeIn(minHeight = 48.dp)
                            ) {
                                Text("OK", color = colors.accentBright)
                            }
                        }
                    }
                }
            }

            item(key = "caption_card") {
                val charCount = uiState.caption.length
                val isOverLimit = charCount > 500
                GlassSurface(
                    shape = shapes.card,
                    border = if (isOverLimit) {
                        BorderStroke(1.dp, Color(0xFFE53935).copy(alpha = 0.7f))
                    } else {
                        borders.subtle
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.caption,
                            onValueChange = onCaptionChange,
                            placeholder = {
                                Text(
                                    text = "Broadcast a signal, thought, or scene to VOID...",
                                    color = colors.mutedText
                                )
                            },
                            enabled = !uiState.isLoading,
                            minLines = 4,
                            maxLines = 10,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.primaryText,
                                unfocusedTextColor = colors.primaryText,
                                focusedBorderColor = colors.accentBright.copy(alpha = 0.65f),
                                unfocusedBorderColor = colors.borderSubtle.copy(alpha = 0.45f),
                                cursorColor = colors.accentBright
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_post_caption_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Images <= 10 MB • Video <= 50 MB / 3m",
                                style = typography.labelSmall,
                                color = colors.mutedText
                            )
                            Text(
                                text = "$charCount / 500",
                                style = typography.labelSmall,
                                color = if (isOverLimit) Color(0xFFFF6B6B) else colors.secondaryText,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("create_post_char_count")
                            )
                        }
                    }
                }
            }

            item(key = "media_picker_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val remaining = MediaValidator.MAX_ATTACHMENTS - uiState.attachments.size
                            if (remaining == 1) {
                                singleVideoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            } else {
                                mediaPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            }
                        },
                        enabled = uiState.canAddMoreMedia,
                        shape = RoundedCornerShape(14.dp),
                        border = borders.subtle,
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("pick_media_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            tint = if (uiState.canAddMoreMedia) colors.accentBright else colors.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Media (${uiState.attachments.size}/${MediaValidator.MAX_ATTACHMENTS})",
                            color = if (uiState.canAddMoreMedia) colors.primaryText else colors.mutedText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            singleVideoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        enabled = uiState.canAddMoreMedia,
                        shape = RoundedCornerShape(14.dp),
                        border = borders.hairline,
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("pick_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = "Add video",
                            tint = if (uiState.canAddMoreMedia) colors.secondaryText else colors.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Video",
                            color = if (uiState.canAddMoreMedia) colors.primaryText else colors.mutedText,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            if (!uiState.storageNotice.isNullOrBlank() && uiState.attachments.isNotEmpty()) {
                item(key = "storage_notice") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.cornerSmall)
                            .background(colors.elevatedSurface.copy(alpha = 0.55f))
                            .border(borders.hairline, shapes.cornerSmall)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = colors.accentBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = uiState.storageNotice,
                            style = typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            itemsIndexed(
                items = uiState.attachments,
                key = { _, item -> item.id }
            ) { index, item ->
                DraftAttachmentCard(
                    media = item,
                    index = index,
                    totalCount = uiState.attachments.size,
                    isPublishing = uiState.isLoading,
                    onMoveUp = { onMoveAttachment(index, index - 1) },
                    onMoveDown = { onMoveAttachment(index, index + 1) },
                    onRetry = { onRetryUpload(item.id) },
                    onCancelUpload = { onCancelUpload(item.id) },
                    onRemove = { onRemoveAttachment(item.id) }
                )
            }
        }
    }
}

@Composable
private fun DraftAttachmentCard(
    media: VoidMedia,
    index: Int,
    totalCount: Int,
    isPublishing: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRetry: () -> Unit,
    onCancelUpload: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = VoidTheme.colors
    val borders = VoidTheme.borders
    val shapes = VoidTheme.shapes
    val typography = VoidTheme.typography

    GlassSurface(
        shape = shapes.card,
        border = when (media.uploadStatus) {
            MediaUploadStatus.FAILED -> BorderStroke(0.9.dp, Color(0xFFE53935).copy(alpha = 0.65f))
            MediaUploadStatus.UPLOADED -> borders.accent
            else -> borders.subtle
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("draft_attachment_${media.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Attachment metadata header & controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val kindLabel = when (media) {
                        is VoidMedia.Image -> "IMAGE #${index + 1}"
                        is VoidMedia.Video -> "VIDEO #${index + 1}" +
                            (media.formattedDuration()?.let { " • $it" } ?: "")
                    }
                    val metaParts = listOfNotNull(
                        kindLabel,
                        media.dimensions.formatLabel(),
                        formatByteSize(media.byteSizeBytes)
                    ).joinToString(" • ")

                    Text(
                        text = metaParts,
                        style = typography.labelMedium,
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    UploadStatusLabel(media = media)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (totalCount > 1) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = !isPublishing && index > 0,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("move_up_${media.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = "Move attachment up",
                                tint = if (index > 0) colors.primaryText else colors.mutedText.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = onMoveDown,
                            enabled = !isPublishing && index < totalCount - 1,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("move_down_${media.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = "Move attachment down",
                                tint = if (index < totalCount - 1) colors.primaryText else colors.mutedText.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onRemove,
                        enabled = !isPublishing,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "Remove attachment" }
                            .testTag("remove_attachment_${media.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = colors.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Aspect-preserving preview bounded cleanly so composer controls remain reachable
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
            ) {
                when (media) {
                    is VoidMedia.Image -> {
                        VoidImageFrame(
                            media = media,
                            mode = VoidMediaPresentationMode.FEED_PREVIEW,
                            testTag = "draft_preview_${media.id}"
                        )
                    }
                    is VoidMedia.Video -> {
                        VoidVideoPlayerCard(
                            media = media,
                            videoKey = "draft_${media.id}",
                            mode = VoidMediaPresentationMode.FEED_PREVIEW
                        )
                    }
                }
            }

            if (media.uploadStatus == MediaUploadStatus.UPLOADING) {
                LinearProgressIndicator(
                    progress = { media.uploadProgress.coerceIn(0f, 1f) },
                    color = colors.accentBright,
                    trackColor = colors.elevatedSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }

            // Retry / Cancel actions with >= 48dp touch targets
            if (media.uploadStatus == MediaUploadStatus.UPLOADING ||
                media.uploadStatus == MediaUploadStatus.FAILED ||
                media.uploadStatus == MediaUploadStatus.CANCELED
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (media.uploadStatus == MediaUploadStatus.UPLOADING) {
                        OutlinedButton(
                            onClick = onCancelUpload,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("cancel_upload_${media.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = colors.primaryText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cancel Upload", color = colors.primaryText, fontSize = 12.sp)
                        }
                    } else if (media.canRetry) {
                        OutlinedButton(
                            onClick = onRetry,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("retry_upload_${media.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = colors.accentBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry Upload", color = colors.primaryText, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UploadStatusLabel(media: VoidMedia) {
    val colors = VoidTheme.colors
    val typography = VoidTheme.typography
    val (label, tint, showCheck) = when (media.uploadStatus) {
        MediaUploadStatus.LOCAL_PREVIEW -> Triple("Ready for upload", colors.secondaryText, false)
        MediaUploadStatus.UPLOADING -> Triple(
            "Uploading ${(media.uploadProgress * 100).toInt()}%",
            colors.accentBright,
            false
        )
        MediaUploadStatus.UPLOADED -> Triple("Uploaded to cloud", colors.accentBright, true)
        MediaUploadStatus.FAILED -> Triple(
            media.errorMessage ?: "Upload failed",
            Color(0xFFFF6B6B),
            false
        )
        MediaUploadStatus.CANCELED -> Triple("Upload canceled", colors.mutedText, false)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (showCheck) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = label,
            style = typography.labelSmall,
            color = tint,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatByteSize(bytes: Long): String? {
    if (bytes <= 0L) return null
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "${kb.toInt().coerceAtLeast(1)} KB"
    val mb = kb / 1024.0
    return String.format(java.util.Locale.US, "%.1f MB", mb)
}
