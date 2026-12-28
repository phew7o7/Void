package com.example.feature.dashboard.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.feature.dashboard.model.DashboardLayout
import com.example.feature.dashboard.model.DashboardWidgetConfig
import com.example.feature.dashboard.model.DashboardWidgetInstance
import com.example.feature.dashboard.model.DashboardWidgetSize
import com.example.feature.dashboard.model.DashboardWidgetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistence abstraction for user Dashboard layouts.
 * Separates Dashboard layout preferences from visual theme preferences and allows
 * future cloud sync without modifying UI or ViewModel consumers.
 */
interface DashboardLayoutRepository {
    fun observeLayout(userId: String): Flow<DashboardLayout>
    suspend fun getLayout(userId: String): DashboardLayout
    suspend fun saveLayout(userId: String, layout: DashboardLayout)
    suspend fun resetToDefault(userId: String): DashboardLayout
}

/**
 * Local SharedPreferences-backed [DashboardLayoutRepository] storing JSON layouts per user.
 */
class LocalDashboardLayoutRepository(context: Context) : DashboardLayoutRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val layoutsFlow = MutableStateFlow<Map<String, DashboardLayout>>(emptyMap())

    override fun observeLayout(userId: String): Flow<DashboardLayout> {
        val normalizedId = normalizeUserId(userId)
        ensureLoaded(normalizedId)
        return layoutsFlow.map { map ->
            map[normalizedId] ?: DashboardLayout.defaultLayout()
        }
    }

    override suspend fun getLayout(userId: String): DashboardLayout {
        val normalizedId = normalizeUserId(userId)
        return ensureLoaded(normalizedId)
    }

    override suspend fun saveLayout(userId: String, layout: DashboardLayout) {
        val normalizedId = normalizeUserId(userId)
        val normalizedLayout = layout.normalized()
        prefs.edit().putString(keyForUser(normalizedId), serializeLayout(normalizedLayout)).apply()
        layoutsFlow.value = layoutsFlow.value + (normalizedId to normalizedLayout)
    }

    override suspend fun resetToDefault(userId: String): DashboardLayout {
        val normalizedId = normalizeUserId(userId)
        val defaultLayout = DashboardLayout.defaultLayout()
        prefs.edit().remove(keyForUser(normalizedId)).apply()
        layoutsFlow.value = layoutsFlow.value + (normalizedId to defaultLayout)
        return defaultLayout
    }

    private fun ensureLoaded(userId: String): DashboardLayout {
        layoutsFlow.value[userId]?.let { return it }
        val loaded = loadLayout(userId)
        layoutsFlow.value = layoutsFlow.value + (userId to loaded)
        return loaded
    }

    private fun loadLayout(userId: String): DashboardLayout {
        val raw = prefs.getString(keyForUser(userId), null) ?: return DashboardLayout.defaultLayout()
        return deserializeLayout(raw) ?: DashboardLayout.defaultLayout()
    }

    private fun normalizeUserId(userId: String): String {
        return userId.ifBlank { "default_user" }
    }

    private fun keyForUser(userId: String): String = "dashboard_layout_$userId"

    companion object {
        private const val PREFS_NAME = "void_dashboard_layout"

        fun serializeLayout(layout: DashboardLayout): String {
            val root = JSONObject()
            root.put("version", layout.version)
            val arr = JSONArray()
            layout.normalized().widgets.forEach { widget ->
                val obj = JSONObject()
                obj.put("instanceId", widget.instanceId)
                obj.put("type", widget.type.name)
                obj.put("order", widget.order)
                obj.put("isVisible", widget.isVisible)
                obj.put("size", widget.size.name)

                val cfg = JSONObject()
                cfg.put("itemLimit", widget.config.itemLimit)
                cfg.put("showSecondaryMetadata", widget.config.showSecondaryMetadata)
                if (!widget.config.customTitle.isNullOrBlank()) {
                    cfg.put("customTitle", widget.config.customTitle)
                }
                obj.put("config", cfg)
                arr.put(obj)
            }
            root.put("widgets", arr)
            return root.toString()
        }

        fun deserializeLayout(rawJson: String): DashboardLayout? {
            return try {
                val root = JSONObject(rawJson)
                val version = root.optInt("version", DashboardLayout.CURRENT_VERSION)
                val arr = root.optJSONArray("widgets") ?: return null
                val list = mutableListOf<DashboardWidgetInstance>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val typeStr = obj.optString("type", "")
                    val type = DashboardWidgetType.entries.firstOrNull { it.name == typeStr } ?: continue
                    val sizeStr = obj.optString("size", DashboardWidgetSize.STANDARD.name)
                    val size = DashboardWidgetSize.entries.firstOrNull { it.name == sizeStr }
                        ?: DashboardWidgetSize.STANDARD
                    val cfgObj = obj.optJSONObject("config")
                    val config = if (cfgObj != null) {
                        DashboardWidgetConfig(
                            itemLimit = cfgObj.optInt("itemLimit", 2).coerceIn(1, 8),
                            showSecondaryMetadata = cfgObj.optBoolean("showSecondaryMetadata", true),
                            customTitle = if (cfgObj.has("customTitle")) cfgObj.optString("customTitle") else null
                        )
                    } else {
                        DashboardWidgetConfig()
                    }
                    list.add(
                        DashboardWidgetInstance(
                            instanceId = obj.optString("instanceId", "widget_${type.name.lowercase()}_$i"),
                            type = type,
                            order = obj.optInt("order", i),
                            isVisible = obj.optBoolean("isVisible", true),
                            size = size,
                            config = config
                        )
                    )
                }
                if (list.isEmpty()) DashboardLayout.defaultLayout() else DashboardLayout(version, list).normalized()
            } catch (_: Exception) {
                null
            }
        }
    }
}
