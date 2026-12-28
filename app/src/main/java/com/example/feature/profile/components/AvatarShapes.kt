package com.example.feature.profile.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * VOID Avatar Shape Extensibility System
 *
 * Defines the geometric shapes supported for user avatars.
 * Architected to allow future unlocked or custom shapes without altering the core profile structure.
 */
enum class AvatarShape(val label: String) {
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Rounded"),
    HEXAGON("Hexagon"),
    PENTAGON("Pentagon"),
    TRIANGLE("Triangle"),
    STAR("Star");

    fun toShape(): Shape {
        return when (this) {
            CIRCLE -> CircleShape
            ROUNDED_SQUARE -> RoundedCornerShape(22.dp)
            HEXAGON -> HexagonShape
            PENTAGON -> PentagonShape
            TRIANGLE -> TriangleShape
            STAR -> StarShape
        }
    }
}

/**
 * Regular Hexagon shape with flat top and bottom.
 */
val HexagonShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val r = minOf(w, h) / 2f

    for (i in 0 until 6) {
        val angle = (i * 60 - 30) * (PI / 180.0)
        val x = (cx + r * cos(angle)).toFloat()
        val y = (cy + r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/**
 * Regular Pentagon shape with point upward.
 */
val PentagonShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val r = minOf(w, h) / 2f

    for (i in 0 until 5) {
        val angle = (i * 72 - 90) * (PI / 180.0)
        val x = (cx + r * cos(angle)).toFloat()
        val y = (cy + r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/**
 * Equilateral Triangle shape with point upward.
 */
val TriangleShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w / 2f, 0f)
    lineTo(w, h)
    lineTo(0f, h)
    close()
}

/**
 * Five-pointed Star shape.
 */
val StarShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val outerR = minOf(w, h) / 2f
    val innerR = outerR * 0.42f

    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = (i * 36 - 90) * (PI / 180.0)
        val x = (cx + r * cos(angle)).toFloat()
        val y = (cy + r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
