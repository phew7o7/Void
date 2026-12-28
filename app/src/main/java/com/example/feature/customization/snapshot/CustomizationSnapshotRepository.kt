package com.example.feature.customization.snapshot

import android.content.Context
import android.content.SharedPreferences
import com.example.data.settings.HorrorPreferences
import com.example.data.settings.ModulePreferences
import com.example.data.settings.ThemePreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.util.UUID

/**
 * Repository for saving, retrieving, and restoring visual customization snapshots.
 */
interface CustomizationSnapshotRepository {
    val snapshots: StateFlow<List<CustomizationSnapshot>>
    fun getSnapshotById(id: String): CustomizationSnapshot?
    suspend fun saveSnapshot(name: String, description: String = ""): Result<CustomizationSnapshot>
    suspend fun restoreSnapshot(id: String): Result<CustomizationSnapshot>
    suspend fun deleteSnapshot(id: String): Result<Unit>
}

/**
 * SharedPreferences-backed local implementation of CustomizationSnapshotRepository.
 */
class LocalCustomizationSnapshotRepository(
    context: Context,
    private val themePreferences: ThemePreferences = ThemePreferences.getInstance(context),
    private val modulePreferences: ModulePreferences = ModulePreferences(context),
    private val horrorPreferences: HorrorPreferences = HorrorPreferences.getInstance(context)
) : CustomizationSnapshotRepository {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _snapshots = MutableStateFlow<List<CustomizationSnapshot>>(emptyList())
    override val snapshots: StateFlow<List<CustomizationSnapshot>> = _snapshots.asStateFlow()

    init {
        loadSnapshots()
    }

    private fun loadSnapshots() {
        val loaded = mutableListOf<CustomizationSnapshot>()
        val savedJsonArrayStr = prefs.getString(KEY_SAVED_SNAPSHOTS, null)
        if (!savedJsonArrayStr.isNullOrBlank()) {
            try {
                val jsonArray = JSONArray(savedJsonArrayStr)
                for (i in 0 until jsonArray.length()) {
                    val snapshotStr = jsonArray.getString(i)
                    CustomizationSnapshot.fromJson(snapshotStr)?.let {
                        loaded.add(it)
                    }
                }
            } catch (e: Exception) {
                // Graceful fallback
            }
        }
        _snapshots.value = loaded
    }

    private fun persistSnapshots() {
        val jsonArray = JSONArray()
        for (snapshot in _snapshots.value) {
            jsonArray.put(snapshot.toJson())
        }
        prefs.edit().putString(KEY_SAVED_SNAPSHOTS, jsonArray.toString()).apply()
    }

    override fun getSnapshotById(id: String): CustomizationSnapshot? {
        return _snapshots.value.find { it.id == id }
    }

    override suspend fun saveSnapshot(name: String, description: String): Result<CustomizationSnapshot> {
        val currentThemeSettings = themePreferences.themeState.value
        val currentEntryPoint = modulePreferences.state.value.primaryEntryPoint
        val currentHorrorLevel = horrorPreferences.horrorLevel.value

        val snapshot = CustomizationSnapshot(
            id = UUID.randomUUID().toString(),
            name = if (name.isNotBlank()) name.trim() else "Snapshot ${_snapshots.value.size + 1}",
            description = description.trim(),
            createdAt = System.currentTimeMillis(),
            visualTheme = currentThemeSettings.visualTheme,
            accentId = currentThemeSettings.accent.id,
            motionLevel = currentThemeSettings.motionLevel,
            layoutDensity = currentThemeSettings.layoutDensity,
            glassOpacity = currentThemeSettings.glassOpacity,
            borderIntensity = currentThemeSettings.borderIntensity,
            atmosphereIntensity = currentThemeSettings.atmosphereIntensity,
            primaryEntryPoint = currentEntryPoint,
            horrorLevel = currentHorrorLevel,
            activeCustomThemeId = currentThemeSettings.activeCustomThemeId,
            customThemeJson = currentThemeSettings.customThemeJson
        )

        val updated = _snapshots.value.toMutableList()
        updated.add(0, snapshot) // newest first
        _snapshots.value = updated
        persistSnapshots()

        return Result.success(snapshot)
    }

    override suspend fun restoreSnapshot(id: String): Result<CustomizationSnapshot> {
        val snapshot = getSnapshotById(id)
            ?: return Result.failure(NoSuchElementException("Snapshot not found"))

        // Apply theme settings
        themePreferences.updateAll(snapshot.toThemeSettings())

        // Apply navigation entry point
        modulePreferences.primaryEntryPoint = snapshot.primaryEntryPoint

        // Apply horror level
        horrorPreferences.setHorrorLevel(snapshot.horrorLevel)

        return Result.success(snapshot)
    }

    override suspend fun deleteSnapshot(id: String): Result<Unit> {
        val updated = _snapshots.value.toMutableList()
        val removed = updated.removeAll { it.id == id }
        if (!removed) {
            return Result.failure(NoSuchElementException("Snapshot not found"))
        }
        _snapshots.value = updated
        persistSnapshots()
        return Result.success(Unit)
    }

    companion object {
        const val PREFS_NAME = "void_customization_snapshots_prefs"
        const val KEY_SAVED_SNAPSHOTS = "saved_snapshots_json"

        @Volatile
        private var instance: LocalCustomizationSnapshotRepository? = null

        fun getInstance(context: Context): LocalCustomizationSnapshotRepository {
            return instance ?: synchronized(this) {
                instance ?: LocalCustomizationSnapshotRepository(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
