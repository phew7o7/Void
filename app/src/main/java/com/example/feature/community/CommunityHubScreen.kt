package com.example.feature.community

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityMembershipStatus
import com.example.feature.community.model.CommunityType

/**
 * VOID Communities Hub Screen
 *
 * Reddit-like community discovery harmonized with the VOID spatial glass aesthetic.
 * Clearly separates Public Nexus sectors from Private Restricted Enclaves.
 */
@Composable
fun CommunityHubScreen(
    uiState: CommunityHubUiState,
    filteredCommunities: List<Community>,
    onNavigateBack: () -> Unit,
    onCommunityClick: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterSelect: (CommunityFilter) -> Unit,
    onToggleJoin: (Community) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val isDark = colors.isDark

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("community_hub_screen")
    ) {
        // 1. Top Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("hub_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.primaryText,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column {
                Text(
                    text = "VOID // COMMUNITIES",
                    color = colors.mutedText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp
                )
                Text(
                    text = "Sectors & Enclaves",
                    color = colors.primaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    modifier = Modifier.testTag("community_hub_title")
                )
            }
        }

        // 2. Search Field
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Filter sector frequencies...", color = colors.mutedText, fontSize = 13.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = colors.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText,
                    focusedBorderColor = colors.accentBright,
                    unfocusedBorderColor = colors.borderSubtle.copy(alpha = 0.5f),
                    focusedContainerColor = if (isDark) Color(0xFF14181A).copy(alpha = 0.7f) else Color(0xFFF0F3F5).copy(alpha = 0.7f),
                    unfocusedContainerColor = if (isDark) Color(0xFF14181A).copy(alpha = 0.4f) else Color(0xFFF0F3F5).copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_communities_field")
            )
        }

        // 3. Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filterOptions = listOf(
                CommunityFilter.ALL to "ALL HUBS",
                CommunityFilter.PUBLIC to "PUBLIC NEXUS",
                CommunityFilter.PRIVATE to "PRIVATE ENCLAVES",
                CommunityFilter.JOINED to "MY CIRCLES"
            )
            items(filterOptions) { (f, label) ->
                val isSelected = uiState.filter == f
                Box(
                    modifier = Modifier
                        .sizeIn(minHeight = 36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) colors.accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.04f))
                        .border(
                            BorderStroke(
                                1.dp,
                                if (isSelected) colors.accentBright else colors.borderSubtle.copy(alpha = 0.4f)
                            ),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onFilterSelect(f) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) colors.primaryText else colors.secondaryText,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // 4. Communities Stream
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                uiState.isLoading -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(36.dp),
                            color = colors.accentBright,
                            strokeWidth = 2.5.dp
                        )
                    }
                }

                filteredCommunities.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No matching community sectors found.",
                            color = colors.secondaryText,
                            fontSize = 14.sp
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredCommunities, key = { it.id }) { community ->
                            CommunityCard(
                                community = community,
                                onClick = { onCommunityClick(community.id) },
                                onToggleJoin = { onToggleJoin(community) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityCard(
    community: Community,
    onClick: () -> Unit,
    onToggleJoin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val isDark = colors.isDark
    val isPrivate = community.type == CommunityType.PRIVATE_GROUP

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("community_card_${community.id}"),
        shape = RoundedCornerShape(18.dp),
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(),
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Community Avatar Glyph
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(community.accentColor).copy(alpha = 0.15f))
                            .border(BorderStroke(1.dp, Color(community.accentColor).copy(alpha = 0.5f)), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = community.avatarGlyph,
                            color = Color(community.accentColor),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = community.name,
                            color = colors.primaryText,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = community.handle,
                            color = colors.mutedText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Public / Private Access Badge (Non-color reliant indicator)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isPrivate) Color(0xFFFFAB00).copy(alpha = 0.12f) else colors.accent.copy(alpha = 0.12f))
                        .border(
                            BorderStroke(0.6.dp, if (isPrivate) Color(0xFFFFAB00).copy(alpha = 0.4f) else colors.accentBright.copy(alpha = 0.4f)),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isPrivate) Icons.Default.Lock else Icons.Default.Public,
                            contentDescription = if (isPrivate) "Private Sector" else "Public Sector",
                            tint = if (isPrivate) Color(0xFFFFAB00) else colors.accentBright,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isPrivate) "PRIVATE" else "PUBLIC",
                            color = colors.primaryText,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tagline
            Text(
                text = community.tagline,
                color = colors.secondaryText,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Footer Telemetry & Membership Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${community.memberCount} Voyagers • ${community.activeVoyagersCount} Attuned",
                    color = colors.mutedText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )

                if (community.isMember) {
                    OutlinedButton(
                        onClick = onToggleJoin,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.sizeIn(minHeight = 40.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.accentBright)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Joined", color = colors.primaryText, fontSize = 11.5.sp)
                    }
                } else if (community.membershipStatus == CommunityMembershipStatus.PENDING_APPROVAL) {
                    OutlinedButton(
                        onClick = onToggleJoin,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.sizeIn(minHeight = 40.dp)
                    ) {
                        Text("Requested", color = Color(0xFFFFAB00), fontSize = 11.5.sp)
                    }
                } else {
                    Button(
                        onClick = onToggleJoin,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (isPrivate) Color(0xFFFFAB00) else colors.accentBright),
                        modifier = Modifier.sizeIn(minHeight = 40.dp)
                    ) {
                        Text(
                            text = if (isPrivate) "Request Access" else "Join Sector",
                            color = if (isDark) colors.background else Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
