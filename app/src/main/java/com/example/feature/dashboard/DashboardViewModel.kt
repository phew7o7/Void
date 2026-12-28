package com.example.feature.dashboard

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.util.ConversationRepositoryProvider
import com.example.data.repository.ConversationRepository
import com.example.domain.model.Conversation
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityMembershipStatus
import com.example.feature.community.repository.CommunityRepository
import com.example.feature.community.repository.LocalCommunityRepository
import com.example.feature.dashboard.model.DashboardLayout
import com.example.feature.dashboard.model.DashboardWidgetConfig
import com.example.feature.dashboard.model.DashboardWidgetDefinition
import com.example.feature.dashboard.model.DashboardWidgetInstance
import com.example.feature.dashboard.model.DashboardWidgetRegistry
import com.example.feature.dashboard.model.DashboardWidgetSize
import com.example.feature.dashboard.model.DashboardWidgetType
import com.example.feature.dashboard.repository.DashboardLayoutRepository
import com.example.feature.dashboard.repository.LocalDashboardLayoutRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class DashboardUiState(
    val savedLayout: DashboardLayout = DashboardLayout.defaultLayout(),
    val draftLayout: DashboardLayout? = null,
    val isLoadingLayout: Boolean = true,
    val isEditing: Boolean = false,
    val showAddWidgetSheet: Boolean = false,
    val configuringWidgetId: String? = null,
    val showRestoreDefaultConfirmation: Boolean = false,
    val joinedCommunities: List<Community> = emptyList(),
    val suggestedCommunities: List<Community> = emptyList(),
    val recentConversations: List<Conversation> = emptyList(),
    val statusMessage: String? = null
) {
    val activeLayout: DashboardLayout
        get() = if (isEditing && draftLayout != null) draftLayout else savedLayout

    val hasUnsavedChanges: Boolean
        get() = isEditing && draftLayout != null && draftLayout.normalized() != savedLayout.normalized()

    fun availableWidgetDefinitionsToAdd(): List<DashboardWidgetDefinition> {
        val currentWidgets = activeLayout.widgets
        return DashboardWidgetRegistry.definitions.filter { def ->
            currentWidgets.count { it.type == def.type } < def.maxInstances
        }
    }

    fun placedWidgetDefinitions(): List<DashboardWidgetDefinition> {
        val currentWidgets = activeLayout.widgets
        return DashboardWidgetRegistry.definitions.filter { def ->
            currentWidgets.count { it.type == def.type } >= def.maxInstances
        }
    }
}

class DashboardViewModel(
    private val userId: String,
    private val layoutRepository: DashboardLayoutRepository,
    private val communityRepository: CommunityRepository = LocalCommunityRepository.instance,
    private val conversationRepository: ConversationRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        observeLayout()
        observeCommunities()
        observeConversations()
    }

    private fun observeLayout() {
        viewModelScope.launch {
            layoutRepository.observeLayout(userId)
                .catch {
                    _uiState.value = _uiState.value.copy(isLoadingLayout = false)
                }
                .collect { layout ->
                    _uiState.value = _uiState.value.copy(
                        savedLayout = layout.normalized(),
                        isLoadingLayout = false
                    )
                }
        }
    }

    private fun observeCommunities() {
        viewModelScope.launch {
            communityRepository.getCommunities()
                .catch { /* keep empty list gracefully */ }
                .collect { all ->
                    val joined = all.filter {
                        it.isMember || it.membershipStatus == CommunityMembershipStatus.JOINED
                    }
                    val suggested = all.filterNot {
                        it.isMember || it.membershipStatus == CommunityMembershipStatus.JOINED
                    }
                    _uiState.value = _uiState.value.copy(
                        joinedCommunities = joined,
                        suggestedCommunities = suggested
                    )
                }
        }
    }

    private fun observeConversations() {
        val repo = conversationRepository ?: return
        viewModelScope.launch {
            repo.observeConversations()
                .catch { /* keep empty list gracefully when unauthenticated */ }
                .collect { conversations ->
                    _uiState.value = _uiState.value.copy(
                        recentConversations = conversations.sortedByDescending { it.lastMessageAt ?: it.createdAt }
                    )
                }
        }
    }

    fun enterEditMode() {
        val current = _uiState.value
        if (current.isEditing) return
        _uiState.value = current.copy(
            isEditing = true,
            draftLayout = current.savedLayout.normalized(),
            showAddWidgetSheet = false,
            configuringWidgetId = null,
            showRestoreDefaultConfirmation = false,
            statusMessage = null
        )
    }

    fun cancelEditing() {
        val hadChanges = _uiState.value.hasUnsavedChanges
        _uiState.value = _uiState.value.copy(
            isEditing = false,
            draftLayout = null,
            showAddWidgetSheet = false,
            configuringWidgetId = null,
            showRestoreDefaultConfirmation = false,
            statusMessage = if (hadChanges) "Unsaved layout changes discarded." else null
        )
    }

    fun saveEditing() {
        val current = _uiState.value
        val draft = current.draftLayout?.normalized() ?: current.savedLayout
        viewModelScope.launch {
            layoutRepository.saveLayout(userId, draft)
            _uiState.value = _uiState.value.copy(
                savedLayout = draft,
                isEditing = false,
                draftLayout = null,
                showAddWidgetSheet = false,
                configuringWidgetId = null,
                showRestoreDefaultConfirmation = false,
                statusMessage = "Dashboard layout saved."
            )
        }
    }

    fun showAddWidgetSheet(show: Boolean) {
        _uiState.value = _uiState.value.copy(showAddWidgetSheet = show)
    }

    fun openWidgetConfig(instanceId: String?) {
        _uiState.value = _uiState.value.copy(configuringWidgetId = instanceId)
    }

    fun promptRestoreDefault(show: Boolean) {
        _uiState.value = _uiState.value.copy(showRestoreDefaultConfirmation = show)
    }

    fun restoreDefaultLayout() {
        val defaultLayout = DashboardLayout.defaultLayout()
        viewModelScope.launch {
            if (_uiState.value.isEditing) {
                _uiState.value = _uiState.value.copy(
                    draftLayout = defaultLayout,
                    showRestoreDefaultConfirmation = false,
                    configuringWidgetId = null,
                    statusMessage = "Default layout staged. Save to apply."
                )
            } else {
                layoutRepository.resetToDefault(userId)
                _uiState.value = _uiState.value.copy(
                    savedLayout = defaultLayout,
                    showRestoreDefaultConfirmation = false,
                    statusMessage = "Dashboard restored to default layout."
                )
            }
        }
    }

    fun addWidget(type: DashboardWidgetType) {
        val current = _uiState.value
        val draft = current.draftLayout ?: current.savedLayout
        val def = DashboardWidgetRegistry.definitionFor(type)
        val existingCount = draft.widgets.count { it.type == type }
        if (existingCount >= def.maxInstances) return

        val newInstance = DashboardWidgetInstance(
            instanceId = "widget_${type.name.lowercase()}_${System.currentTimeMillis()}",
            type = type,
            order = draft.widgets.size,
            isVisible = true,
            size = def.defaultSize,
            config = DashboardWidgetConfig(
                itemLimit = def.defaultItemLimit,
                showSecondaryMetadata = true
            )
        )
        val updated = draft.copy(widgets = draft.widgets + newInstance).normalized()
        _uiState.value = current.copy(
            isEditing = true,
            draftLayout = updated,
            showAddWidgetSheet = false,
            statusMessage = "Added ${def.title}."
        )
    }

    fun removeWidget(instanceId: String) {
        val target = _uiState.value.activeLayout.widgets.firstOrNull { it.instanceId == instanceId }
        val title = target?.let { DashboardWidgetRegistry.definitionFor(it.type).title } ?: "widget"
        updateDraft { layout ->
            val filtered = layout.widgets.filterNot { it.instanceId == instanceId }
            layout.copy(widgets = filtered).normalized()
        }
        _uiState.value = _uiState.value.copy(statusMessage = "Removed $title.")
    }

    fun toggleWidgetVisibility(instanceId: String) {
        updateDraft { layout ->
            val updated = layout.widgets.map { widget ->
                if (widget.instanceId == instanceId) {
                    widget.copy(isVisible = !widget.isVisible)
                } else widget
            }
            layout.copy(widgets = updated).normalized()
        }
    }

    fun moveWidgetUp(instanceId: String) {
        updateDraft { layout ->
            val list = layout.normalized().widgets.toMutableList()
            val idx = list.indexOfFirst { it.instanceId == instanceId }
            if (idx > 0) {
                val item = list.removeAt(idx)
                list.add(idx - 1, item)
            }
            layout.copy(widgets = list.mapIndexed { index, w -> w.copy(order = index) })
        }
    }

    fun moveWidgetDown(instanceId: String) {
        updateDraft { layout ->
            val list = layout.normalized().widgets.toMutableList()
            val idx = list.indexOfFirst { it.instanceId == instanceId }
            if (idx != -1 && idx < list.lastIndex) {
                val item = list.removeAt(idx)
                list.add(idx + 1, item)
            }
            layout.copy(widgets = list.mapIndexed { index, w -> w.copy(order = index) })
        }
    }

    fun resizeWidget(instanceId: String, newSize: DashboardWidgetSize) {
        updateDraft { layout ->
            val updated = layout.widgets.map { widget ->
                if (widget.instanceId == instanceId) {
                    val def = DashboardWidgetRegistry.definitionFor(widget.type)
                    if (def.supportedSizes.contains(newSize)) widget.copy(size = newSize) else widget
                } else widget
            }
            layout.copy(widgets = updated)
        }
    }

    fun updateWidgetConfig(instanceId: String, config: DashboardWidgetConfig) {
        updateDraft { layout ->
            val updated = layout.widgets.map { widget ->
                if (widget.instanceId == instanceId) {
                    val def = DashboardWidgetRegistry.definitionFor(widget.type)
                    widget.copy(
                        config = config.copy(
                            itemLimit = config.itemLimit.coerceIn(def.minItemLimit, def.maxItemLimit)
                        )
                    )
                } else widget
            }
            layout.copy(widgets = updated)
        }
    }

    fun updateWidgetSizeAndConfig(
        instanceId: String,
        newSize: DashboardWidgetSize,
        config: DashboardWidgetConfig
    ) {
        updateDraft { layout ->
            val updated = layout.widgets.map { widget ->
                if (widget.instanceId == instanceId) {
                    val def = DashboardWidgetRegistry.definitionFor(widget.type)
                    val validSize = if (def.supportedSizes.contains(newSize)) newSize else widget.size
                    widget.copy(
                        size = validSize,
                        config = config.copy(
                            itemLimit = config.itemLimit.coerceIn(def.minItemLimit, def.maxItemLimit)
                        )
                    )
                } else widget
            }
            layout.copy(widgets = updated)
        }
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    private inline fun updateDraft(transform: (DashboardLayout) -> DashboardLayout) {
        val current = _uiState.value
        val base = current.draftLayout ?: current.savedLayout
        _uiState.value = current.copy(
            isEditing = true,
            draftLayout = transform(base)
        )
    }
}

class DashboardViewModelFactory(
    private val userId: String,
    private val context: Context,
    private val communityRepository: CommunityRepository = LocalCommunityRepository.instance,
    private val conversationRepository: ConversationRepository? = ConversationRepositoryProvider.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            return DashboardViewModel(
                userId = userId,
                layoutRepository = LocalDashboardLayoutRepository(context),
                communityRepository = communityRepository,
                conversationRepository = conversationRepository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
