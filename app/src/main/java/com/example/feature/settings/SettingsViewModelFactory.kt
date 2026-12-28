package com.example.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.core.util.AuthRepositoryProvider
import com.example.core.util.ProfileRepositoryProvider
import com.example.data.repository.AuthRepository
import com.example.data.repository.ProfileRepository
import com.example.data.settings.HorrorPreferences
import com.example.data.settings.ModulePreferences
import com.example.data.settings.NotificationPreferences
import com.example.data.settings.ThemePreferences

class SettingsViewModelFactory(
    private val context: Context,
    private val authRepository: AuthRepository = AuthRepositoryProvider.instance,
    private val profileRepository: ProfileRepository = ProfileRepositoryProvider.instance,
    private val notificationPreferences: NotificationPreferences = NotificationPreferences.getInstance(context),
    private val themePreferences: ThemePreferences = ThemePreferences.getInstance(context),
    private val modulePreferences: ModulePreferences = ModulePreferences(context),
    private val horrorPreferences: HorrorPreferences = HorrorPreferences.getInstance(context)
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            return SettingsViewModel(
                authRepository = authRepository,
                profileRepository = profileRepository,
                notificationPreferences = notificationPreferences,
                themePreferences = themePreferences,
                modulePreferences = modulePreferences,
                horrorPreferences = horrorPreferences
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
