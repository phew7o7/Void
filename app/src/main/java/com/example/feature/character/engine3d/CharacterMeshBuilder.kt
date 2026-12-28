package com.example.feature.character.engine3d

import com.example.feature.character.model.AccessoryType
import com.example.feature.character.model.CharacterConfiguration
import com.example.feature.character.model.EyeShape
import com.example.feature.character.model.GarmentType
import com.example.feature.character.model.HeadShape
import com.example.feature.character.model.HornType
import com.example.feature.character.model.LimbType
import com.example.feature.character.model.MouthShape

/**
 * Advanced 3D Character Mesh Assembly Engine.
 * Constructs full low-poly polygonal geometry evaluating continuous parameter axes,
 * facial features, arbitrary limb configurations (0-6 arms, 0-4 legs, wings, tail), and modular accessories.
 */
object CharacterMeshBuilder {

    fun buildCharacterMesh(
        config: CharacterConfiguration,
        animTimeMs: Long = 0L,
        levitationOffsetY: Float = 0f
    ): List<Triangle3D> {
        val triangles = mutableListOf<Triangle3D>()
        val baseColor = config.material.baseColor
        val garmentColor = config.clothing.garmentColor
        val eyeColor = 0xFFFFFFFF // High-contrast luminous white
        val mouthGlowColor = config.material.baseColor

        // Master root transform with idle levitation offset
        val rootTransform = Mat4.translation(0f, levitationOffsetY, 0f)

        // 1. Torso Assembly (Independent Axes: Width, Height, Depth)
        val torsoW = 0.28f * config.body.width
        val torsoH = 0.38f * config.body.height
        val torsoD = 0.18f * config.body.torsoThickness

        val torsoTransform = rootTransform * Mat4.translation(0f, 0f, 0f)
        triangles.addAll(
            MeshPrimitives.createBox(
                torsoW, torsoH, torsoD,
                color = baseColor,
                transform = torsoTransform
            )
        )

        // Torso Garment Layer
        if (config.clothing.garmentType != GarmentType.NONE) {
            val garmentScale = config.clothing.scale * when (config.clothing.garmentType) {
                GarmentType.ASTRAL_CORE -> 0.72f
                GarmentType.MANTLE -> 1.08f
                GarmentType.VOID_ROBE -> 1.18f
                GarmentType.SHOULDER_PAULDRONS -> 1.12f
                else -> 1.0f
            }
            if (config.clothing.garmentType == GarmentType.SHOULDER_PAULDRONS) {
                val leftPaul = torsoTransform * Mat4.translation(-torsoW * 1.1f, torsoH * 0.75f, 0f)
                val rightPaul = torsoTransform * Mat4.translation(torsoW * 1.1f, torsoH * 0.75f, 0f)
                triangles.addAll(MeshPrimitives.createDiamond(0.12f * garmentScale, 0.18f * garmentScale, garmentColor, leftPaul))
                triangles.addAll(MeshPrimitives.createDiamond(0.12f * garmentScale, 0.18f * garmentScale, garmentColor, rightPaul))
            } else {
                triangles.addAll(
                    MeshPrimitives.createDiamond(
                        radius = torsoW * garmentScale,
                        height = torsoH * garmentScale * 1.4f,
                        color = garmentColor,
                        transform = torsoTransform,
                        isGlow = config.clothing.garmentType == GarmentType.ASTRAL_CORE
                    )
                )
            }
        }

        // 2. Head Assembly (Independent Axes: Width, Height, Depth, Scale)
        val headScale = 0.22f * config.body.headScale
        val headW = headScale * config.head.headWidth
        val headH = headScale * config.head.headHeight
        val headD = headScale * config.head.headDepth
        val headY = torsoH + headH * 1.15f
        val headTransform = rootTransform * Mat4.translation(0f, headY, 0f)

        val headMesh = when (config.head.headShape) {
            HeadShape.GEOMETRIC -> MeshPrimitives.createDiamond(headW, headH * 2.2f, baseColor, headTransform)
            HeadShape.CUBE -> MeshPrimitives.createBox(headW, headH, headD, baseColor, headTransform)
            HeadShape.PRISM -> MeshPrimitives.createCylinder(headW * 0.9f, headH * 1.8f, 5, baseColor, headTransform)
            HeadShape.OVOID -> MeshPrimitives.createCylinder(headW * 0.9f, headH * 1.8f, 8, baseColor, headTransform)
        }
        triangles.addAll(headMesh)

        // 3. Face Assembly (Eyes & Mouth with continuous placement and shapes)
        val faceZ = headD * 0.88f
        val eyeSpacing = 0.08f * config.face.eyeSpacing
        val eyeSize = 0.035f * config.face.eyeScale
        val eyeY = 0.02f + (config.face.eyeHeight * 0.1f)

        when (config.face.eyeShape) {
            EyeShape.CRYSTAL_SHARD -> {
                val leftEye = headTransform * Mat4.translation(-eyeSpacing, eyeY, faceZ)
                val rightEye = headTransform * Mat4.translation(eyeSpacing, eyeY, faceZ)
                triangles.addAll(MeshPrimitives.createDiamond(eyeSize, eyeSize * 2f, eyeColor, leftEye, isGlow = true))
                triangles.addAll(MeshPrimitives.createDiamond(eyeSize, eyeSize * 2f, eyeColor, rightEye, isGlow = true))
            }
            EyeShape.ROUND_PUPIL -> {
                val leftEye = headTransform * Mat4.translation(-eyeSpacing, eyeY, faceZ)
                val rightEye = headTransform * Mat4.translation(eyeSpacing, eyeY, faceZ)
                triangles.addAll(MeshPrimitives.createDiamond(eyeSize * 1.2f, eyeSize * 1.2f, eyeColor, leftEye, isGlow = true))
                triangles.addAll(MeshPrimitives.createDiamond(eyeSize * 1.2f, eyeSize * 1.2f, eyeColor, rightEye, isGlow = true))
            }
            EyeShape.SLIT_CORE -> {
                val leftEye = headTransform * Mat4.translation(-eyeSpacing, eyeY, faceZ)
                val rightEye = headTransform * Mat4.translation(eyeSpacing, eyeY, faceZ)
                triangles.addAll(MeshPrimitives.createBox(eyeSize * 0.3f, eyeSize * 1.8f, 0.01f, eyeColor, leftEye, isGlow = true))
                triangles.addAll(MeshPrimitives.createBox(eyeSize * 0.3f, eyeSize * 1.8f, 0.01f, eyeColor, rightEye, isGlow = true))
            }
            EyeShape.HORIZONTAL_VISOR -> {
                val visor = headTransform * Mat4.translation(0f, eyeY, faceZ)
                triangles.addAll(MeshPrimitives.createBox(eyeSpacing * 1.4f, eyeSize * 0.6f, 0.01f, eyeColor, visor, isGlow = true))
            }
        }

        // Mouth Feature
        if (config.face.mouthShape != MouthShape.NONE) {
            val mouthY = config.face.mouthHeight
            val mouthTransform = headTransform * Mat4.translation(0f, mouthY, faceZ)
            val mouthW = 0.04f * config.face.mouthSize

            when (config.face.mouthShape) {
                MouthShape.SLIT_SEAM -> {
                    triangles.addAll(MeshPrimitives.createBox(mouthW, 0.008f, 0.01f, 0xFF14181A, mouthTransform))
                }
                MouthShape.GEOMETRIC_CORE -> {
                    triangles.addAll(MeshPrimitives.createDiamond(mouthW * 0.8f, mouthW * 0.8f, mouthGlowColor, mouthTransform, isGlow = true))
                }
                MouthShape.EMITTING_GLOW -> {
                    triangles.addAll(MeshPrimitives.createBox(mouthW, 0.016f, 0.01f, eyeColor, mouthTransform, isGlow = true))
                }
                MouthShape.NONE -> {}
            }
        }

        // Horns / Spire Crest
        when (config.head.hornType) {
            HornType.TWIN_SPIRES -> {
                val hornH = headH * 1.6f
                val hornR = 0.04f
                val leftHorn = headTransform * Mat4.translation(-headW * 0.7f, headH * 1.1f, 0f) * Mat4.rotationZ(-18f)
                val rightHorn = headTransform * Mat4.translation(headW * 0.7f, headH * 1.1f, 0f) * Mat4.rotationZ(18f)
                triangles.addAll(MeshPrimitives.createCylinder(hornR, hornH, 4, baseColor, leftHorn, isGlow = true))
                triangles.addAll(MeshPrimitives.createCylinder(hornR, hornH, 4, baseColor, rightHorn, isGlow = true))
            }
            HornType.SINGLE_HORN -> {
                val hornTransform = headTransform * Mat4.translation(0f, headH * 1.2f, 0.05f) * Mat4.rotationX(-15f)
                triangles.addAll(MeshPrimitives.createDiamond(0.06f, headH * 2f, baseColor, hornTransform, isGlow = true))
            }
            HornType.CROWN_CREST -> {
                val crestTransform = headTransform * Mat4.translation(0f, headH * 1.05f, 0f)
                triangles.addAll(MeshPrimitives.createOrbitalRing(headW * 1.1f, shardCount = 4, shardSize = 0.05f, color = eyeColor, transform = crestTransform))
            }
            HornType.NONE -> {}
        }

        // 4. Limbs Assembly: Arms (Arbitrary count 0 to 6)
        val armL = 0.45f * config.limbs.armLength
        val armR = 0.06f * config.limbs.armThickness
        val armCount = config.limbs.armCount.coerceIn(0, 6)

        for (i in 0 until armCount) {
            val isLeft = i % 2 == 0
            val row = i / 2
            val sideSign = if (isLeft) -1f else 1f
            val shoulderX = (torsoW + armR * 1.2f) * sideSign
            val shoulderY = torsoH * 0.65f - (row * 0.18f)
            val angleOffset = sideSign * (10f + row * 8f)

            val armTransform = rootTransform *
                    Mat4.translation(shoulderX, shoulderY - armL / 2f, 0f) *
                    Mat4.rotationZ(angleOffset)

            triangles.addAll(
                MeshPrimitives.createCylinder(
                    radius = armR,
                    length = armL,
                    segments = 6,
                    color = baseColor,
                    transform = armTransform
                )
            )
        }

        // 5. Limbs Assembly: Legs (Arbitrary count 0 to 4)
        val legL = 0.52f * config.limbs.legLength
        val legR = 0.07f * config.limbs.legThickness
        val legCount = config.limbs.legCount.coerceIn(0, 4)

        for (i in 0 until legCount) {
            val isLeft = i % 2 == 0
            val row = i / 2
            val sideSign = if (isLeft) -1f else 1f
            val hipX = (torsoW * 0.55f) * sideSign
            val hipY = -torsoH - (row * 0.08f)
            val legZ = if (row > 0) -0.12f else 0.05f

            val legTransform = rootTransform *
                    Mat4.translation(hipX, hipY - legL / 2f, legZ) *
                    Mat4.rotationZ(sideSign * 5f)

            triangles.addAll(
                MeshPrimitives.createCylinder(
                    radius = legR,
                    length = legL,
                    segments = 6,
                    color = baseColor,
                    transform = legTransform
                )
            )
        }

        // 6. Wings Feature
        if (config.limbs.hasWings) {
            val wingSpan = torsoW * 2.8f
            val wingH = torsoH * 1.6f
            val leftWing = rootTransform * Mat4.translation(-torsoW * 0.6f, torsoH * 0.4f, -torsoD * 1.1f) * Mat4.rotationY(-25f) * Mat4.rotationZ(15f)
            val rightWing = rootTransform * Mat4.translation(torsoW * 0.6f, torsoH * 0.4f, -torsoD * 1.1f) * Mat4.rotationY(25f) * Mat4.rotationZ(-15f)

            triangles.addAll(MeshPrimitives.createDiamond(wingSpan * 0.35f, wingH, baseColor, leftWing, isGlow = true))
            triangles.addAll(MeshPrimitives.createDiamond(wingSpan * 0.35f, wingH, baseColor, rightWing, isGlow = true))
        }

        // 7. Tail Feature
        if (config.limbs.hasTail) {
            val tailBase = rootTransform * Mat4.translation(0f, -torsoH * 0.8f, -torsoD * 1.2f) * Mat4.rotationX(-35f)
            triangles.addAll(MeshPrimitives.createCylinder(0.045f, 0.45f, 5, baseColor, tailBase))
        }

        // 8. Custom Limbs (Per-Limb transform system)
        for (limb in config.limbs.customLimbs) {
            val limbTrans = rootTransform * Mat4.translation(limb.offsetX, limb.offsetY, limb.offsetZ) * Mat4.rotationZ(limb.rotationZ)
            when (limb.type) {
                LimbType.ARM, LimbType.LEG -> {
                    triangles.addAll(MeshPrimitives.createCylinder(0.06f * limb.thickness, 0.45f * limb.length, 6, baseColor, limbTrans))
                }
                LimbType.WING -> {
                    triangles.addAll(MeshPrimitives.createDiamond(0.3f * limb.thickness, 0.6f * limb.length, baseColor, limbTrans, isGlow = true))
                }
                LimbType.TAIL -> {
                    triangles.addAll(MeshPrimitives.createCylinder(0.045f * limb.thickness, 0.4f * limb.length, 5, baseColor, limbTrans))
                }
            }
        }

        // 9. Accessories Assembly (Orbital Shards, Event Horizon Ring, Radiant Halo, Crest Spires)
        val accScale = config.accessories.scale
        when (config.accessories.accessoryType) {
            AccessoryType.ORBITAL_SHARDS -> {
                val orbitAngle = ((animTimeMs / 20L) * config.accessories.orbitSpeed) % 360f
                val ringTransform = rootTransform * Mat4.translation(0f, 0f, 0f) * Mat4.rotationX(20f)
                triangles.addAll(
                    MeshPrimitives.createOrbitalRing(
                        ringRadius = torsoW * 2.2f * accScale,
                        shardCount = 6,
                        shardSize = 0.06f * accScale,
                        angleOffset = orbitAngle,
                        color = config.accessories.color,
                        transform = ringTransform
                    )
                )
            }
            AccessoryType.EVENT_HORIZON_RING -> {
                val orbitAngle = ((animTimeMs / 15L) * config.accessories.orbitSpeed) % 360f
                val ringTransform = rootTransform * Mat4.translation(0f, 0f, 0f) * Mat4.rotationZ(25f)
                triangles.addAll(
                    MeshPrimitives.createOrbitalRing(
                        ringRadius = torsoW * 2.5f * accScale,
                        shardCount = 8,
                        shardSize = 0.05f * accScale,
                        angleOffset = orbitAngle,
                        color = eyeColor,
                        transform = ringTransform
                    )
                )
            }
            AccessoryType.RADIANT_HALO -> {
                val haloTransform = headTransform * Mat4.translation(0f, headH * 1.5f * accScale, -0.05f) * Mat4.rotationX(70f)
                triangles.addAll(
                    MeshPrimitives.createOrbitalRing(
                        ringRadius = headW * 1.3f * accScale,
                        shardCount = 8,
                        shardSize = 0.04f * accScale,
                        color = eyeColor,
                        transform = haloTransform
                    )
                )
            }
            AccessoryType.CREST_SPIRES -> {
                val spireTransform = headTransform * Mat4.translation(0f, headH * 1.3f * accScale, 0f)
                triangles.addAll(MeshPrimitives.createDiamond(0.08f * accScale, 0.45f * accScale, config.accessories.color, spireTransform, isGlow = true))
            }
            AccessoryType.NONE -> {}
        }

        return triangles
    }
}
