package com.example.feature.customization

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.customization.CustomThemeRepository
import com.example.data.customization.LocalCustomThemeRepository
import com.example.data.settings.HorrorPreferences
import com.example.data.settings.ModulePreferences
import com.example.data.settings.ThemePreferences
import com.example.feature.customization.snapshot.CustomizationSnapshotRepository
import com.example.feature.customization.snapshot.LocalCustomizationSnapshotRepository

class CustomizationStudioViewModelFactory(
    private val context: Context,
    private val themePreferences: ThemePreferences = ThemePreferences.getInstance(context),
    private val modulePreferences: ModulePreferences = ModulePreferences(context),
    private val horrorPreferences: HorrorPreferences = HorrorPreferences.getInstance(context),
    private val customThemeRepository: CustomThemeRepository = LocalCustomThemeRepository.getInstance(context),
    private val snapshotRepository: CustomizationSnapshotRepository = LocalCustomizationSnapshotRepository.getInstance(context)
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CustomizationStudioViewModel::class.java)) {
            return CustomizationStudioViewModel(
                themePreferences = themePreferences,
                modulePreferences = modulePreferences,
                horrorPreferences = horrorPreferences,
                customThemeRepository = customThemeRepository,
                snapshotRepository = snapshotRepository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
