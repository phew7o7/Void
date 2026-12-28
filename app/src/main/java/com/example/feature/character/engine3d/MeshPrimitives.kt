package com.example.feature.character.engine3d

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reusable 3D geometric primitives generator.
 * Creates clean collections of triangles with precomputed normals for lighting.
 */
object MeshPrimitives {

    /**
     * Creates a 3D Box / Cuboid with given half-extents.
     */
    fun createBox(
        hx: Float, hy: Float, hz: Float,
        color: Long,
        transform: Mat4 = Mat4.identity(),
        isGlow: Boolean = false
    ): List<Triangle3D> {
        val vertices = arrayOf(
            Vec3(-hx, -hy, -hz), // 0
            Vec3(hx, -hy, -hz),  // 1
            Vec3(hx, hy, -hz),   // 2
            Vec3(-hx, hy, -hz),  // 3
            Vec3(-hx, -hy, hz),  // 4
            Vec3(hx, -hy, hz),   // 5
            Vec3(hx, hy, hz),    // 6
            Vec3(-hx, hy, hz)    // 7
        ).map { transform.transform(it) }

        val faceIndices = listOf(
            // Front (Z+)
            Triple(4, 5, 6), Triple(4, 6, 7),
            // Back (Z-)
            Triple(1, 0, 3), Triple(1, 3, 2),
            // Top (Y+)
            Triple(3, 2, 6), Triple(3, 6, 7),
            // Bottom (Y-)
            Triple(4, 5, 1), Triple(4, 1, 0),
            // Right (X+)
            Triple(5, 1, 2), Triple(5, 2, 6),
            // Left (X-)
            Triple(0, 4, 7), Triple(0, 7, 3)
        )

        return faceIndices.map { (i1, i2, i3) ->
            val v1 = vertices[i1]
            val v2 = vertices[i2]
            val v3 = vertices[i3]
            val edge1 = v2 - v1
            val edge2 = v3 - v1
            val normal = edge1.cross(edge2).normalized()
            Triangle3D(v1, v2, v3, normal, color, isGlow)
        }
    }

    /**
     * Creates an Octahedron / Crystalline diamond mesh.
     */
    fun createDiamond(
        radius: Float,
        height: Float,
        color: Long,
        transform: Mat4 = Mat4.identity(),
        isGlow: Boolean = false
    ): List<Triangle3D> {
        val top = transform.transform(Vec3(0f, height / 2f, 0f))
        val bottom = transform.transform(Vec3(0f, -height / 2f, 0f))
        val mid0 = transform.transform(Vec3(radius, 0f, 0f))
        val mid1 = transform.transform(Vec3(0f, 0f, radius))
        val mid2 = transform.transform(Vec3(-radius, 0f, 0f))
        val mid3 = transform.transform(Vec3(0f, 0f, -radius))

        val faces = listOf(
            Triple(top, mid0, mid1),
            Triple(top, mid1, mid2),
            Triple(top, mid2, mid3),
            Triple(top, mid3, mid0),
            Triple(bottom, mid1, mid0),
            Triple(bottom, mid2, mid1),
            Triple(bottom, mid3, mid2),
            Triple(bottom, mid0, mid3)
        )

        return faces.map { (v1, v2, v3) ->
            val edge1 = v2 - v1
            val edge2 = v3 - v1
            val normal = edge1.cross(edge2).normalized()
            Triangle3D(v1, v2, v3, normal, color, isGlow)
        }
    }

    /**
     * Creates a cylinder/capsule limb segment.
     */
    fun createCylinder(
        radius: Float,
        length: Float,
        segments: Int = 6,
        color: Long,
        transform: Mat4 = Mat4.identity(),
        isGlow: Boolean = false
    ): List<Triangle3D> {
        val halfL = length / 2f
        val topVerts = mutableListOf<Vec3>()
        val bottomVerts = mutableListOf<Vec3>()

        for (i in 0 until segments) {
            val angle = (i.toFloat() / segments) * 2 * PI
            val x = (cos(angle) * radius).toFloat()
            val z = (sin(angle) * radius).toFloat()
            topVerts.add(transform.transform(Vec3(x, halfL, z)))
            bottomVerts.add(transform.transform(Vec3(x, -halfL, z)))
        }

        val triangles = mutableListOf<Triangle3D>()
        for (i in 0 until segments) {
            val next = (i + 1) % segments
            val t1 = topVerts[i]
            val t2 = topVerts[next]
            val b1 = bottomVerts[i]
            val b2 = bottomVerts[next]

            // Side quad split into 2 triangles
            val norm1 = (t2 - t1).cross(b1 - t1).normalized()
            triangles.add(Triangle3D(t1, t2, b1, norm1, color, isGlow))

            val norm2 = (b2 - b1).cross(t2 - b1).normalized()
            triangles.add(Triangle3D(b1, t2, b2, norm2, color, isGlow))
        }

        return triangles
    }

    /**
     * Creates an orbital ring of shards around the origin.
     */
    fun createOrbitalRing(
        ringRadius: Float,
        shardCount: Int = 6,
        shardSize: Float = 0.08f,
        angleOffset: Float = 0f,
        color: Long,
        transform: Mat4 = Mat4.identity()
    ): List<Triangle3D> {
        val triangles = mutableListOf<Triangle3D>()
        for (i in 0 until shardCount) {
            val angle = ((i.toFloat() / shardCount) * 2 * PI + Math.toRadians(angleOffset.toDouble())).toFloat()
            val sx = cos(angle) * ringRadius
            val sz = sin(angle) * ringRadius
            val shardTransform = transform * Mat4.translation(sx, 0f, sz) * Mat4.rotationY(Math.toDegrees(angle.toDouble()).toFloat())
            triangles.addAll(createDiamond(shardSize, shardSize * 2f, color, shardTransform, isGlow = true))
        }
        return triangles
    }
}
