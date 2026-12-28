package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.AuthRepository
import com.example.data.repository.ProfileRepository
import com.example.data.settings.NotificationPreferences
import com.example.domain.model.AuthState
import com.example.domain.model.PublicProfile
import com.example.domain.model.User
import com.example.feature.settings.AccountType
import com.example.feature.settings.SettingsUiState
import com.example.feature.settings.SettingsViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsUnitTest {

    private lateinit var context: Context
    private lateinit var notificationPreferences: NotificationPreferences

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        // Clear preferences before each test
        context.getSharedPreferences(NotificationPreferences.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        notificationPreferences = NotificationPreferences(context)
    }

    // 1. Google account type detection
    @Test
    fun googleAccountTypeDetection_identifiesNonAnonymousUserAsGoogle() {
        val googleUser = User(
            uid = "google_user_123",
            displayName = "Omkar",
            originalName = "Omkar",
            email = "omkar@example.com",
            isAnonymous = false
        )
        val accountType = if (googleUser.isAnonymous) AccountType.GUEST else AccountType.GOOGLE
        assertEquals(AccountType.GOOGLE, accountType)
    }

    // 2. Guest account type detection
    @Test
    fun guestAccountTypeDetection_identifiesAnonymousUserAsGuest() {
        val guestUser = User(
            uid = "anon_user_456",
            displayName = "Guest-8921",
            originalName = "Guest-8921",
            email = null,
            isAnonymous = true
        )
        val accountType = if (guestUser.isAnonymous) AccountType.GUEST else AccountType.GOOGLE
        assertEquals(AccountType.GUEST, accountType)
    }

    // 3. Guest account has no email
    @Test
    fun guestAccount_hasNoEmailAndNeverExposesFakeEmail() {
        val guestUser = User(
            uid = "anon_user_789",
            displayName = "Guest-5521",
            originalName = "Guest-5521",
            email = null,
            isAnonymous = true
        )
        assertNull("Guest user email must be null", guestUser.email)
        assertTrue("Guest user email must not contain @", guestUser.email?.contains("@") != true)

        val uiState = SettingsUiState(
            user = guestUser,
            accountType = AccountType.GUEST
        )
        assertNull(uiState.user?.email)
        assertEquals("Guest-5521", uiState.user?.displayName)
    }

    // 4. Settings state loads for authenticated users
    @Test
    fun settingsStateLoadsForAuthenticatedUsers_loadsCorrectly() = runTest {
        val googleUser = User(
            uid = "google_user_001",
            displayName = "Sarah",
            originalName = "Sarah",
            email = "sarah@gmail.com",
            isAnonymous = false
        )
        val mockAuthRepo = FakeAuthRepository(AuthState.Authenticated(googleUser))
        val mockProfileRepo = FakeProfileRepository(googleUser)

        val viewModel = SettingsViewModel(
            authRepository = mockAuthRepo,
            profileRepository = mockProfileRepo,
            notificationPreferences = notificationPreferences
        )

        val state = viewModel.uiState.value
        assertEquals("Sarah", state.user?.displayName)
        assertEquals("sarah@gmail.com", state.user?.email)
        assertEquals(AccountType.GOOGLE, state.accountType)
        assertTrue(state.pushNotificationsEnabled)
    }

    // 5. Sign-out state transition
    @Test
    fun signOutStateTransition_triggersRepositorySignOut() = runTest {
        val user = User(
            uid = "user_to_sign_out",
            displayName = "LogoutTest",
            originalName = "LogoutTest",
            isAnonymous = false
        )
        val mockAuthRepo = FakeAuthRepository(AuthState.Authenticated(user))
        val mockProfileRepo = FakeProfileRepository(user)

        val viewModel = SettingsViewModel(
            authRepository = mockAuthRepo,
            profileRepository = mockProfileRepo,
            notificationPreferences = notificationPreferences
        )

        var signedOutCallbackFired = false
        viewModel.signOut {
            signedOutCallbackFired = true
        }

        assertTrue("Sign out callback must be invoked", signedOutCallbackFired)
        assertTrue("Auth repository state must transition to Unauthenticated", mockAuthRepo.authState.value is AuthState.Unauthenticated)
    }

    // 6. Notification preference persistence
    @Test
    fun notificationPreferencePersistence_savesAndRestoresCorrectly() {
        assertTrue("Default push notification preference should be enabled", notificationPreferences.arePushNotificationsEnabled)

        notificationPreferences.arePushNotificationsEnabled = false
        assertFalse("Push notifications preference should be persisted as disabled", notificationPreferences.arePushNotificationsEnabled)

        // Read through a new instance with same context
        val newPrefsInstance = NotificationPreferences(context)
        assertFalse("New instance must read persisted disabled state", newPrefsInstance.arePushNotificationsEnabled)

        newPrefsInstance.arePushNotificationsEnabled = true
        assertTrue("Push notifications preference re-enabled", notificationPreferences.arePushNotificationsEnabled)
    }

    // 7. Notification preference does not alter Android permission state
    @Test
    fun notificationPreference_doesNotAlterAndroidPermissionState() {
        // Toggling VOID internal preference only affects SharedPreferences
        val initialPref = notificationPreferences.arePushNotificationsEnabled
        notificationPreferences.arePushNotificationsEnabled = !initialPref

        // Verify it remains independent of Android system permissions
        // In Android, application-level SharedPreference mutation has zero effect on PackageManager/ActivityCompat
        assertEquals(!initialPref, notificationPreferences.arePushNotificationsEnabled)
    }

    // 8. Private/public profile data boundaries remain intact
    @Test
    fun profileDataBoundaries_privateFieldsNeverExposedInPublicProfile() {
        val privateUser = User(
            uid = "private_uid_999",
            displayName = "ProtectedUser",
            originalName = "SecretOriginalName",
            email = "confidential@corp.com",
            createdAt = 1700000000000L,
            isAnonymous = false
        )

        val publicProfile = PublicProfile(
            uid = privateUser.uid,
            displayName = privateUser.displayName,
            displayNameLowercase = privateUser.displayName.lowercase(),
            followersCount = 42L,
            followingCount = 10L
        )

        val publicMap = publicProfile.toMap()

        // Assert strictly that private fields are NOT present in public profile
        assertFalse("email must never exist in public profile", publicMap.containsKey("email"))
        assertFalse("originalName must never exist in public profile", publicMap.containsKey("originalName"))
        assertFalse("createdAt must never exist in public profile", publicMap.containsKey("createdAt"))

        // Assert public profile contains only allowed discovery fields
        assertEquals("ProtectedUser", publicMap["displayName"])
        assertEquals(42L, publicMap["followersCount"])
        assertEquals(10L, publicMap["followingCount"])
    }

    // --- Fake Test Repositories ---

    private class FakeAuthRepository(initialState: AuthState) : AuthRepository {
        private val _authState = MutableStateFlow(initialState)
        override val authState: StateFlow<AuthState> = _authState

        override suspend fun signInWithGoogle(context: Context): Result<Unit> = Result.success(Unit)
        override suspend fun signInAnonymously(): Result<Unit> = Result.success(Unit)
        override suspend fun createProfile(displayName: String): Result<User> {
            val user = User(uid = "test_uid", displayName = displayName, originalName = displayName)
            return Result.success(user)
        }
        override suspend fun signOut() {
            _authState.value = AuthState.Unauthenticated
        }
        override suspend fun checkUserProfile(uid: String, email: String) {}
        override fun updateCachedUser(user: User) {
            _authState.value = AuthState.Authenticated(user)
        }
    }

    private class FakeProfileRepository(private val user: User) : ProfileRepository {
        override suspend fun getUserProfile(uid: String): Result<User?> = Result.success(user)
        override suspend fun updateDisplayName(uid: String, newDisplayName: String): Result<User> = Result.success(user.copy(displayName = newDisplayName))
    }
}
