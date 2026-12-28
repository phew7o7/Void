package com.example.data.settings

import android.content.Context
import android.content.SharedPreferences
import com.example.core.ui.horror.HorrorLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persisted Horror & Reality-Layer Preferences
 *
 * Lightweight, synchronous cold-start storage for the user's selected [HorrorLevel].
 * Immediately updates reactive [StateFlow] without requiring an application restart.
 */
class HorrorPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _horrorLevel = MutableStateFlow(loadHorrorLevel())
    val horrorLevel: StateFlow<HorrorLevel> = _horrorLevel.asStateFlow()

    private fun loadHorrorLevel(): HorrorLevel {
        val levelValue = prefs.getInt(KEY_HORROR_LEVEL, HorrorLevel.NORMAL.value)
        return HorrorLevel.fromValue(levelValue)
    }

    fun setHorrorLevel(level: HorrorLevel) {
        prefs.edit().putInt(KEY_HORROR_LEVEL, level.value).apply()
        _horrorLevel.value = level
    }

    companion object {
        const val PREFS_NAME = "void_horror_prefs"
        const val KEY_HORROR_LEVEL = "horror_level"

        @Volatile
        private var instance: HorrorPreferences? = null

        fun getInstance(context: Context): HorrorPreferences {
            return instance ?: synchronized(this) {
                instance ?: HorrorPreferences(context.applicationContext).also { instance = it }
            }
        }
    }
}
