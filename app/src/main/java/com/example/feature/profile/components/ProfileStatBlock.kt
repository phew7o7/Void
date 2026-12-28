package com.example.feature.profile.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors

/**
 * VOID Game-Character Stat Block
 *
 * Cohesive telemetry module presenting character and social resonance metrics:
 * Followers, Following, and Echoes/Posts with gaming-inspired precision.
 */
@Composable
fun ProfileStatBlock(
    followersCount: Long,
    followingCount: Long,
    postsCount: Long,
    onFollowersClick: () -> Unit = {},
    onFollowingClick: () -> Unit = {},
    onPostsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_stat_block"),
        shape = RoundedCornerShape(16.dp),
        border = borders.subtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Followers Metric
            StatColumn(
                label = "FOLLOWERS",
                value = followersCount.toString(),
                onClick = onFollowersClick,
                testTag = "followers_stat_button",
                contentDescription = "$followersCount followers",
                modifier = Modifier.weight(1f)
            )

            VerticalDivider(
                modifier = Modifier.height(28.dp),
                thickness = 0.5.dp,
                color = colors.borderSubtle.copy(alpha = 0.35f)
            )

            // 2. Following Metric
            StatColumn(
                label = "FOLLOWING",
                value = followingCount.toString(),
                onClick = onFollowingClick,
                testTag = "following_stat_button",
                contentDescription = "$followingCount following",
                modifier = Modifier.weight(1f)
            )

            VerticalDivider(
                modifier = Modifier.height(28.dp),
                thickness = 0.5.dp,
                color = colors.borderSubtle.copy(alpha = 0.35f)
            )

            // 3. Echoes / Posts Metric
            StatColumn(
                label = "ECHOES",
                value = postsCount.toString(),
                onClick = onPostsClick,
                testTag = "posts_stat_button",
                contentDescription = "$postsCount echoes shared",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatColumn(
    label: String,
    value: String,
    onClick: () -> Unit,
    testTag: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current

    Column(
        modifier = modifier
            .sizeIn(minHeight = 48.dp, minWidth = 48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(radius = 36.dp),
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
            }
            .testTag(testTag)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = value,
            color = colors.primaryText,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp
        )

        Text(
            text = label,
            color = colors.mutedText,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp
        )
    }
}
