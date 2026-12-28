package com.example.core.ui.horror.discovery

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

interface DiscoveryRepository {
    fun getDiscoveries(): Flow<List<Discovery>>
    suspend fun recordDiscovery(discoveryId: String, fragment: LoreFragment): Boolean
    suspend fun acknowledgeDiscovery(discoveryId: String)
    suspend fun clearDiscoveries()
}

/**
 * Local SharedPreferences-backed implementation for safe ARG discovery persistence.
 * Prevents duplicate discovery recording and stores discovered lore fragments securely.
 */
class LocalDiscoveryRepository(context: Context) : DiscoveryRepository {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _discoveriesFlow = MutableStateFlow<List<Discovery>>(loadDiscoveries())

    override fun getDiscoveries(): Flow<List<Discovery>> = _discoveriesFlow.asStateFlow()

    private fun loadDiscoveries(): List<Discovery> {
        val rawJson = prefs.getString(KEY_DISCOVERIES, null) ?: return emptyList()
        val list = mutableListOf<Discovery>()
        try {
            val jsonArray = JSONArray(rawJson)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val fragmentObj = obj.getJSONObject("fragment")
                val fragment = LoreFragment(
                    id = fragmentObj.getString("id"),
                    title = fragmentObj.getString("title"),
                    textSnippet = fragmentObj.getString("textSnippet"),
                    sectorOrigin = fragmentObj.getString("sectorOrigin"),
                    orderInChain = fragmentObj.optInt("orderInChain", 1),
                    nextClueReference = if (fragmentObj.has("nextClueReference")) fragmentObj.getString("nextClueReference") else null
                )
                val discovery = Discovery(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    clueReference = obj.getString("clueReference"),
                    fragment = fragment,
                    state = DiscoveryState.valueOf(obj.optString("state", DiscoveryState.DISCOVERED.name)),
                    discoveredAt = obj.optLong("discoveredAt", System.currentTimeMillis())
                )
                list.add(discovery)
            }
        } catch (_: Exception) {
            // Safe fallback on deserialization irregularity
        }
        return list
    }

    private fun saveDiscoveries(list: List<Discovery>) {
        try {
            val jsonArray = JSONArray()
            for (d in list) {
                val obj = JSONObject()
                obj.put("id", d.id)
                obj.put("title", d.title)
                obj.put("clueReference", d.clueReference)
                obj.put("state", d.state.name)
                obj.put("discoveredAt", d.discoveredAt)

                val fragObj = JSONObject()
                fragObj.put("id", d.fragment.id)
                fragObj.put("title", d.fragment.title)
                fragObj.put("textSnippet", d.fragment.textSnippet)
                fragObj.put("sectorOrigin", d.fragment.sectorOrigin)
                fragObj.put("orderInChain", d.fragment.orderInChain)
                if (d.fragment.nextClueReference != null) {
                    fragObj.put("nextClueReference", d.fragment.nextClueReference)
                }
                obj.put("fragment", fragObj)
                jsonArray.put(obj)
            }
            prefs.edit().putString(KEY_DISCOVERIES, jsonArray.toString()).apply()
        } catch (_: Exception) {
            // Safe failure mode
        }
        _discoveriesFlow.value = list
    }

    override suspend fun recordDiscovery(discoveryId: String, fragment: LoreFragment): Boolean {
        val current = _discoveriesFlow.value
        // Duplicate discovery prevention
        if (current.any { it.id == discoveryId }) {
            return false
        }

        val newDiscovery = Discovery(
            id = discoveryId,
            title = fragment.title,
            clueReference = fragment.nextClueReference ?: "Sector Archive",
            fragment = fragment,
            state = DiscoveryState.DISCOVERED,
            discoveredAt = System.currentTimeMillis()
        )
        val updated = current + newDiscovery
        saveDiscoveries(updated)
        return true
    }

    override suspend fun acknowledgeDiscovery(discoveryId: String) {
        val current = _discoveriesFlow.value
        val updated = current.map {
            if (it.id == discoveryId) it.copy(state = DiscoveryState.ACKNOWLEDGED) else it
        }
        saveDiscoveries(updated)
    }

    override suspend fun clearDiscoveries() {
        prefs.edit().remove(KEY_DISCOVERIES).apply()
        _discoveriesFlow.value = emptyList()
    }

    companion object {
        const val PREFS_NAME = "void_arg_discoveries"
        const val KEY_DISCOVERIES = "recorded_discoveries"

        @Volatile
        private var instance: LocalDiscoveryRepository? = null

        fun getInstance(context: Context): LocalDiscoveryRepository {
            return instance ?: synchronized(this) {
                instance ?: LocalDiscoveryRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
