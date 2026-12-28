package com.example.feature.profile.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.feature.character.engine3d.Character3DRenderer
import com.example.feature.character.model.CharacterConfiguration

/**
 * Encapsulates the character display state for the profile stage.
 */
@Immutable
data class CharacterDisplayState(
    val characterId: String = "genesis_vessel",
    val title: String = "Genesis Vessel",
    val attunementClass: String = "VOID Sentinel",
    val level: Int = 1,
    val cameraAngle: Float = 0f,
    val lightingMood: String = "Starlight",
    val isCustomized: Boolean = false
)

/**
 * VOID Character Stage Presentation Layer
 *
 * Prominent spatial staging area displaying the user's customizable 3D character/vessel.
 * Combines atmospheric lighting, 3D viewport rendering, and HUD telemetry.
 * Gracefully falls back to the holographic presence glyph if 3D config is absent.
 */
@Composable
fun CharacterStagePresentation(
    characterConfig: CharacterConfiguration? = null,
    characterState: CharacterDisplayState = CharacterDisplayState(),
    onCustomizeClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val motion = LocalVoidMotion.current
    val isDark = colors.isDark

    // Subtle levitation oscillation for placeholder fallback
    val infiniteTransition = rememberInfiniteTransition(label = "VesselHover")
    val hoverOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "HoverOffset"
    )
    val effectiveHover = if (motion.level == MotionLevel.OFF || motion.level == MotionLevel.REDUCED) 0f else hoverOffset

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp)
            .testTag("character_stage_container"),
        shape = RoundedCornerShape(22.dp),
        border = borders.subtle
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Stage Environmental Radial Lighting
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.accent.copy(alpha = if (isDark) 0.22f else 0.12f),
                                Color.Transparent
                            ),
                            center = Offset(200f, 240f)
                        )
                    )
            )

            // 2. 3D Character Viewport or Holographic Fallback
            if (characterConfig != null) {
                Character3DRenderer(
                    config = characterConfig,
                    isInteractive = true,
                    showPedestal = true,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Orbital Pedestal Base (Canvas)
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 18.dp)
                ) {
                    val cx = size.width / 2f
                    val cy = size.height * 0.76f
                    val rx = size.width * 0.28f
                    val ry = 18.dp.toPx()

                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.accentBright.copy(alpha = 0.35f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = rx * 1.2f
                        ),
                        topLeft = Offset(cx - rx * 1.2f, cy - ry * 1.2f),
                        size = Size(rx * 2.4f, ry * 2.4f)
                    )

                    drawOval(
                        color = colors.accentBright.copy(alpha = 0.6f),
                        topLeft = Offset(cx - rx, cy - ry),
                        size = Size(rx * 2f, ry * 2f),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }

                // Holographic Genesis Vessel Glyph
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = effectiveHover.dp)
                        .padding(bottom = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.08f))
                            .border(borders.subtle, CircleShape)
                    )

                    Canvas(modifier = Modifier.size(50.dp)) {
                        val w = size.width
                        val h = size.height
                        val cx = w / 2f
                        val cy = h / 2f

                        val vesselPath = Path().apply {
                            moveTo(cx, h * 0.1f)
                            lineTo(w * 0.85f, cy)
                            lineTo(cx, h * 0.9f)
                            lineTo(w * 0.15f, cy)
                            close()
                        }

                        drawPath(
                            path = vesselPath,
                            brush = Brush.verticalGradient(
                                listOf(
                                    colors.accentBright.copy(alpha = 0.9f),
                                    colors.accent.copy(alpha = 0.5f)
                                )
                            )
                        )

                        drawPath(
                            path = vesselPath,
                            color = Color.White.copy(alpha = 0.8f),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }
            }

            // 3. HUD Telemetry Overlay (Header & Status)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Telemetry Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "VESSEL STAGE // 3D",
                            color = colors.mutedText,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.8.sp
                        )
                        Text(
                            text = characterConfig?.name ?: characterState.title,
                            color = colors.primaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Attunement status micro-capsule
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent.copy(alpha = 0.12f))
                            .border(borders.subtle, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(colors.accentBright)
                            )
                            Spacer(modifier = Modifier.size(5.dp))
                            Text(
                                text = "ATTUNED",
                                color = colors.primaryText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }

                // Bottom Stage Metadata & Customization Affordance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${characterConfig?.title ?: characterState.attunementClass} • LVL ${characterConfig?.level ?: characterState.level}",
                        color = colors.secondaryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        text = "Customize Vessel ›",
                        color = colors.accentBright,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(radius = 32.dp),
                                role = Role.Button,
                                onClick = onCustomizeClick
                            )
                            .semantics {
                                role = Role.Button
                                contentDescription = "Customize 3D Vessel Stage"
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("customize_vessel_button")
                    )
                }
            }
        }
    }
}
