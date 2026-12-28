package com.example.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.VoidAccent
import com.example.data.repository.AuthRepository
import com.example.data.repository.ProfileRepository
import com.example.data.settings.HorrorPreferences
import com.example.data.settings.ModulePreferences
import com.example.data.settings.NotificationPreferences
import com.example.data.settings.PrimaryEntryPoint
import com.example.data.settings.ThemePreferences
import com.example.domain.model.AuthState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val notificationPreferences: NotificationPreferences,
    private val themePreferences: ThemePreferences? = null,
    private val modulePreferences: ModulePreferences? = null,
    private val horrorPreferences: HorrorPreferences? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            pushNotificationsEnabled = notificationPreferences.arePushNotificationsEnabled,
            visualTheme = themePreferences?.visualTheme ?: VisualTheme.NIGHT_FOREST,
            accent = themePreferences?.accent ?: VoidAccent.Default,
            motionLevel = themePreferences?.motionLevel ?: MotionLevel.NORMAL,
            primaryEntryPoint = modulePreferences?.primaryEntryPoint ?: PrimaryEntryPoint.WORLD,
            horrorLevel = horrorPreferences?.horrorLevel?.value ?: HorrorLevel.NORMAL
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    fun loadSettings() {
        val currentAuthState = authRepository.authState.value
        val user = (currentAuthState as? AuthState.Authenticated)?.user

        if (user != null) {
            val accountType = if (user.isAnonymous) AccountType.GUEST else AccountType.GOOGLE
            _uiState.value = _uiState.value.copy(
                user = user,
                accountType = accountType,
                pushNotificationsEnabled = notificationPreferences.arePushNotificationsEnabled,
                visualTheme = themePreferences?.visualTheme ?: VisualTheme.NIGHT_FOREST,
                accent = themePreferences?.accent ?: VoidAccent.Default,
                motionLevel = themePreferences?.motionLevel ?: MotionLevel.NORMAL,
                primaryEntryPoint = modulePreferences?.primaryEntryPoint ?: PrimaryEntryPoint.WORLD,
                isLoading = false
            )

            // Refresh from private user document
            viewModelScope.launch {
                val profileResult = profileRepository.getUserProfile(user.uid)
                profileResult.onSuccess { freshUser ->
                    if (freshUser != null) {
                        _uiState.value = _uiState.value.copy(
                            user = freshUser,
                            accountType = if (freshUser.isAnonymous) AccountType.GUEST else AccountType.GOOGLE
                        )
                    }
                }
            }
        }
    }

    fun setVisualTheme(theme: VisualTheme) {
        themePreferences?.visualTheme = theme
        _uiState.value = _uiState.value.copy(visualTheme = theme)
    }

    fun setAccent(accent: VoidAccent) {
        themePreferences?.accent = accent
        _uiState.value = _uiState.value.copy(accent = accent)
    }

    fun setMotionLevel(level: MotionLevel) {
        themePreferences?.motionLevel = level
        _uiState.value = _uiState.value.copy(motionLevel = level)
    }

    fun setPrimaryEntryPoint(entryPoint: PrimaryEntryPoint) {
        modulePreferences?.primaryEntryPoint = entryPoint
        _uiState.value = _uiState.value.copy(primaryEntryPoint = entryPoint)
    }

    fun setPushNotificationsEnabled(enabled: Boolean) {
        notificationPreferences.arePushNotificationsEnabled = enabled
        _uiState.value = _uiState.value.copy(pushNotificationsEnabled = enabled)
    }

    fun setHorrorLevel(level: HorrorLevel) {
        horrorPreferences?.setHorrorLevel(level)
        _uiState.value = _uiState.value.copy(horrorLevel = level)
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.signOut()
            onSignedOut()
        }
    }
}
