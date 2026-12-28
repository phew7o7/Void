package com.example.core.ui.navigation

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.components.FloatingNavPlacement
import com.example.core.ui.components.FloatingNavTokens
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.LocalVoidShapes

/**
 * VOID Floating Navigation Destination Model
 */
data class VoidNavDestination(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val testTag: String
)

val CanonicalVoidDestinations = listOf(
    VoidNavDestination("feed", "Feed", Icons.Default.Home, "floating_nav_item_feed"),
    VoidNavDestination("search", "Search", Icons.Default.Search, "floating_nav_item_search"),
    VoidNavDestination("notifications", "Notifications", Icons.Default.Notifications, "floating_nav_item_notifications"),
    VoidNavDestination("profile", "Profile", Icons.Default.Person, "floating_nav_item_profile")
)

/**
 * VOID Floating Navigation Island
 *
 * Core component for UI-2A:
 * - Floats gracefully above screen content
 * - Horizontal capsule crafted with environmental glass
 * - Subtle ambient depth and soft border
 * - Gravitational center: Elevated Create action (+)
 * - Motion-aware scroll reaction (Off, Reduced, Normal, Enhanced)
 * - Accessible semantics with distinct active dot indicator
 */
@Composable
fun VoidFloatingNavIsland(
    currentRoute: String?,
    unreadNotificationsCount: Int,
    isVisible: Boolean,
    onNavigate: (String) -> Unit,
    onCreateAction: () -> Unit,
    modifier: Modifier = Modifier,
    placement: FloatingNavPlacement = FloatingNavPlacement.BOTTOM
) {
    val motion = LocalVoidMotion.current
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val tokens = remember { FloatingNavTokens() }

    // Motion-aware translation & alpha
    val animatedTranslationY by animateDpAsState(
        targetValue = when {
            isVisible -> 0.dp
            motion.level == MotionLevel.OFF -> 120.dp
            motion.level == MotionLevel.REDUCED -> 24.dp
            motion.level == MotionLevel.NORMAL -> 96.dp
            else -> 104.dp
        },
        animationSpec = when (motion.level) {
            MotionLevel.OFF -> snap()
            MotionLevel.REDUCED -> tween(durationMillis = 180)
            MotionLevel.NORMAL -> spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
            MotionLevel.ENHANCED -> spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        },
        label = "NavTranslationY"
    )

    val animatedAlpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = when (motion.level) {
            MotionLevel.OFF -> snap()
            MotionLevel.REDUCED -> tween(durationMillis = 180)
            else -> tween(durationMillis = 240)
        },
        label = "NavAlpha"
    )

    val animatedScale by animateFloatAsState(
        targetValue = when {
            isVisible -> 1f
            motion.level == MotionLevel.ENHANCED -> 0.90f
            motion.level == MotionLevel.NORMAL -> 0.95f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "NavScale"
    )

    // Environmental glass gradient with specular reflection
    val glassBrush = remember(colors.glassSurfaceElevated, colors.environmentalTint, colors.isDark) {
        val topSpecular = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.40f)
        Brush.verticalGradient(
            0.0f to Color(
                red = (colors.glassSurfaceElevated.red * 0.85f + topSpecular.red * 0.15f).coerceIn(0f, 1f),
                green = (colors.glassSurfaceElevated.green * 0.85f + topSpecular.green * 0.15f).coerceIn(0f, 1f),
                blue = (colors.glassSurfaceElevated.blue * 0.85f + topSpecular.blue * 0.15f).coerceIn(0f, 1f),
                alpha = 0.94f
            ),
            0.6f to colors.glassSurfaceElevated.copy(alpha = 0.88f),
            1.0f to Color(
                red = (colors.glassSurfaceElevated.red * 0.92f + colors.environmentalTint.red * 0.08f).coerceIn(0f, 1f),
                green = (colors.glassSurfaceElevated.green * 0.92f + colors.environmentalTint.green * 0.08f).coerceIn(0f, 1f),
                blue = (colors.glassSurfaceElevated.blue * 0.92f + colors.environmentalTint.blue * 0.08f).coerceIn(0f, 1f),
                alpha = 0.92f
            )
        )
    }

    // Split destinations into left pair and right pair to position Create as gravitational center
    val feedDest = CanonicalVoidDestinations[0]
    val searchDest = CanonicalVoidDestinations[1]
    val notifDest = CanonicalVoidDestinations[2]
    val profileDest = CanonicalVoidDestinations[3]

    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = animatedTranslationY.toPx()
                alpha = animatedAlpha
                scaleX = animatedScale
                scaleY = animatedScale
            }
            .padding(horizontal = tokens.floatingMarginHorizontal)
            .shadow(
                elevation = 10.dp,
                shape = tokens.shape,
                clip = false,
                ambientColor = if (colors.isDark) Color.Black.copy(alpha = 0.65f) else Color(0x281B3247),
                spotColor = if (colors.isDark) Color.Black.copy(alpha = 0.40f) else Color(0x18000000)
            )
            .clip(tokens.shape)
            .background(glassBrush)
            .border(borders.subtle, tokens.shape)
            .height(tokens.barHeight)
            .widthIn(max = 380.dp)
            .fillMaxWidth()
            .testTag("floating_nav_island"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Feed
            FloatingNavItem(
                destination = feedDest,
                isSelected = (currentRoute == feedDest.route),
                badgeCount = 0,
                onClick = { onNavigate(feedDest.route) }
            )

            // 2. Search
            FloatingNavItem(
                destination = searchDest,
                isSelected = (currentRoute == searchDest.route),
                badgeCount = 0,
                onClick = { onNavigate(searchDest.route) }
            )

            // 3. Central Prominent Create Action (Gravitational Center)
            FloatingNavCreateAction(
                onClick = onCreateAction
            )

            // 4. Notifications
            FloatingNavItem(
                destination = notifDest,
                isSelected = (currentRoute == notifDest.route),
                badgeCount = unreadNotificationsCount,
                onClick = { onNavigate(notifDest.route) }
            )

            // 5. Profile
            FloatingNavItem(
                destination = profileDest,
                isSelected = (currentRoute == profileDest.route),
                badgeCount = 0,
                onClick = { onNavigate(profileDest.route) }
            )
        }
    }
}

/**
 * Standard Floating Navigation Item with comfortable touch targets and accessible semantics.
 */
@Composable
private fun FloatingNavItem(
    destination: VoidNavDestination,
    isSelected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val shapes = LocalVoidShapes.current
    val interactionSource = remember { MutableInteractionSource() }

    val pillBackground = if (isSelected) {
        if (colors.isDark) Color.White.copy(alpha = 0.08f) else colors.accent.copy(alpha = 0.14f)
    } else {
        Color.Transparent
    }

    val iconTint = if (isSelected) {
        colors.primaryText
    } else {
        colors.mutedText
    }

    val itemShape = RoundedCornerShape(18.dp)
    val itemBorder = if (isSelected) {
        BorderStroke(1.dp, if (colors.isDark) Color.White.copy(alpha = 0.20f) else colors.accentBright.copy(alpha = 0.35f))
    } else null

    Box(
        modifier = modifier
            .sizeIn(minWidth = 52.dp, minHeight = 48.dp)
            .clip(itemShape)
            .background(pillBackground)
            .then(
                if (itemBorder != null) {
                    Modifier.border(itemBorder, itemShape)
                } else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.primaryText),
                role = Role.Tab,
                onClick = onClick
            )
            .semantics {
                role = Role.Tab
                selected = isSelected
                contentDescription = "${destination.title}${if (isSelected) ", selected" else ""}${if (badgeCount > 0) ", $badgeCount new notifications" else ""}"
            }
            .testTag(destination.testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (badgeCount > 0) {
                BadgedBox(
                    badge = {
                        Badge(
                            containerColor = colors.accentBright,
                            contentColor = if (colors.isDark) colors.background else Color.White
                        ) {
                            Text(
                                text = if (badgeCount > 99) "99+" else "$badgeCount",
                                fontSize = 10.sp
                            )
                        }
                    }
                ) {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = destination.icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            // Non-color selection indicator: Animated horizontal micro-pill
            val indicatorWidth by animateDpAsState(
                targetValue = if (isSelected) 14.dp else 0.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "IndicatorWidth"
            )

            Box(
                modifier = Modifier
                    .height(3.dp)
                    .width(indicatorWidth)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(
                        if (isSelected) {
                            if (colors.isDark) Color.White.copy(alpha = 0.85f) else colors.accentBright
                        } else Color.Transparent
                    )
            )
        }
    }
}

/**
 * Gravitational Center: Prominent Create Action (+)
 *
 * Visually integrated into the floating island with dark smoked glass depth,
 * subtle soft-white border, and interactive press physics.
 */
@Composable
private fun FloatingNavCreateAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "CreateActionScale"
    )

    val capsuleShape = RoundedCornerShape(23.dp)

    val createBrush = remember(colors.elevatedSurface, colors.isDark, isPressed) {
        val topSpecular = if (isPressed) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f)
        Brush.verticalGradient(
            0.0f to Color(
                red = (colors.elevatedSurface.red * 0.82f + topSpecular.red * 0.18f).coerceIn(0f, 1f),
                green = (colors.elevatedSurface.green * 0.82f + topSpecular.green * 0.18f).coerceIn(0f, 1f),
                blue = (colors.elevatedSurface.blue * 0.82f + topSpecular.blue * 0.18f).coerceIn(0f, 1f),
                alpha = 0.96f
            ),
            1.0f to colors.elevatedSurface.copy(alpha = 0.90f)
        )
    }

    Box(
        modifier = modifier
            .scale(scale)
            .sizeIn(minWidth = 54.dp, minHeight = 48.dp)
            .height(46.dp)
            .width(54.dp)
            .shadow(
                elevation = if (isPressed) 2.dp else 4.dp,
                shape = capsuleShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.30f)
            )
            .clip(capsuleShape)
            .background(createBrush)
            .border(
                BorderStroke(
                    width = 1.2.dp,
                    color = if (isPressed) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.28f)
                ),
                capsuleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.primaryText),
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                role = Role.Button
                contentDescription = "Create Post"
            }
            .testTag("floating_nav_create_action"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            tint = colors.primaryText,
            modifier = Modifier.size(26.dp)
        )
    }
}

/**
 * Extensible entry point supporting both Bottom Floating Navigation and future Side Rail placement.
 */
@Composable
fun VoidFloatingNav(
    currentRoute: String?,
    unreadNotificationsCount: Int,
    isVisible: Boolean,
    onNavigate: (String) -> Unit,
    onCreateAction: () -> Unit,
    modifier: Modifier = Modifier,
    placement: FloatingNavPlacement = FloatingNavPlacement.BOTTOM
) {
    when (placement) {
        FloatingNavPlacement.BOTTOM -> {
            VoidFloatingNavIsland(
                currentRoute = currentRoute,
                unreadNotificationsCount = unreadNotificationsCount,
                isVisible = isVisible,
                onNavigate = onNavigate,
                onCreateAction = onCreateAction,
                modifier = modifier
            )
        }
        FloatingNavPlacement.SIDE_RAIL -> {
            VoidFloatingNavSideRail(
                currentRoute = currentRoute,
                unreadNotificationsCount = unreadNotificationsCount,
                isVisible = isVisible,
                onNavigate = onNavigate,
                onCreateAction = onCreateAction,
                modifier = modifier
            )
        }
    }
}

/**
 * Vertical Floating Rail architectural implementation for wide screens and future side navigation.
 */
@Composable
fun VoidFloatingNavSideRail(
    currentRoute: String?,
    unreadNotificationsCount: Int,
    isVisible: Boolean,
    onNavigate: (String) -> Unit,
    onCreateAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val tokens = remember { FloatingNavTokens() }

    val glassBrush = remember(colors.glassSurfaceElevated, colors.environmentalTint, colors.isDark) {
        val topSpecular = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.40f)
        Brush.verticalGradient(
            0.0f to Color(
                red = (colors.glassSurfaceElevated.red * 0.85f + topSpecular.red * 0.15f).coerceIn(0f, 1f),
                green = (colors.glassSurfaceElevated.green * 0.85f + topSpecular.green * 0.15f).coerceIn(0f, 1f),
                blue = (colors.glassSurfaceElevated.blue * 0.85f + topSpecular.blue * 0.15f).coerceIn(0f, 1f),
                alpha = 0.94f
            ),
            1.0f to colors.glassSurfaceElevated.copy(alpha = 0.88f)
        )
    }

    Box(
        modifier = modifier
            .padding(start = 16.dp, top = 24.dp, bottom = 24.dp)
            .shadow(elevation = 8.dp, shape = tokens.shape, clip = false)
            .clip(tokens.shape)
            .background(glassBrush)
            .border(borders.subtle, tokens.shape)
            .width(tokens.barHeight)
            .heightIn(max = 420.dp)
            .testTag("floating_nav_side_rail"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CanonicalVoidDestinations.take(2).forEach { dest ->
                FloatingNavItem(
                    destination = dest,
                    isSelected = (currentRoute == dest.route),
                    badgeCount = 0,
                    onClick = { onNavigate(dest.route) }
                )
            }

            FloatingNavCreateAction(onClick = onCreateAction)

            CanonicalVoidDestinations.drop(2).forEach { dest ->
                FloatingNavItem(
                    destination = dest,
                    isSelected = (currentRoute == dest.route),
                    badgeCount = if (dest.route == "notifications") unreadNotificationsCount else 0,
                    onClick = { onNavigate(dest.route) }
                )
            }
        }
    }
}

private fun <T> snap(): androidx.compose.animation.core.SnapSpec<T> =
    androidx.compose.animation.core.snap()
