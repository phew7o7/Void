package com.example.feature.character.model

import androidx.compose.runtime.Immutable

enum class HeadShape {
    GEOMETRIC,
    OVOID,
    PRISM,
    CUBE
}

enum class HornType {
    NONE,
    TWIN_SPIRES,
    CROWN_CREST,
    SINGLE_HORN
}

enum class EyeShape {
    CRYSTAL_SHARD,
    ROUND_PUPIL,
    SLIT_CORE,
    HORIZONTAL_VISOR
}

enum class MouthShape {
    NONE,
    SLIT_SEAM,
    GEOMETRIC_CORE,
    EMITTING_GLOW
}

enum class GarmentType {
    NONE,
    MANTLE,
    ASTRAL_CORE,
    VOID_ROBE,
    SHOULDER_PAULDRONS
}

enum class AccessoryType {
    NONE,
    ORBITAL_SHARDS,
    EVENT_HORIZON_RING,
    RADIANT_HALO,
    CREST_SPIRES
}

enum class IdleAnimationType {
    BREATHING_LEVITATION,
    STEADY_PULSE,
    MINIMAL
}

enum class LimbType {
    ARM,
    LEG,
    WING,
    TAIL
}

@Immutable
data class LimbDefinition(
    val id: String,
    val type: LimbType,
    val isLeft: Boolean,
    val length: Float = 1.0f,
    val thickness: Float = 1.0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val offsetZ: Float = 0f,
    val rotationZ: Float = 0f
)

@Immutable
data class BodyConfig(
    val height: Float = 1.0f,          // 0.5f .. 2.2f
    val width: Float = 1.0f,           // 0.5f .. 2.2f
    val proportions: Float = 1.0f,     // 0.5f .. 2.0f
    val torsoThickness: Float = 1.0f,  // 0.5f .. 2.2f
    val headScale: Float = 1.0f        // 0.5f .. 2.2f
)

@Immutable
data class HeadConfig(
    val headShape: HeadShape = HeadShape.GEOMETRIC,
    val headWidth: Float = 1.0f,       // 0.5f .. 2.0f
    val headHeight: Float = 1.0f,      // 0.5f .. 2.0f
    val headDepth: Float = 1.0f,       // 0.5f .. 2.0f
    val eyeScale: Float = 1.0f,        // backward compatibility delegate
    val eyeSpacing: Float = 1.0f,      // backward compatibility delegate
    val hornType: HornType = HornType.TWIN_SPIRES
)

@Immutable
data class FaceConfig(
    val eyeShape: EyeShape = EyeShape.CRYSTAL_SHARD,
    val eyeScale: Float = 1.0f,        // 0.5f .. 2.0f
    val eyeSpacing: Float = 1.0f,      // 0.5f .. 2.0f
    val eyeHeight: Float = 0.0f,       // -0.2f .. 0.2f
    val mouthShape: MouthShape = MouthShape.SLIT_SEAM,
    val mouthSize: Float = 1.0f,       // 0.5f .. 2.0f
    val mouthHeight: Float = -0.08f    // -0.25f .. 0.05f
)

@Immutable
data class LimbConfig(
    val armCount: Int = 2,             // 0 .. 6
    val armLength: Float = 1.0f,       // 0.5f .. 2.0f
    val armThickness: Float = 1.0f,    // 0.5f .. 2.0f
    val legCount: Int = 2,             // 0 .. 4
    val legLength: Float = 1.0f,       // 0.5f .. 2.0f
    val legThickness: Float = 1.0f,    // 0.5f .. 2.0f
    val hasWings: Boolean = false,
    val hasTail: Boolean = false,
    val customLimbs: List<LimbDefinition> = emptyList()
)

@Immutable
data class ClothingConfig(
    val garmentType: GarmentType = GarmentType.ASTRAL_CORE,
    val scale: Float = 1.0f,           // 0.8f .. 1.5f
    val garmentColor: Long = 0xFF263238
)

@Immutable
data class AccessoryConfig(
    val accessoryType: AccessoryType = AccessoryType.ORBITAL_SHARDS,
    val scale: Float = 1.0f,           // 0.5f .. 2.0f
    val orbitSpeed: Float = 1.0f,      // 0.2f .. 3.0f
    val color: Long = 0xFF00E5FF
)

@Immutable
data class MaterialConfig(
    val baseColor: Long = 0xFF00E5FF,   // VOID Cyan by default
    val roughness: Float = 0.35f,       // 0.0f (shiny) .. 1.0f (diffuse)
    val metallic: Float = 0.65f,        // 0.0f .. 1.0f
    val glowIntensity: Float = 0.5f     // 0.0f .. 1.0f
)

@Immutable
data class AnimationConfig(
    val idleType: IdleAnimationType = IdleAnimationType.BREATHING_LEVITATION,
    val speed: Float = 1.0f,            // 0.5f .. 2.0f
    val amplitude: Float = 0.5f,        // 0.0f .. 1.0f
    val isEnabled: Boolean = true
)

/**
 * Complete, serializable VOID 3D Character Configuration.
 * Fully separated from rendering and UI code.
 */
@Immutable
data class CharacterConfiguration(
    val id: String = "genesis_vessel",
    val name: String = "Genesis Vessel",
    val title: String = "VOID Sentinel",
    val level: Int = 1,
    val body: BodyConfig = BodyConfig(),
    val head: HeadConfig = HeadConfig(),
    val face: FaceConfig = FaceConfig(),
    val limbs: LimbConfig = LimbConfig(),
    val clothing: ClothingConfig = ClothingConfig(),
    val accessories: AccessoryConfig = AccessoryConfig(),
    val material: MaterialConfig = MaterialConfig(),
    val animation: AnimationConfig = AnimationConfig()
) {
    companion object {
        fun default(): CharacterConfiguration = genesis()

        fun genesis(): CharacterConfiguration = CharacterConfiguration(
            id = "genesis_vessel",
            name = "Genesis Vessel",
            title = "VOID Sentinel"
        )

        fun minimal(): CharacterConfiguration = CharacterConfiguration(
            id = "minimal_vessel",
            name = "Minimalist",
            title = "Silent Voyager",
            body = BodyConfig(height = 0.9f, width = 0.85f, torsoThickness = 0.8f, headScale = 0.9f),
            head = HeadConfig(headShape = HeadShape.OVOID, hornType = HornType.NONE),
            face = FaceConfig(eyeShape = EyeShape.HORIZONTAL_VISOR, mouthShape = MouthShape.NONE),
            limbs = LimbConfig(armCount = 2, armLength = 0.85f, armThickness = 0.85f, legCount = 2, legLength = 0.9f, legThickness = 0.85f),
            clothing = ClothingConfig(garmentType = GarmentType.NONE),
            accessories = AccessoryConfig(accessoryType = AccessoryType.NONE),
            material = MaterialConfig(baseColor = 0xFFF5F5F5, roughness = 0.6f, metallic = 0.2f)
        )

        fun astral(): CharacterConfiguration = CharacterConfiguration(
            id = "astral_vessel",
            name = "Astral Presence",
            title = "Cosmic Attuned",
            body = BodyConfig(height = 1.35f, width = 1.15f, headScale = 1.1f),
            head = HeadConfig(headShape = HeadShape.GEOMETRIC, hornType = HornType.CROWN_CREST),
            face = FaceConfig(eyeShape = EyeShape.CRYSTAL_SHARD, eyeScale = 1.25f, mouthShape = MouthShape.EMITTING_GLOW),
            limbs = LimbConfig(armCount = 4, armLength = 1.2f, legCount = 2, hasWings = true),
            clothing = ClothingConfig(garmentType = GarmentType.ASTRAL_CORE),
            accessories = AccessoryConfig(accessoryType = AccessoryType.RADIANT_HALO, orbitSpeed = 1.5f),
            material = MaterialConfig(baseColor = 0xFFD500F9, roughness = 0.2f, metallic = 0.85f)
        )

        fun experimental(): CharacterConfiguration = CharacterConfiguration(
            id = "experimental_vessel",
            name = "Anomalous Wanderer",
            title = "Rift Hybrid",
            body = BodyConfig(height = 1.55f, width = 1.3f, torsoThickness = 1.4f, headScale = 1.4f),
            head = HeadConfig(headShape = HeadShape.PRISM, hornType = HornType.TWIN_SPIRES),
            face = FaceConfig(eyeShape = EyeShape.SLIT_CORE, eyeSpacing = 1.4f, mouthShape = MouthShape.GEOMETRIC_CORE),
            limbs = LimbConfig(armCount = 4, armLength = 1.4f, legCount = 4, legLength = 1.1f, hasTail = true),
            clothing = ClothingConfig(garmentType = GarmentType.VOID_ROBE),
            accessories = AccessoryConfig(accessoryType = AccessoryType.EVENT_HORIZON_RING, orbitSpeed = 2.0f),
            material = MaterialConfig(baseColor = 0xFFFFAB00, roughness = 0.4f, metallic = 0.7f)
        )
    }
}
