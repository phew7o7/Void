package com.example.feature.character.engine3d

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.horror.LocalHorrorState
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LocalVoidColors
import com.example.feature.character.model.CharacterConfiguration
import kotlin.math.sin

/**
 * High-performance 3D Character Viewport Composable.
 * Consumes CharacterConfiguration, Camera, and Lighting,
 * rendering a projected 3D polygonal character with Orbit/Zoom touch controls.
 */
@Composable
fun Character3DRenderer(
    config: CharacterConfiguration,
    modifier: Modifier = Modifier,
    isInteractive: Boolean = true,
    showPedestal: Boolean = true,
    lighting: LightingConfig? = null
) {
    val colors = LocalVoidColors.current
    val motion = LocalVoidMotion.current
    val isDark = colors.isDark
    val horrorState = LocalHorrorState.current

    val activeLighting = lighting ?: LightingConfig(isDarkTheme = isDark)

    // Interactive Camera State
    var cameraYaw by remember { mutableFloatStateOf(0f) }
    var cameraPitch by remember { mutableFloatStateOf(10f) }
    var cameraZoom by remember { mutableFloatStateOf(1.0f) }
    var showGrid by remember { mutableStateOf(false) }

    // Animation Time ticker
    var animTimeMs by remember { mutableLongStateOf(0L) }

    val isMotionEnabled = motion.level != MotionLevel.OFF && config.animation.isEnabled

    LaunchedEffect(isMotionEnabled) {
        if (!isMotionEnabled) {
            animTimeMs = 0L
            return@LaunchedEffect
        }
        val startTime = System.currentTimeMillis()
        while (true) {
            withFrameMillis { frameTime ->
                val elapsed = frameTime - startTime
                val speedMultiplier = when (motion.level) {
                    MotionLevel.REDUCED -> 0.5f
                    MotionLevel.NORMAL -> 1.0f
                    MotionLevel.ENHANCED -> 1.35f
                    MotionLevel.OFF -> 0f
                }
                animTimeMs = (elapsed * config.animation.speed * speedMultiplier).toLong()
            }
        }
    }

    // Levitation offset based on animation config
    val levitationOffset = if (isMotionEnabled) {
        sin(animTimeMs / 600.0).toFloat() * 0.06f * config.animation.amplitude
    } else 0f

    // 1. Build 3D Mesh for current config
    val rawTriangles = remember(config, animTimeMs, levitationOffset) {
        CharacterMeshBuilder.buildCharacterMesh(
            config = config,
            animTimeMs = animTimeMs,
            levitationOffsetY = levitationOffset
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("character_3d_viewport")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isInteractive) {
                        Modifier
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    cameraYaw = (cameraYaw + dragAmount.x * 0.45f) % 360f
                                    cameraPitch = (cameraPitch - dragAmount.y * 0.35f).coerceIn(-40f, 60f)
                                }
                            }
                            .pointerInput(Unit) {
                                detectTransformGestures { _, _, zoomChange, _ ->
                                    cameraZoom = (cameraZoom * zoomChange).coerceIn(0.65f, 2.2f)
                                }
                            }
                    } else Modifier
                )
        ) {
            val width = size.width
            val height = size.height
            val cx = width / 2f
            val cy = height / 2f

            // Optional pedestal base drawing
            if (showPedestal) {
                val pedRadius = width * 0.32f * cameraZoom
                val pedY = cy + height * 0.32f
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.accentBright.copy(alpha = if (isDark) 0.3f else 0.2f),
                            Color.Transparent
                        ),
                        center = Offset(cx, pedY),
                        radius = pedRadius * 1.2f
                    ),
                    topLeft = Offset(cx - pedRadius, pedY - 14.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(pedRadius * 2f, 28.dp.toPx())
                )

                // Spatial Horizon Grid / Tick Guide if enabled
                if (showGrid) {
                    drawOval(
                        color = colors.accentBright.copy(alpha = 0.4f),
                        topLeft = Offset(cx - pedRadius * 1.35f, pedY - 18.dp.toPx()),
                        size = androidx.compose.ui.geometry.Size(pedRadius * 2.7f, 36.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawLine(
                        color = colors.borderSubtle.copy(alpha = 0.5f),
                        start = Offset(cx - pedRadius * 1.4f, pedY),
                        end = Offset(cx + pedRadius * 1.4f, pedY),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Subtle, safe presentation-only anomaly aura at DEEP+ levels
                    if (horrorState.level.isAtLeast(HorrorLevel.DEEP)) {
                        val pulse = sin(animTimeMs / 800.0).toFloat()
                        val anomalyRadius = pedRadius * 1.8f * (1.0f + 0.02f * pulse)
                        drawCircle(
                            color = colors.accentBright.copy(alpha = 0.07f * horrorState.distortionFactor),
                            radius = anomalyRadius,
                            center = Offset(cx, pedY),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
            }

            // 3D Camera Transform Matrices
            val rotY = Mat4.rotationY(cameraYaw)
            val rotX = Mat4.rotationX(cameraPitch)
            val cameraMatrix = rotX * rotY

            val fovScale = width * 0.95f * cameraZoom
            val cameraDist = 3.2f

            val lightDir = activeLighting.lightDir

            // Transform & Project Triangles
            val projectedTriangles = mutableListOf<ProjectedTriangle>()

            for (tri in rawTriangles) {
                // Transform vertices to Camera Space
                val cv1 = cameraMatrix.transform(tri.v1)
                val cv2 = cameraMatrix.transform(tri.v2)
                val cv3 = cameraMatrix.transform(tri.v3)
                val cNormal = cameraMatrix.transformVector(tri.normal).normalized()

                // Shift by camera distance
                val zv1 = cv1.z + cameraDist
                val zv2 = cv2.z + cameraDist
                val zv3 = cv3.z + cameraDist

                // Near plane culling
                if (zv1 <= 0.1f || zv2 <= 0.1f || zv3 <= 0.1f) continue

                // Backface culling: dot product with view ray (0, 0, -1) in camera space
                if (!tri.isGlow && cNormal.z <= 0.05f) continue

                // 2D Perspective Projection
                val p1 = Offset(cx + (cv1.x / zv1) * fovScale, cy - (cv1.y / zv1) * fovScale)
                val p2 = Offset(cx + (cv2.x / zv2) * fovScale, cy - (cv2.y / zv2) * fovScale)
                val p3 = Offset(cx + (cv3.x / zv3) * fovScale, cy - (cv3.y / zv3) * fovScale)

                // Shading calculation
                val finalColor = if (tri.isGlow) {
                    Color(tri.baseColor)
                } else {
                    val diffuse = (tri.normal.dot(lightDir)).coerceIn(0f, 1f)
                    val ambient = if (activeLighting.isDarkTheme) 0.25f else 0.45f
                    val brightness = (ambient + diffuse * (1f - ambient)).coerceIn(0f, 1f)

                    val r = (((tri.baseColor shr 16) and 0xFF) * brightness).toInt().coerceIn(0, 255)
                    val g = (((tri.baseColor shr 8) and 0xFF) * brightness).toInt().coerceIn(0, 255)
                    val b = ((tri.baseColor and 0xFF) * brightness).toInt().coerceIn(0, 255)
                    Color(0xFF000000 or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong())
                }

                val avgZ = (zv1 + zv2 + zv3) / 3f
                projectedTriangles.add(ProjectedTriangle(p1, p2, p3, avgZ, finalColor))
            }

            // Painter's Algorithm: Sort triangles from furthest to closest
            projectedTriangles.sortByDescending { it.depth }

            // Draw triangles
            val path = Path()
            for (pTri in projectedTriangles) {
                path.reset()
                path.moveTo(pTri.p1.x, pTri.p1.y)
                path.lineTo(pTri.p2.x, pTri.p2.y)
                path.lineTo(pTri.p3.x, pTri.p3.y)
                path.close()
                drawPath(path, pTri.color)
            }
        }

        // Viewport Control Affordances (Top Right)
        if (isInteractive) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Toggle Grid Button
                IconButton(
                    onClick = { showGrid = !showGrid },
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                        .testTag("toggle_grid_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Toggle Horizon Guide Grid",
                        tint = if (showGrid) colors.accentBright else colors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Camera Reset Button
                IconButton(
                    onClick = {
                        cameraYaw = 0f
                        cameraPitch = 10f
                        cameraZoom = 1.0f
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                        .testTag("reset_camera_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset 3D Camera",
                        tint = colors.primaryText,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

private data class ProjectedTriangle(
    val p1: Offset,
    val p2: Offset,
    val p3: Offset,
    val depth: Float,
    val color: Color
)
