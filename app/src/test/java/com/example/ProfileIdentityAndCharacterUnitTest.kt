package com.example

import com.example.domain.model.User
import com.example.feature.profile.ProfileUiState
import com.example.feature.profile.components.AvatarShape
import com.example.feature.profile.components.CharacterDisplayState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileIdentityAndCharacterUnitTest {

    @Test
    fun avatarShape_supportsExpectedShapesAndResolvesShapes() {
        val shapes = AvatarShape.entries
        assertTrue(shapes.contains(AvatarShape.CIRCLE))
        assertTrue(shapes.contains(AvatarShape.ROUNDED_SQUARE))
        assertTrue(shapes.contains(AvatarShape.HEXAGON))
        assertTrue(shapes.contains(AvatarShape.PENTAGON))
        assertTrue(shapes.contains(AvatarShape.TRIANGLE))
        assertTrue(shapes.contains(AvatarShape.STAR))

        shapes.forEach { shape ->
            assertNotNull(shape.toShape())
            assertTrue(shape.label.isNotBlank())
        }
    }

    @Test
    fun characterDisplayState_defaultsMeetPresentationContract() {
        val state = CharacterDisplayState()
        assertEquals("genesis_vessel", state.characterId)
        assertEquals("Genesis Vessel", state.title)
        assertEquals("VOID Sentinel", state.attunementClass)
        assertEquals(1, state.level)
        assertEquals(0f, state.cameraAngle, 0.001f)
        assertEquals("Starlight", state.lightingMood)
        assertFalse(state.isCustomized)
    }

    @Test
    fun profileUiState_defaultsAndCustomization() {
        val state = ProfileUiState()
        assertEquals(AvatarShape.CIRCLE, state.avatarShape)
        assertEquals(0L, state.followersCount)
        assertEquals(0L, state.followingCount)
        assertEquals(0L, state.postsCount)
        assertTrue(state.userPosts.isEmpty())
        assertTrue(state.bio.isNotBlank())
        assertFalse(state.isEditing)
        assertFalse(state.isSaving)
        assertNull(state.errorMessage)
        assertNull(state.successMessage)

        val updatedState = state.copy(
            avatarShape = AvatarShape.HEXAGON,
            followersCount = 42L,
            followingCount = 18L,
            postsCount = 7L,
            bio = "Custom voyager mantra"
        )
        assertEquals(AvatarShape.HEXAGON, updatedState.avatarShape)
        assertEquals(42L, updatedState.followersCount)
        assertEquals(18L, updatedState.followingCount)
        assertEquals(7L, updatedState.postsCount)
        assertEquals("Custom voyager mantra", updatedState.bio)
    }

    @Test
    fun characterDisplayState_customizationCopy() {
        val original = CharacterDisplayState()
        val customized = original.copy(
            characterId = "chronos_prime",
            title = "Chronos Prime",
            attunementClass = "Time Weaver",
            level = 5,
            cameraAngle = 45f,
            lightingMood = "Eclipse",
            isCustomized = true
        )

        assertEquals("chronos_prime", customized.characterId)
        assertEquals("Chronos Prime", customized.title)
        assertEquals("Time Weaver", customized.attunementClass)
        assertEquals(5, customized.level)
        assertEquals(45f, customized.cameraAngle, 0.001f)
        assertEquals("Eclipse", customized.lightingMood)
        assertTrue(customized.isCustomized)
    }
}
