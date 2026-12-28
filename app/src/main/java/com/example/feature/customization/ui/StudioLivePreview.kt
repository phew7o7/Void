package com.example.feature.customization.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.theme.NightForestPalette
import com.example.core.ui.theme.SkyPalette
import com.example.core.ui.theme.VoidTheme
import com.example.feature.customization.model.CustomizationStudioState

enum class PreviewSurfaceTab(val label: String) {
    POST("Post"),
    PROFILE("Profile"),
    MESSAGE("Message"),
    COMMUNITY("Community"),
    NAVIGATION("Navigation")
}

/**
 * Interactive Live Preview Component for the Customization Studio.
 *
 * Visually showcases how the combined effect of theme, accent, glass, density, and motion
 * propagates across representative VOID surfaces (Feed, Profile, Chat, Communities, Navigation).
 */
@Composable
fun StudioLivePreview(
    state: CustomizationStudioState,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(PreviewSurfaceTab.POST) }

    val isNightForest = state.visualTheme == VisualTheme.NIGHT_FOREST
    val baseBackground = if (isNightForest) NightForestPalette.Obsidian else SkyPalette.Alabaster
    val previewBorderColor = if (isNightForest) Color.White.copy(alpha = 0.12f * state.borderIntensity)
    else Color.Black.copy(alpha = 0.10f * state.borderIntensity)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(baseBackground)
            .border(BorderStroke(1.dp, previewBorderColor), RoundedCornerShape(20.dp))
            .padding(14.dp)
            .testTag("studio_live_preview")
    ) {
        VoidTheme(
            visualTheme = state.visualTheme,
            accent = state.accent,
            motionLevel = state.motionLevel,
            layoutDensity = state.layoutDensity,
            glassOpacity = state.glassOpacity,
            borderIntensity = state.borderIntensity,
            atmosphereIntensity = state.atmosphereIntensity,
            enableEnvironmentalBackdrop = false
        ) {
            val colors = VoidTheme.colors
            val spacing = VoidTheme.spacing

            Column(modifier = Modifier.fillMaxWidth()) {
                // Header bar: Theme indicator + Horror Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.2f))
                                .border(BorderStroke(1.dp, colors.accentBright), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isNightForest) "◐" else "☁",
                                color = colors.accentBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isNightForest) "NIGHT FOREST" else "SKY",
                            color = colors.primaryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    // Active Horror Badge
                    val horrorTitle = state.horrorLevel.title.uppercase()
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.accent.copy(alpha = 0.12f))
                            .border(BorderStroke(1.dp, colors.borderSubtle), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.5.dp)
                    ) {
                        Text(
                            text = "HORROR: $horrorTitle (${state.horrorLevel.value})",
                            color = if (state.horrorLevel.value > 0) colors.accentBright else colors.mutedText,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Surface Tab Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface)
                        .border(BorderStroke(0.5.dp, colors.borderSubtle), RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PreviewSurfaceTab.entries.forEach { tab ->
                        val isSelected = activeTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) colors.accent else Color.Transparent)
                                .clickable { activeTab = tab }
                                .padding(vertical = 5.dp)
                                .testTag("preview_tab_${tab.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                color = if (isSelected) colors.primaryText else colors.secondaryText,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Multi-Surface Preview Viewport
                when (activeTab) {
                    PreviewSurfaceTab.POST -> FeedPostPreview()
                    PreviewSurfaceTab.PROFILE -> ProfilePreview()
                    PreviewSurfaceTab.MESSAGE -> ChatMessagePreview()
                    PreviewSurfaceTab.COMMUNITY -> CommunityPreview()
                    PreviewSurfaceTab.NAVIGATION -> NavigationIslandPreview()
                }
            }
        }
    }
}

@Composable
private fun FeedPostPreview() {
    val colors = VoidTheme.colors
    val spacing = VoidTheme.spacing

    GlassSurface(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.3f))
                        .border(BorderStroke(1.dp, colors.accentBright), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "W", color = colors.accentBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(text = "Wanderer #07", color = colors.primaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(text = "@wanderer • 2m ago", color = colors.mutedText, fontSize = 10.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Atmospheric breach detected near Sector 4. The glass density and ambient lighting are holding steady.",
                color = colors.primaryText,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Favorite, contentDescription = null, tint = colors.accentBright, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "24", color = colors.secondaryText, fontSize = 11.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = colors.mutedText, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "7", color = colors.secondaryText, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun ProfilePreview() {
    val colors = VoidTheme.colors
    val spacing = VoidTheme.spacing

    GlassSurface(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(BorderStroke(2.dp, colors.accentBright), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "◈", color = colors.accentBright, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(text = "Operator Sigma", color = colors.primaryText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(text = "Sector Observer • Reality Anchor", color = colors.mutedText, fontSize = 10.5.sp)

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surface)
                        .border(BorderStroke(0.5.dp, colors.borderSubtle), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(text = "142 Followers", color = colors.secondaryText, fontSize = 10.5.sp)
                }

                Button(
                    onClick = {},
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text("Attune", fontSize = 11.sp, color = colors.primaryText)
                }
            }
        }
    }
}

@Composable
private fun ChatMessagePreview() {
    val colors = VoidTheme.colors

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Incoming message
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Box(
                modifier = Modifier
                    .widthIn(max = 240.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.glassSurfaceElevated)
                    .border(BorderStroke(1.dp, colors.borderSubtle), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Column {
                    Text(text = "Are you observing the anomaly shift?", color = colors.primaryText, fontSize = 11.5.sp)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(text = "14:22", color = colors.mutedText, fontSize = 9.sp, modifier = Modifier.align(Alignment.End))
                }
            }
        }

        // Outgoing message
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                modifier = Modifier
                    .widthIn(max = 240.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.accent)
                    .border(BorderStroke(1.dp, colors.borderHighlight), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Column {
                    Text(text = "Confirmed. Parameters are attuned.", color = colors.primaryText, fontSize = 11.5.sp)
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(modifier = Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "14:23", color = colors.primaryText.copy(alpha = 0.7f), fontSize = 9.sp)
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(imageVector = Icons.Default.DoneAll, contentDescription = null, tint = colors.accentBright, modifier = Modifier.size(11.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityPreview() {
    val colors = VoidTheme.colors
    val spacing = VoidTheme.spacing

    GlassSurface(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surface)
                        .border(BorderStroke(1.dp, colors.accentBright), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "⌬", color = colors.accentBright, fontSize = 16.sp)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(text = "Sector Archives", color = colors.primaryText, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    Text(text = "348 Operators • Research", color = colors.secondaryText, fontSize = 10.sp)
                }
            }

            Button(
                onClick = {},
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text("Joined", fontSize = 11.sp, color = colors.primaryText)
            }
        }
    }
}

@Composable
private fun NavigationIslandPreview() {
    val colors = VoidTheme.colors

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.glassSurfaceElevated)
            .border(BorderStroke(1.5.dp, colors.borderHighlight), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = Icons.Default.Home, contentDescription = null, tint = colors.accentBright, modifier = Modifier.size(20.dp))
            Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = colors.mutedText, modifier = Modifier.size(20.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
                    .border(BorderStroke(1.dp, colors.accentBright), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "+", color = colors.primaryText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Icon(imageVector = Icons.Default.Notifications, contentDescription = null, tint = colors.mutedText, modifier = Modifier.size(20.dp))
            Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = colors.mutedText, modifier = Modifier.size(20.dp))
        }
    }
}
