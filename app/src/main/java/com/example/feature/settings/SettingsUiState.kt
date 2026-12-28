package com.example.feature.settings

import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.VoidAccent
import com.example.data.settings.PrimaryEntryPoint
import com.example.domain.model.User

enum class AccountType {
    GOOGLE,
    GUEST
}

data class SettingsUiState(
    val user: User? = null,
    val accountType: AccountType = AccountType.GOOGLE,
    val pushNotificationsEnabled: Boolean = true,
    val visualTheme: VisualTheme = VisualTheme.NIGHT_FOREST,
    val accent: VoidAccent = VoidAccent.Default,
    val motionLevel: MotionLevel = MotionLevel.NORMAL,
    val primaryEntryPoint: PrimaryEntryPoint = PrimaryEntryPoint.WORLD,
    val horrorLevel: HorrorLevel = HorrorLevel.NORMAL,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
