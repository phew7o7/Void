package com.example.feature.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.domain.model.User
import com.example.feature.feed.components.VoidInteractionFeedbackPill
import com.example.feature.feed.components.VoidPostItem
import com.example.feature.profile.components.AvatarShape
import com.example.feature.profile.components.CharacterStagePresentation
import com.example.feature.profile.components.ProfileStatBlock
import com.example.feature.profile.components.VoidAvatar
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * VOID Profile Screen
 *
 * Distinct space harmonizing Social Profile + Game Character Profile + Personal Digital Identity.
 * Features:
 * - Character 3D vessel stage presentation layer
 * - Extensible geometric avatar architecture
 * - Cohesive game character telemetry stat block
 * - Clean section tabs (Echoes stream, Identity Telemetry)
 * - Complete accessibility and test tag preservation
 */
@Composable
fun ProfileScreen(
    user: User,
    uiState: ProfileUiState,
    onStartEditing: () -> Unit,
    onCancelEditing: () -> Unit,
    onSaveDisplayName: (String) -> Unit,
    onClearMessages: () -> Unit,
    onNavigateBack: () -> Unit,
    onSignOut: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    onNavigateToCharacterEditor: () -> Unit = {},
    onSelectAvatarShape: (AvatarShape) -> Unit = {},
    onFollowersClick: () -> Unit = {},
    onFollowingClick: () -> Unit = {},
    onLikePost: (com.example.domain.model.Post) -> Unit = {},
    onCommentPost: (com.example.domain.model.Post) -> Unit = {},
    onShowFeedback: (String) -> Unit = {},
    onClearFeedback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val motion = LocalVoidMotion.current
    val isDark = colors.isDark

    LaunchedEffect(uiState.feedbackMessage) {
        if (uiState.feedbackMessage != null) {
            delay(2600L)
            onClearFeedback()
        }
    }

    var editInput by remember(user.displayName) { mutableStateOf(user.displayName) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("ECHOES", "IDENTITY", "VESSEL")

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Bar Navigation & Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("back_to_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = colors.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Column {
                        Text(
                            text = "VOID // PROFILE",
                            color = colors.mutedText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.8.sp
                        )
                        Text(
                            text = "User Identity",
                            color = colors.primaryText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp,
                            modifier = Modifier.testTag("profile_screen_title")
                        )
                    }
                }

                IconButton(
                    onClick = onNavigateToSettings,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = colors.primaryText,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Character 3D Vessel Stage Presentation Layer
        CharacterStagePresentation(
            characterConfig = uiState.characterConfig,
            onCustomizeClick = onNavigateToCharacterEditor
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 3. User Identity Core (Avatar + Display Name + Mantra + Edit Controls)
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            border = borders.subtle
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        VoidAvatar(
                            displayName = user.displayName,
                            avatarShape = uiState.avatarShape,
                            size = 64.dp
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.displayName,
                                color = colors.primaryText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                                modifier = Modifier.testTag("profile_display_name")
                            )

                            Text(
                                text = "@${user.originalName}",
                                color = colors.mutedText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal
                            )

                            if (user.isAnonymous) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.accent.copy(alpha = 0.15f))
                                        .border(BorderStroke(0.6.dp, colors.accentBright.copy(alpha = 0.4f)), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                        .testTag("guest_account_badge")
                                ) {
                                    Text(
                                        text = "Guest Account",
                                        color = colors.primaryText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    if (!uiState.isEditing) {
                        OutlinedButton(
                            onClick = {
                                editInput = user.displayName
                                onStartEditing()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.primaryText)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit", color = colors.primaryText, fontSize = 12.5.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bio / Resonance Statement
                Text(
                    text = uiState.bio,
                    color = colors.secondaryText,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                // Inline Editing Container
                if (uiState.isEditing) {
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = editInput,
                        onValueChange = { if (it.length <= 30) editInput = it },
                        label = { Text("New Display Name", color = colors.secondaryText) },
                        supportingText = {
                            Text(
                                text = "${editInput.trim().length}/30 characters (min 2)",
                                color = colors.mutedText,
                                fontSize = 11.sp
                            )
                        },
                        singleLine = true,
                        enabled = !uiState.isSaving,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.primaryText,
                            unfocusedTextColor = colors.primaryText,
                            focusedBorderColor = colors.accentBright,
                            unfocusedBorderColor = colors.borderSubtle
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_display_name_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onCancelEditing,
                            enabled = !uiState.isSaving,
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("cancel_edit_button")
                        ) {
                            Text("Cancel", color = colors.secondaryText)
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .size(24.dp)
                                    .testTag("save_profile_loading"),
                                color = colors.accentBright
                            )
                        } else {
                            Button(
                                onClick = { onSaveDisplayName(editInput) },
                                enabled = editInput.trim().length in 2..30,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentBright),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("save_edit_button")
                            ) {
                                Text(
                                    "Save",
                                    color = if (isDark) colors.background else Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 4. Cohesive Game Character Stat Block
        ProfileStatBlock(
            followersCount = uiState.followersCount,
            followingCount = uiState.followingCount,
            postsCount = uiState.postsCount,
            onFollowersClick = onFollowersClick,
            onFollowingClick = onFollowingClick,
            onPostsClick = { selectedTab = 0 }
        )

        // 5. Error & Success Banners
        uiState.errorMessage?.let { error ->
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFE53935).copy(alpha = 0.15f))
                    .border(BorderStroke(0.8.dp, Color(0xFFE53935).copy(alpha = 0.4f)), RoundedCornerShape(14.dp))
                    .padding(12.dp)
                    .testTag("profile_error_banner")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = error,
                        color = Color(0xFFFF8A80),
                        fontSize = 12.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onClearMessages,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss error", tint = Color(0xFFFF8A80), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        uiState.successMessage?.let { success ->
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.accent.copy(alpha = 0.18f))
                    .border(BorderStroke(0.8.dp, colors.accentBright.copy(alpha = 0.5f)), RoundedCornerShape(14.dp))
                    .padding(12.dp)
                    .testTag("profile_success_banner")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = success,
                        color = colors.primaryText,
                        fontSize = 12.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onClearMessages,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss success", tint = colors.primaryText, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 6. Profile Section Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = colors.primaryText,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = colors.accentBright,
                    height = 2.dp
                )
            },
            divider = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(colors.borderSubtle.copy(alpha = 0.35f))
                )
            }
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    modifier = Modifier.sizeIn(minHeight = 48.dp),
                    text = {
                        Text(
                            text = title,
                            color = if (selectedTab == index) colors.primaryText else colors.mutedText,
                            fontSize = 11.5.sp,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 1.2.sp
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 7. Tab Content Sections
        when (selectedTab) {
            // TAB 0: User's Echoes / Posts
            0 -> {
                if (uiState.userPosts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No echoes shared yet.",
                            color = colors.secondaryText,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        uiState.userPosts.forEach { post ->
                            VoidPostItem(
                                post = post,
                                onLikeClick = { onLikePost(post) },
                                onCommentClick = { onCommentPost(post) },
                                onAuthorClick = { onShowFeedback("Viewing your own profile.") },
                                onCopyFeedback = onShowFeedback,
                                isLikeEnabled = !uiState.inFlightLikePostIds.contains(post.id)
                            )
                        }
                    }
                }
            }

            // TAB 1: Protected Identity Telemetry (Preserves all required legacy test tags)
            1 -> {
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_card"),
                    shape = RoundedCornerShape(18.dp),
                    border = borders.subtle
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "IDENTITY TELEMETRY",
                            color = colors.mutedText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Original Name
                        Text(text = "Original Name (Immutable)", color = colors.secondaryText, fontSize = 11.5.sp)
                        Text(
                            text = user.originalName,
                            color = colors.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.testTag("profile_original_name")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // UID
                        Text(text = "Permanent Identifier (UID)", color = colors.secondaryText, fontSize = 11.5.sp)
                        Text(
                            text = user.uid,
                            color = colors.primaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.testTag("profile_uid")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Email
                        Text(text = "Email Address", color = colors.secondaryText, fontSize = 11.5.sp)
                        Text(
                            text = if (!user.email.isNullOrBlank()) user.email else if (user.isAnonymous) "Guest Account (No email)" else "Not provided",
                            color = colors.primaryText,
                            fontSize = 13.5.sp,
                            modifier = Modifier.testTag("profile_email")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Account Created
                        Text(text = "Account Created", color = colors.secondaryText, fontSize = 11.5.sp)
                        val formattedDate = remember(user.createdAt) {
                            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US)
                            sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                            sdf.format(Date(user.createdAt))
                        }
                        Text(
                            text = formattedDate,
                            color = colors.primaryText,
                            fontSize = 13.5.sp,
                            modifier = Modifier.testTag("profile_created_at")
                        )
                    }
                }
            }

            // TAB 2: Vessel Customization Foundation (Extensible Shapes & Atmosphere)
            2 -> {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = borders.subtle
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "AVATAR SHAPE GEOMETRY",
                            color = colors.mutedText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Configure the event-horizon boundary of your digital identity:",
                            color = colors.secondaryText,
                            fontSize = 12.5.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Avatar Shape Selector Chips
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(AvatarShape.entries) { shape ->
                                val isSelected = uiState.avatarShape == shape
                                Box(
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp, minWidth = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSelected) colors.accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.04f))
                                        .border(
                                            BorderStroke(
                                                1.dp,
                                                if (isSelected) colors.accentBright else colors.borderSubtle.copy(alpha = 0.4f)
                                            ),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = ripple(radius = 24.dp),
                                            role = Role.Button,
                                            onClick = { onSelectAvatarShape(shape) }
                                        )
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = shape.label,
                                        color = if (isSelected) colors.primaryText else colors.secondaryText,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Environment Telemetry
                        Text(
                            text = "ACTIVE ENVIRONMENT",
                            color = colors.mutedText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isDark) "Night Forest (Subtle Void Black)" else "Sky (Atmospheric Luminescence)",
                            color = colors.primaryText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = onNavigateToSettings,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.sizeIn(minHeight = 48.dp)
                        ) {
                            Text("Change Environment in Settings", color = colors.primaryText, fontSize = 12.sp)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "3D VESSEL ARCHITECTURE",
                            color = colors.mutedText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Sculpt your digital identity in real time with continuous parameter manipulation.",
                            color = colors.secondaryText,
                            fontSize = 12.5.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = onNavigateToCharacterEditor,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentBright),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = 48.dp)
                                .testTag("open_vessel_editor_button")
                        ) {
                            Text(
                                "Open 3D Vessel Forge",
                                color = if (isDark) colors.background else Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // 8. Sign Out Section
        Button(
            onClick = onSignOut,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935).copy(alpha = 0.2f)),
            border = BorderStroke(1.dp, Color(0xFFE53935).copy(alpha = 0.5f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 48.dp)
                .testTag("profile_sign_out_button")
        ) {
            Text("Sign Out of VOID", color = Color(0xFFFF8A80), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }

        Spacer(modifier = Modifier.height(96.dp))
        }

        uiState.feedbackMessage?.let { feedback ->
            VoidInteractionFeedbackPill(
                message = feedback,
                onDismiss = onClearFeedback,
                testTag = "profile_feedback_banner",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 92.dp)
            )
        }
    }
}
