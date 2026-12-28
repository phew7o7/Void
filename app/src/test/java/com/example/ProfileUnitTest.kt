package com.example

import com.example.domain.model.ProfileValidator
import com.example.domain.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ProfileUnitTest {

    @Test
    fun profileValidator_validatesDisplayNameCorrectly() {
        // Valid display names
        val validResult = ProfileValidator.validateDisplayName("  VoidWalker  ")
        assertTrue(validResult.isSuccess)
        assertEquals("VoidWalker", validResult.getOrThrow())

        // Blank display name
        val blankResult = ProfileValidator.validateDisplayName("   ")
        assertTrue(blankResult.isFailure)

        // Display name too short (< 2 chars)
        val shortResult = ProfileValidator.validateDisplayName(" A ")
        assertTrue(shortResult.isFailure)

        // Display name too long (> 30 chars)
        val longResult = ProfileValidator.validateDisplayName("A".repeat(31))
        assertTrue(longResult.isFailure)
    }

    @Test
    fun userEditingDisplayName_preservesOriginalNameAndProtectedFields() {
        val initialUser = User(
            uid = "uid-abc-123",
            displayName = "Phew",
            originalName = "Phew",
            email = "phew@example.com",
            createdAt = 1700000000000L
        )

        // When user edits display name to "VoidWalker"
        val updatedDisplayName = "VoidWalker"
        val updatedUser = initialUser.copy(displayName = updatedDisplayName)

        // Verify displayName changed
        assertEquals("VoidWalker", updatedUser.displayName)

        // Verify protected identity fields remain UNCHANGED
        assertEquals("uid-abc-123", updatedUser.uid)
        assertEquals("Phew", updatedUser.originalName)
        assertEquals("phew@example.com", updatedUser.email)
        assertEquals(1700000000000L, updatedUser.createdAt)
    }

    @Test
    fun profileViewModel_updateDisplayName_resetsSavingAndEditingStatesOnCompletion() = kotlinx.coroutines.test.runTest {
        val testDispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)
        kotlinx.coroutines.Dispatchers.setMain(testDispatcher)

        try {
            val initialUser = User(
                uid = "test-uid",
                displayName = "OldName",
                originalName = "OldName",
                email = "test@example.com",
                createdAt = 1000L
            )

            val fakeProfileRepository = object : com.example.data.repository.ProfileRepository {
                override suspend fun getUserProfile(uid: String): Result<User?> = Result.success(initialUser)
                override suspend fun updateDisplayName(uid: String, newDisplayName: String): Result<User> {
                    return Result.success(initialUser.copy(displayName = newDisplayName))
                }
            }

            val fakeAuthRepository = object : com.example.data.repository.AuthRepository {
                override val authState: kotlinx.coroutines.flow.StateFlow<com.example.domain.model.AuthState> =
                    kotlinx.coroutines.flow.MutableStateFlow(com.example.domain.model.AuthState.Authenticated(initialUser))
                override suspend fun checkUserProfile(uid: String, email: String) {}
                override suspend fun createProfile(displayName: String): Result<User> = Result.success(initialUser)
                override suspend fun signInWithGoogle(context: android.content.Context): Result<Unit> = Result.success(Unit)
                override suspend fun signInAnonymously(): Result<Unit> = Result.success(Unit)
                override suspend fun signOut() {}
                override fun updateCachedUser(user: User) {}
            }

            val viewModel = com.example.feature.profile.ProfileViewModel(fakeProfileRepository, fakeAuthRepository)

            // Start editing
            viewModel.startEditing()
            assertTrue(viewModel.uiState.value.isEditing)

            // Perform display name update
            viewModel.updateDisplayName("NewName")

            // Verify state immediately after update
            val state = viewModel.uiState.value
            assertEquals("isSaving must reset to false, actual state: $state", false, state.isSaving)
            assertEquals("isEditing must reset to false, actual state: $state", false, state.isEditing)
            assertEquals("Expected displayName 'NewName', actual user: ${state.user}", "NewName", state.user?.displayName)
            assertEquals("Expected success message, actual state: $state", "Display name updated successfully.", state.successMessage)
        } finally {
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }
}
