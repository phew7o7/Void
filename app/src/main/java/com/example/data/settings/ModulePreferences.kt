package com.example.data.settings

import android.content.Context
import android.content.SharedPreferences
import com.example.core.ui.module.VoidModule
import com.example.core.ui.module.VoidModuleRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * User's preferred primary entry point when launching VOID.
 */
enum class PrimaryEntryPoint(val displayName: String, val route: String) {
    WORLD("World", "world"),
    DASHBOARD("Dashboard", "dashboard"),
    FEED("Feed", "feed")
}

/**
 * State representing user module customization and discovery preferences.
 */
data class ModulePreferencesState(
    val primaryEntryPoint: PrimaryEntryPoint = PrimaryEntryPoint.WORLD,
    val pinnedModuleIds: Set<String> = setOf("world", "feed", "dashboard", "weather", "movies"),
    val hiddenModuleIds: Set<String> = emptySet(),
    val moduleOrder: List<String> = emptyList(),
    val recentModuleIds: List<String> = emptyList(),
    val selectedInterests: Set<String> = emptySet(),
    val personalizeDiscovery: Boolean = true
) {
    /**
     * Resolves the list of active modules for the Dynamic Tab Rail.
     * Includes pinned modules in the user's preferred or natural order,
     * filtering out hidden modules.
     */
    fun resolveTabRailModules(): List<VoidModule> {
        val all = VoidModuleRegistry.allModules
        return all
            .filter { module ->
                pinnedModuleIds.contains(module.id) && !hiddenModuleIds.contains(module.id)
            }
            .sortedBy { module ->
                val customIndex = moduleOrder.indexOf(module.id)
                if (customIndex != -1) customIndex else module.order
            }
    }
}

/**
 * Lightweight local preference persistence for VOID Module, World discovery,
 * and interest personalization settings.
 */
class ModulePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadSettings())
    val state: StateFlow<ModulePreferencesState> = _state.asStateFlow()

    private fun loadSettings(): ModulePreferencesState {
        val entryPointName = prefs.getString(KEY_PRIMARY_ENTRY_POINT, PrimaryEntryPoint.WORLD.name)
        val entryPoint = try {
            PrimaryEntryPoint.valueOf(entryPointName ?: PrimaryEntryPoint.WORLD.name)
        } catch (e: Exception) {
            PrimaryEntryPoint.WORLD
        }

        val pinnedSet = prefs.getStringSet(
            KEY_PINNED_MODULES,
            setOf("world", "feed", "dashboard", "weather", "movies")
        )?.toSet() ?: setOf("world", "feed", "dashboard", "weather", "movies")

        val hiddenSet = prefs.getStringSet(KEY_HIDDEN_MODULES, emptySet())?.toSet() ?: emptySet()
        val orderString = prefs.getString(KEY_MODULE_ORDER, "") ?: ""
        val orderList = if (orderString.isNotBlank()) orderString.split(",").filter { it.isNotBlank() } else emptyList()

        val recentString = prefs.getString(KEY_RECENT_MODULES, "") ?: ""
        val recentList = if (recentString.isNotBlank()) recentString.split(",").filter { it.isNotBlank() } else emptyList()

        val interestsSet = prefs.getStringSet(KEY_SELECTED_INTERESTS, emptySet())?.toSet() ?: emptySet()
        val personalize = prefs.getBoolean(KEY_PERSONALIZE_DISCOVERY, true)

        return ModulePreferencesState(
            primaryEntryPoint = entryPoint,
            pinnedModuleIds = pinnedSet,
            hiddenModuleIds = hiddenSet,
            moduleOrder = orderList,
            recentModuleIds = recentList,
            selectedInterests = interestsSet,
            personalizeDiscovery = personalize
        )
    }

    var primaryEntryPoint: PrimaryEntryPoint
        get() = _state.value.primaryEntryPoint
        set(value) {
            prefs.edit().putString(KEY_PRIMARY_ENTRY_POINT, value.name).apply()
            _state.value = _state.value.copy(primaryEntryPoint = value)
        }

    fun togglePinModule(moduleId: String) {
        val currentPinned = _state.value.pinnedModuleIds.toMutableSet()
        if (currentPinned.contains(moduleId)) {
            // Keep at least one module pinned
            if (currentPinned.size > 1) {
                currentPinned.remove(moduleId)
            }
        } else {
            currentPinned.add(moduleId)
        }
        prefs.edit().putStringSet(KEY_PINNED_MODULES, currentPinned).apply()
        _state.value = _state.value.copy(pinnedModuleIds = currentPinned)
    }

    fun setModuleHidden(moduleId: String, isHidden: Boolean) {
        val currentHidden = _state.value.hiddenModuleIds.toMutableSet()
        if (isHidden) {
            currentHidden.add(moduleId)
        } else {
            currentHidden.remove(moduleId)
        }
        prefs.edit().putStringSet(KEY_HIDDEN_MODULES, currentHidden).apply()
        _state.value = _state.value.copy(hiddenModuleIds = currentHidden)
    }

    fun updateModuleOrder(orderedIds: List<String>) {
        val sanitized = orderedIds.distinct().filter { it.isNotBlank() }
        prefs.edit().putString(KEY_MODULE_ORDER, sanitized.joinToString(",")).apply()
        _state.value = _state.value.copy(moduleOrder = sanitized)
    }

    fun recordModuleOpened(moduleId: String) {
        if (moduleId.isBlank()) return
        val updated = (listOf(moduleId) + _state.value.recentModuleIds.filterNot { it == moduleId }).take(6)
        prefs.edit().putString(KEY_RECENT_MODULES, updated.joinToString(",")).apply()
        _state.value = _state.value.copy(recentModuleIds = updated)
    }

    fun toggleInterest(interest: String) {
        val current = _state.value.selectedInterests.toMutableSet()
        if (current.contains(interest)) {
            current.remove(interest)
        } else {
            current.add(interest)
        }
        prefs.edit().putStringSet(KEY_SELECTED_INTERESTS, current).apply()
        _state.value = _state.value.copy(selectedInterests = current)
    }

    fun setInterests(interests: Set<String>) {
        val copy = interests.toSet()
        prefs.edit().putStringSet(KEY_SELECTED_INTERESTS, copy).apply()
        _state.value = _state.value.copy(selectedInterests = copy)
    }

    fun setPersonalizeDiscovery(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PERSONALIZE_DISCOVERY, enabled).apply()
        _state.value = _state.value.copy(personalizeDiscovery = enabled)
    }

    companion object {
        private const val PREFS_NAME = "void_module_preferences"
        private const val KEY_PRIMARY_ENTRY_POINT = "primary_entry_point"
        private const val KEY_PINNED_MODULES = "pinned_modules"
        private const val KEY_HIDDEN_MODULES = "hidden_modules"
        private const val KEY_MODULE_ORDER = "module_order"
        private const val KEY_RECENT_MODULES = "recent_modules"
        private const val KEY_SELECTED_INTERESTS = "selected_interests"
        private const val KEY_PERSONALIZE_DISCOVERY = "personalize_discovery"
    }
}
