package com.example.feature.customization

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.customization.CustomThemeRepository
import com.example.data.customization.LocalCustomThemeRepository

class ThemeCreatorViewModelFactory(
    private val context: Context,
    private val themeId: String?,
    private val themeRepository: CustomThemeRepository = LocalCustomThemeRepository.getInstance(context)
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ThemeCreatorViewModel::class.java)) {
            return ThemeCreatorViewModel(
                themeRepository = themeRepository,
                initialThemeId = themeId
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
