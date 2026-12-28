package com.example

import com.example.feature.character.editor.CharacterEditorViewModel
import com.example.feature.character.engine3d.CharacterMeshBuilder
import com.example.feature.character.engine3d.Mat4
import com.example.feature.character.engine3d.MeshPrimitives
import com.example.feature.character.engine3d.Vec3
import com.example.feature.character.model.AccessoryType
import com.example.feature.character.model.CharacterConfiguration
import com.example.feature.character.model.EyeShape
import com.example.feature.character.model.HeadShape
import com.example.feature.character.model.HornType
import com.example.feature.character.model.LimbType
import com.example.feature.character.model.MouthShape
import com.example.feature.character.repository.LocalCharacterRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class Character3DSystemUnitTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun vec3_mathOperationsProduceCorrectResults() {
        val v1 = Vec3(1f, 2f, 3f)
        val v2 = Vec3(4f, 5f, 6f)

        // Addition & Subtraction
        val sum = v1 + v2
        assertEquals(5f, sum.x, 0.001f)
        assertEquals(7f, sum.y, 0.001f)
        assertEquals(9f, sum.z, 0.001f)

        val diff = v2 - v1
        assertEquals(3f, diff.x, 0.001f)
        assertEquals(3f, diff.y, 0.001f)
        assertEquals(3f, diff.z, 0.001f)

        // Dot product
        val dot = v1.dot(v2)
        assertEquals(32f, dot, 0.001f)

        // Cross product
        val cross = Vec3(1f, 0f, 0f).cross(Vec3(0f, 1f, 0f))
        assertEquals(0f, cross.x, 0.001f)
        assertEquals(0f, cross.y, 0.001f)
        assertEquals(1f, cross.z, 0.001f)

        // Normalization
        val normalized = Vec3(0f, 3f, 4f).normalized()
        assertEquals(0f, normalized.x, 0.001f)
        assertEquals(0.6f, normalized.y, 0.001f)
        assertEquals(0.8f, normalized.z, 0.001f)
        assertEquals(1f, normalized.length(), 0.001f)
    }

    @Test
    fun mat4_transformsVectorsAccurately() {
        val identity = Mat4.identity()
        val v = Vec3(2f, 3f, 4f)
        assertEquals(v, identity.transform(v))

        // Translation
        val translation = Mat4.translation(5f, -2f, 10f)
        val translated = translation.transform(v)
        assertEquals(7f, translated.x, 0.001f)
        assertEquals(1f, translated.y, 0.001f)
        assertEquals(14f, translated.z, 0.001f)

        // Scale
        val scale = Mat4.scale(2f, 0.5f, 3f)
        val scaled = scale.transform(v)
        assertEquals(4f, scaled.x, 0.001f)
        assertEquals(1.5f, scaled.y, 0.001f)
        assertEquals(12f, scaled.z, 0.001f)

        // Rotation around Y by 90 degrees
        val rotY90 = Mat4.rotationY(90f)
        val rotated = rotY90.transform(Vec3(1f, 0f, 0f))
        assertEquals(0f, rotated.x, 0.001f)
        assertEquals(0f, rotated.y, 0.001f)
        assertEquals(-1f, rotated.z, 0.001f)
    }

    @Test
    fun meshPrimitives_generateValid3DPolygonsWithNormals() {
        val boxTriangles = MeshPrimitives.createBox(1f, 1f, 1f, 0xFF00FF)
        assertEquals(12, boxTriangles.size)
        boxTriangles.forEach { tri ->
            assertTrue(tri.normal.length() > 0.9f)
        }

        val diamondTriangles = MeshPrimitives.createDiamond(1f, 2f, 0x00FFFF)
        assertEquals(8, diamondTriangles.size)
        diamondTriangles.forEach { tri ->
            assertTrue(tri.normal.length() > 0.9f)
        }
    }

    @Test
    fun characterMeshBuilder_buildsAllPresetsCorrectly() {
        val presets = listOf(
            CharacterConfiguration.genesis(),
            CharacterConfiguration.minimal(),
            CharacterConfiguration.astral(),
            CharacterConfiguration.experimental()
        )

        presets.forEach { preset ->
            val mesh = CharacterMeshBuilder.buildCharacterMesh(preset)
            assertTrue("Mesh for ${preset.name} must not be empty", mesh.isNotEmpty())
        }
    }

    @Test
    fun characterMeshBuilder_rendersFacialAndLimbCustomizations() {
        val customConfig = CharacterConfiguration.default().copy(
            face = CharacterConfiguration.default().face.copy(
                eyeShape = EyeShape.HORIZONTAL_VISOR,
                mouthShape = MouthShape.EMITTING_GLOW,
                eyeScale = 1.5f
            ),
            limbs = CharacterConfiguration.default().limbs.copy(
                armCount = 6,
                legCount = 4,
                hasWings = true,
                hasTail = true
            )
        )
        val mesh = CharacterMeshBuilder.buildCharacterMesh(customConfig)
        assertTrue(mesh.size > 100)
    }

    @Test
    fun localCharacterRepository_persistsAndResetsConfigurations() = runTest {
        val repository = LocalCharacterRepository()
        val userId = "test_voyager_42"

        // Initial default
        val initial = repository.getCharacter(userId).first()
        assertEquals("genesis_vessel", initial.id)
        assertEquals(1.0f, initial.body.height, 0.001f)

        // Save modification
        val modified = initial.copy(
            name = "Custom Sentinel",
            body = initial.body.copy(height = 1.45f, width = 0.85f),
            material = initial.material.copy(baseColor = 0xFFD500F9)
        )
        val saveResult = repository.saveCharacter(userId, modified)
        assertTrue(saveResult.isSuccess)

        val updated = repository.getCharacter(userId).first()
        assertEquals("Custom Sentinel", updated.name)
        assertEquals(1.45f, updated.body.height, 0.001f)
        assertEquals(0.85f, updated.body.width, 0.001f)
        assertEquals(0xFFD500F9, updated.material.baseColor)

        // Reset
        val resetResult = repository.resetToDefault(userId)
        assertTrue(resetResult.isSuccess)

        val resetConfig = repository.getCharacter(userId).first()
        assertEquals("Genesis Vessel", resetConfig.name)
        assertEquals(1.0f, resetConfig.body.height, 0.001f)
    }

    @Test
    fun characterEditorViewModel_undoRedoStackWorksSeamlessly() = runTest {
        val repository = LocalCharacterRepository()
        val userId = "test_user_undo"
        val viewModel = CharacterEditorViewModel(userId, repository)

        val initialHeight = viewModel.uiState.value.configuration.body.height
        assertFalse(viewModel.uiState.value.canUndo)
        assertFalse(viewModel.uiState.value.canRedo)

        // 1. Modify height
        viewModel.updateBody { b -> b.copy(height = 1.8f) }
        assertEquals(1.8f, viewModel.uiState.value.configuration.body.height, 0.001f)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)
        assertTrue(viewModel.uiState.value.canUndo)
        assertFalse(viewModel.uiState.value.canRedo)

        // 2. Undo
        viewModel.undo()
        assertEquals(initialHeight, viewModel.uiState.value.configuration.body.height, 0.001f)
        assertFalse(viewModel.uiState.value.canUndo)
        assertTrue(viewModel.uiState.value.canRedo)

        // 3. Redo
        viewModel.redo()
        assertEquals(1.8f, viewModel.uiState.value.configuration.body.height, 0.001f)
        assertTrue(viewModel.uiState.value.canUndo)
        assertFalse(viewModel.uiState.value.canRedo)
    }

    @Test
    fun characterEditorViewModel_categoryReset_resetsOnlyCurrentCategory() = runTest {
        val repository = LocalCharacterRepository()
        val userId = "test_user_category_reset"
        val viewModel = CharacterEditorViewModel(userId, repository)

        // Modify Body (Tab 0) and Head (Tab 1)
        viewModel.updateBody { b -> b.copy(height = 1.75f) }
        viewModel.updateHead { h -> h.copy(headWidth = 1.5f) }

        assertEquals(1.75f, viewModel.uiState.value.configuration.body.height, 0.001f)
        assertEquals(1.5f, viewModel.uiState.value.configuration.head.headWidth, 0.001f)

        // Reset category on Tab 0 (Body)
        viewModel.selectTab(0)
        viewModel.resetCurrentCategory()

        // Body must reset, Head must be preserved!
        assertEquals(1.0f, viewModel.uiState.value.configuration.body.height, 0.001f)
        assertEquals(1.5f, viewModel.uiState.value.configuration.head.headWidth, 0.001f)
    }

    @Test
    fun characterEditorViewModel_addAndRemoveCustomLimb() = runTest {
        val repository = LocalCharacterRepository()
        val userId = "test_user_custom_limb"
        val viewModel = CharacterEditorViewModel(userId, repository)

        assertTrue(viewModel.uiState.value.configuration.limbs.customLimbs.isEmpty())

        viewModel.addLimb(LimbType.WING)
        assertEquals(1, viewModel.uiState.value.configuration.limbs.customLimbs.size)
        val addedLimbId = viewModel.uiState.value.configuration.limbs.customLimbs[0].id

        viewModel.removeLimb(addedLimbId)
        assertTrue(viewModel.uiState.value.configuration.limbs.customLimbs.isEmpty())
    }

    @Test
    fun characterEditorViewModel_exitConfirmationHandling() = runTest {
        val repository = LocalCharacterRepository()
        val userId = "test_user_exit"
        val viewModel = CharacterEditorViewModel(userId, repository)

        var exitTriggered = false
        // No changes -> direct exit
        viewModel.requestExit { exitTriggered = true }
        assertTrue(exitTriggered)
        assertFalse(viewModel.uiState.value.showExitConfirmation)

        // With unsaved changes -> shows confirmation
        exitTriggered = false
        viewModel.updateBody { b -> b.copy(width = 1.3f) }
        viewModel.requestExit { exitTriggered = true }
        assertFalse(exitTriggered)
        assertTrue(viewModel.uiState.value.showExitConfirmation)

        // Dismiss
        viewModel.dismissExitConfirmation()
        assertFalse(viewModel.uiState.value.showExitConfirmation)

        // Save
        viewModel.saveCharacter()
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
        assertFalse(viewModel.uiState.value.showExitConfirmation)
    }
}
