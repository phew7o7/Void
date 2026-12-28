package com.example.feature.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.util.NotificationRepositoryProvider
import com.example.data.repository.NotificationRepository
import com.example.domain.model.Notification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class NotificationUiState(
    val notifications: List<Notification> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingOlder: Boolean = false,
    val unreadCount: Int = 0,
    val hasMore: Boolean = false,
    val errorMessage: String? = null
)

class NotificationViewModel(
    private val notificationRepository: NotificationRepository = NotificationRepositoryProvider.instance
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationUiState())
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    init {
        observeNotifications()
        observeUnreadCount()
    }

    fun observeNotifications() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            notificationRepository.observeNotifications(limit = 30)
                .catch { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Failed to load notifications."
                    )
                }
                .collect { list ->
                    _uiState.value = _uiState.value.copy(
                        notifications = list,
                        isLoading = false,
                        hasMore = list.size >= 30,
                        errorMessage = null
                    )
                }
        }
    }

    private fun observeUnreadCount() {
        viewModelScope.launch {
            notificationRepository.observeUnreadCount()
                .collect { count ->
                    _uiState.value = _uiState.value.copy(unreadCount = count)
                }
        }
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            notificationRepository.markAsRead(notificationId)
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            notificationRepository.markAllAsRead()
        }
    }

    fun loadOlderNotifications() {
        val oldest = _uiState.value.notifications.lastOrNull() ?: return
        if (_uiState.value.isLoadingOlder || !_uiState.value.hasMore) return

        _uiState.value = _uiState.value.copy(isLoadingOlder = true)

        viewModelScope.launch {
            val result = notificationRepository.loadOlderNotifications(
                beforeCreatedAt = oldest.createdAt,
                limit = 30
            )
            result.onSuccess { older ->
                _uiState.value = _uiState.value.copy(
                    notifications = _uiState.value.notifications + older,
                    isLoadingOlder = false,
                    hasMore = older.size >= 30
                )
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isLoadingOlder = false,
                    errorMessage = error.message
                )
            }
        }
    }
}

class NotificationViewModelFactory(
    private val notificationRepository: NotificationRepository = NotificationRepositoryProvider.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NotificationViewModel::class.java)) {
            return NotificationViewModel(notificationRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
