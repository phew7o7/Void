package com.example.feature.community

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.horror.HorrorTrigger
import com.example.core.ui.horror.LocalAnomalyManager
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.domain.model.Post
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityMember
import com.example.feature.community.model.CommunityMembershipStatus
import com.example.feature.community.model.CommunityRole
import com.example.feature.community.model.CommunityType
import com.example.feature.feed.components.VoidInteractionFeedbackPill
import com.example.feature.feed.components.VoidPostItem
import com.example.feature.profile.components.VoidAvatar
import kotlinx.coroutines.delay

/**
 * VOID Community Detail Screen
 *
 * Dedicated space combining Reddit-like structure with VOID spatial architecture:
 * - Environmental atmospheric header
 * - Non-color reliant public/private access badges
 * - Transmissions, About, Members, and Rules tabs
 * - Privacy gating for private groups
 * - Moderation information and tools affordance
 */
@Composable
fun CommunityDetailScreen(
    uiState: CommunityDetailUiState,
    currentUserId: String,
    onNavigateBack: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onToggleMembership: () -> Unit,
    onPostClick: (Post) -> Unit = {},
    onLikeClick: (Post) -> Unit = {},
    onAuthorClick: (Post) -> Unit = {},
    onShowFeedback: (String) -> Unit = {},
    onClearFeedback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val isDark = colors.isDark

    val community = uiState.community
    val tabTitles = listOf("TRANSMISSIONS", "ABOUT", "MEMBERS", "RULES")

    LaunchedEffect(uiState.userMessage) {
        if (uiState.userMessage != null) {
            delay(2600L)
            onClearFeedback()
        }
    }

    if (community == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.accentBright)
        }
        return
    }

    val isPrivate = community.type == CommunityType.PRIVATE_GROUP
    val isRestricted = isPrivate && !community.isMember

    val anomalyManager = LocalAnomalyManager.current
    LaunchedEffect(community.id) {
        anomalyManager?.processTrigger(HorrorTrigger.OnCommunityOpen(community.id))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("community_detail_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // 1. Top Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("community_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                Spacer(modifier = Modifier.width(6.dp))

                Column {
                    Text(
                        text = community.handle,
                        color = colors.mutedText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = community.name,
                        color = colors.primaryText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Moderation Info / Mod Tools affordance
            if (uiState.isModerator) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accent.copy(alpha = 0.15f))
                        .border(borders.subtle, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("mod_tools_badge")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Moderator",
                            tint = colors.accentBright,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "MOD",
                            color = colors.primaryText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }

        // 2. Environmental Atmospheric Community Hero
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = borders.subtle
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Environmental Radial Gradient
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(community.accentColor).copy(alpha = if (isDark) 0.22f else 0.12f),
                                        Color.Transparent
                                    ),
                                    radius = 240f
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Community Glyph Avatar
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(Color(community.accentColor).copy(alpha = 0.2f))
                                        .border(BorderStroke(1.5.dp, Color(community.accentColor)), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = community.avatarGlyph,
                                        color = Color(community.accentColor),
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = community.name,
                                        color = colors.primaryText,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    // Non-color reliant Access Badge
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPrivate) Icons.Default.Lock else Icons.Default.Public,
                                            contentDescription = null,
                                            tint = if (isPrivate) Color(0xFFFFAB00) else colors.accentBright,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isPrivate) "PRIVATE ENCLAVE" else "PUBLIC NEXUS",
                                            color = colors.mutedText,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.2.sp
                                        )
                                    }
                                }
                            }

                            // Membership Action Button
                            if (community.isMember) {
                                OutlinedButton(
                                    onClick = onToggleMembership,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("community_join_toggle_button")
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.accentBright)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Joined", color = colors.primaryText, fontSize = 12.sp)
                                }
                            } else if (community.membershipStatus == CommunityMembershipStatus.PENDING_APPROVAL) {
                                OutlinedButton(
                                    onClick = onToggleMembership,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("community_join_toggle_button")
                                ) {
                                    Text("Requested", color = Color(0xFFFFAB00), fontSize = 12.sp)
                                }
                            } else {
                                Button(
                                    onClick = onToggleMembership,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = if (isPrivate) Color(0xFFFFAB00) else colors.accentBright),
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("community_join_toggle_button")
                                ) {
                                    Text(
                                        text = if (isPrivate) "Request Access" else "Join Sector",
                                        color = if (isDark) colors.background else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Tagline
                        Text(
                            text = community.tagline,
                            color = colors.secondaryText,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Telemetry Counters
                        Text(
                            text = "${community.memberCount} Voyagers  •  ${community.activeVoyagersCount} Currently Attuned",
                            color = colors.mutedText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // 3. Compact Navigation Tabs
        TabRow(
            selectedTabIndex = uiState.selectedTab,
            containerColor = Color.Transparent,
            contentColor = colors.primaryText,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[uiState.selectedTab]),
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
                    selected = uiState.selectedTab == index,
                    onClick = { onSelectTab(index) },
                    modifier = Modifier.sizeIn(minHeight = 48.dp),
                    text = {
                        Text(
                            text = title,
                            color = if (uiState.selectedTab == index) colors.primaryText else colors.mutedText,
                            fontSize = 11.sp,
                            fontWeight = if (uiState.selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 1.1.sp
                        )
                    }
                )
            }
        }

        // 4. Tab Content Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (uiState.selectedTab) {
                // TAB 0: TRANSMISSIONS (FEED)
                0 -> {
                    if (isRestricted) {
                        RestrictedSectorGate(
                            community = community,
                            onRequestAccess = onToggleMembership
                        )
                    } else if (uiState.posts.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No transmissions in this sector yet.", color = colors.secondaryText, fontSize = 13.5.sp)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(uiState.posts, key = { it.id }) { post ->
                                VoidPostItem(
                                    post = post,
                                    onLikeClick = { onLikeClick(post) },
                                    onCommentClick = { onPostClick(post) },
                                    onAuthorClick = { onAuthorClick(post) },
                                    onCopyFeedback = onShowFeedback,
                                    contextBadge = community.handle,
                                    communityId = community.id,
                                    isLikeEnabled = !uiState.inFlightLikePostIds.contains(post.id)
                                )
                            }
                        }
                    }
                }

                // TAB 1: ABOUT
                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            GlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = borders.subtle
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "SECTOR CHARTER",
                                        color = colors.mutedText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = community.description,
                                        color = colors.primaryText,
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }

                        item {
                            GlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = borders.subtle
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "SECTOR TELEMETRY",
                                        color = colors.mutedText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TelemetryRow("Sector Classification", if (isPrivate) "Private Restricted Enclave" else "Public Open Nexus")
                                    TelemetryRow("Foundation Timestamp", "Cycle 1 // Genesis Expanse")
                                    TelemetryRow("Total Enrolled Voyagers", "${community.memberCount}")
                                    TelemetryRow("Harmonic Rules Count", "${community.rules.size} Protocols")
                                }
                            }
                        }
                    }
                }

                // TAB 2: MEMBERS
                2 -> {
                    if (isRestricted) {
                        RestrictedSectorGate(
                            community = community,
                            onRequestAccess = onToggleMembership
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(uiState.members, key = { it.userId }) { member ->
                                CommunityMemberRow(member = member)
                            }
                        }
                    }
                }

                // TAB 3: RULES
                3 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(community.rules, key = { it.id }) { rule ->
                            GlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = borders.subtle
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(colors.accent.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${rule.order}",
                                                color = colors.accentBright,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = rule.title,
                                            color = colors.primaryText,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = rule.description,
                                        color = colors.secondaryText,
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        uiState.userMessage?.let { feedback ->
            VoidInteractionFeedbackPill(
                message = feedback,
                onDismiss = onClearFeedback,
                testTag = "community_feedback_banner",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            )
        }
    }
}

@Composable
private fun RestrictedSectorGate(
    community: Community,
    onRequestAccess: () -> Unit
) {
    val colors = LocalVoidColors.current
    val isDark = colors.isDark

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFAB00).copy(alpha = 0.12f))
                    .border(BorderStroke(1.dp, Color(0xFFFFAB00).copy(alpha = 0.4f)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Restricted Access",
                    tint = Color(0xFFFFAB00),
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Restricted Sector Frequencies",
                color = colors.primaryText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Transmissions in ${community.name} are reserved for attuned members. Submit an attunement request to participate in this enclave.",
                color = colors.secondaryText,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onRequestAccess,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFAB00)),
                modifier = Modifier.sizeIn(minHeight = 48.dp)
            ) {
                Text(
                    text = if (community.membershipStatus == CommunityMembershipStatus.PENDING_APPROVAL) "Request Pending" else "Request Access",
                    color = if (isDark) colors.background else Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CommunityMemberRow(member: CommunityMember) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current

    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = borders.subtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VoidAvatar(
                    displayName = member.displayName,
                    avatarShape = member.avatarShape,
                    size = 40.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = member.displayName,
                        color = colors.primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Voyager",
                        color = colors.mutedText,
                        fontSize = 11.sp
                    )
                }
            }

            // Role Badge
            val roleLabel = when (member.role) {
                CommunityRole.FOUNDER -> "FOUNDER"
                CommunityRole.MODERATOR -> "MOD"
                CommunityRole.MEMBER -> "MEMBER"
                CommunityRole.VISITOR -> "VISITOR"
            }
            val roleColor = when (member.role) {
                CommunityRole.FOUNDER -> colors.accentBright
                CommunityRole.MODERATOR -> Color(0xFFFFAB00)
                else -> colors.mutedText
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(roleColor.copy(alpha = 0.12f))
                    .border(BorderStroke(0.6.dp, roleColor.copy(alpha = 0.4f)), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = roleLabel,
                    color = roleColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun TelemetryRow(label: String, value: String) {
    val colors = LocalVoidColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = colors.secondaryText, fontSize = 12.5.sp)
        Text(text = value, color = colors.primaryText, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
    }
}
