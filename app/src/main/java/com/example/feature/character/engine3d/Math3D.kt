package com.example.feature.character.engine3d

import androidx.compose.runtime.Immutable
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Immutable
data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float) = Vec3(x * scalar, y * scalar, z * scalar)
    operator fun div(scalar: Float) = Vec3(x / scalar, y / scalar, z / scalar)

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): Vec3 {
        val len = length()
        return if (len > 0.00001f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }

    fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z

    fun cross(other: Vec3): Vec3 = Vec3(
        y * other.z - z * other.y,
        z * other.x - x * other.z,
        x * other.y - y * other.x
    )
}

@Immutable
data class Mat4(val m: FloatArray) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Mat4) return false
        return m.contentEquals(other.m)
    }

    override fun hashCode(): Int = m.contentHashCode()

    fun transform(v: Vec3): Vec3 {
        val x = v.x * m[0] + v.y * m[4] + v.z * m[8] + m[12]
        val y = v.x * m[1] + v.y * m[5] + v.z * m[9] + m[13]
        val z = v.x * m[2] + v.y * m[6] + v.z * m[10] + m[14]
        val w = v.x * m[3] + v.y * m[7] + v.z * m[11] + m[15]
        return if (w != 0f && w != 1f) Vec3(x / w, y / w, z / w) else Vec3(x, y, z)
    }

    fun transformVector(v: Vec3): Vec3 {
        // Without translation
        val x = v.x * m[0] + v.y * m[4] + v.z * m[8]
        val y = v.x * m[1] + v.y * m[5] + v.z * m[9]
        val z = v.x * m[2] + v.y * m[6] + v.z * m[10]
        return Vec3(x, y, z)
    }

    operator fun times(other: Mat4): Mat4 {
        val result = FloatArray(16)
        for (i in 0 until 4) {
            for (j in 0 until 4) {
                var sum = 0f
                for (k in 0 until 4) {
                    sum += m[i + k * 4] * other.m[k + j * 4]
                }
                result[i + j * 4] = sum
            }
        }
        return Mat4(result)
    }

    companion object {
        fun identity(): Mat4 = Mat4(
            floatArrayOf(
                1f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f,
                0f, 0f, 1f, 0f,
                0f, 0f, 0f, 1f
            )
        )

        fun translation(tx: Float, ty: Float, tz: Float): Mat4 = Mat4(
            floatArrayOf(
                1f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f,
                0f, 0f, 1f, 0f,
                tx, ty, tz, 1f
            )
        )

        fun scale(sx: Float, sy: Float, sz: Float): Mat4 = Mat4(
            floatArrayOf(
                sx, 0f, 0f, 0f,
                0f, sy, 0f, 0f,
                0f, 0f, sz, 0f,
                0f, 0f, 0f, 1f
            )
        )

        fun rotationY(degrees: Float): Mat4 {
            val rad = Math.toRadians(degrees.toDouble()).toFloat()
            val c = cos(rad)
            val s = sin(rad)
            return Mat4(
                floatArrayOf(
                    c, 0f, -s, 0f,
                    0f, 1f, 0f, 0f,
                    s, 0f, c, 0f,
                    0f, 0f, 0f, 1f
                )
            )
        }

        fun rotationX(degrees: Float): Mat4 {
            val rad = Math.toRadians(degrees.toDouble()).toFloat()
            val c = cos(rad)
            val s = sin(rad)
            return Mat4(
                floatArrayOf(
                    1f, 0f, 0f, 0f,
                    0f, c, s, 0f,
                    0f, -s, c, 0f,
                    0f, 0f, 0f, 1f
                )
            )
        }

        fun rotationZ(degrees: Float): Mat4 {
            val rad = Math.toRadians(degrees.toDouble()).toFloat()
            val c = cos(rad)
            val s = sin(rad)
            return Mat4(
                floatArrayOf(
                    c, s, 0f, 0f,
                    -s, c, 0f, 0f,
                    0f, 0f, 1f, 0f,
                    0f, 0f, 0f, 1f
                )
            )
        }
    }
}

@Immutable
data class Triangle3D(
    val v1: Vec3,
    val v2: Vec3,
    val v3: Vec3,
    val normal: Vec3,
    val baseColor: Long,
    val isGlow: Boolean = false
) {
    val centerZ: Float get() = (v1.z + v2.z + v3.z) / 3f
}

@Immutable
data class Camera3D(
    val yaw: Float = 0f,
    val pitch: Float = 10f,
    val zoom: Float = 1.0f,
    val panY: Float = 0f
)

@Immutable
data class LightingConfig(
    val lightDir: Vec3 = Vec3(0.5f, 0.8f, 0.6f).normalized(),
    val ambientIntensity: Float = 0.35f,
    val diffuseIntensity: Float = 0.65f,
    val isDarkTheme: Boolean = true
)
