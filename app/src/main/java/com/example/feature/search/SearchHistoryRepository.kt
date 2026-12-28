package com.example.feature.search

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.util.Locale

data class SearchHistoryState(
    val queries: List<String> = emptyList(),
    val saveEnabled: Boolean = true
)

interface SearchHistoryRepository {
    fun observeHistory(userId: String): Flow<SearchHistoryState>
    fun recordQuery(userId: String, query: String)
    fun removeQuery(userId: String, query: String)
    fun clearHistory(userId: String)
    fun setSaveEnabled(userId: String, enabled: Boolean)
}

/**
 * Device-local, privacy-conscious search history repository backed by SharedPreferences.
 * Recent searches remain local to the device and are never uploaded to Firestore.
 */
class LocalSearchHistoryRepository(context: Context) : SearchHistoryRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val stateMap = mutableMapOf<String, MutableStateFlow<SearchHistoryState>>()

    private fun flowFor(userId: String): MutableStateFlow<SearchHistoryState> {
        val safeId = userId.ifBlank { "default" }
        return stateMap.getOrPut(safeId) {
            MutableStateFlow(loadState(safeId))
        }
    }

    override fun observeHistory(userId: String): Flow<SearchHistoryState> {
        return flowFor(userId).asStateFlow()
    }

    private fun normalizeHistoryQuery(query: String): String {
        return query.trim().replace(Regex("\\s+"), " ")
    }

    override fun recordQuery(userId: String, query: String) {
        val safeId = userId.ifBlank { "default" }
        val normalized = normalizeHistoryQuery(query)
        if (normalized.length < MIN_QUERY_LENGTH) return

        val flow = flowFor(safeId)
        if (!flow.value.saveEnabled) return

        val updated = (listOf(normalized) + flow.value.queries.filterNot {
            it.equals(normalized, ignoreCase = true)
        }).take(MAX_HISTORY_ITEMS)

        persistQueries(safeId, updated)
        flow.value = flow.value.copy(queries = updated)
    }

    override fun removeQuery(userId: String, query: String) {
        val safeId = userId.ifBlank { "default" }
        val normalized = normalizeHistoryQuery(query)
        val flow = flowFor(safeId)
        val updated = flow.value.queries.filterNot { it.equals(normalized, ignoreCase = true) }
        persistQueries(safeId, updated)
        flow.value = flow.value.copy(queries = updated)
    }

    override fun clearHistory(userId: String) {
        val safeId = userId.ifBlank { "default" }
        prefs.edit().remove(historyKey(safeId)).apply()
        val flow = flowFor(safeId)
        flow.value = flow.value.copy(queries = emptyList())
    }

    override fun setSaveEnabled(userId: String, enabled: Boolean) {
        val safeId = userId.ifBlank { "default" }
        prefs.edit().putBoolean(enabledKey(safeId), enabled).apply()
        val flow = flowFor(safeId)
        if (!enabled) {
            prefs.edit().remove(historyKey(safeId)).apply()
            flow.value = SearchHistoryState(queries = emptyList(), saveEnabled = false)
        } else {
            flow.value = flow.value.copy(saveEnabled = true)
        }
    }

    private fun loadState(safeId: String): SearchHistoryState {
        val enabled = prefs.getBoolean(enabledKey(safeId), true)
        if (!enabled) return SearchHistoryState(queries = emptyList(), saveEnabled = false)
        val raw = prefs.getString(historyKey(safeId), null)
        val list = mutableListOf<String>()
        if (!raw.isNullOrBlank()) {
            try {
                val array = JSONArray(raw)
                for (i in 0 until array.length()) {
                    val item = array.optString(i, "").trim()
                    if (item.length >= MIN_QUERY_LENGTH) {
                        list.add(item)
                    }
                }
            } catch (_: Exception) {
                // Ignore malformed local preference entry cleanly
            }
        }
        return SearchHistoryState(
            queries = list.distinctBy { it.lowercase(Locale.ROOT) }.take(MAX_HISTORY_ITEMS),
            saveEnabled = true
        )
    }

    private fun persistQueries(safeId: String, queries: List<String>) {
        val array = JSONArray()
        queries.forEach { array.put(it) }
        prefs.edit().putString(historyKey(safeId), array.toString()).apply()
    }

    private fun historyKey(safeId: String) = "queries_$safeId"
    private fun enabledKey(safeId: String) = "save_enabled_$safeId"

    companion object {
        private const val PREFS_NAME = "void_search_history"
        private const val MAX_HISTORY_ITEMS = 8
        private const val MIN_QUERY_LENGTH = 2
    }
}
