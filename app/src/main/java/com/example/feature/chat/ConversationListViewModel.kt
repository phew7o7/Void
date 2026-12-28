package com.example.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.util.AuthRepositoryProvider
import com.example.core.util.ConversationRepositoryProvider
import com.example.data.repository.AuthRepository
import com.example.data.repository.ConversationRepository
import com.example.domain.model.AuthState
import com.example.domain.model.Conversation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class ConversationListUiState(
    val conversations: List<Conversation> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class ConversationListViewModel(
    private val conversationRepository: ConversationRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConversationListUiState())
    val uiState: StateFlow<ConversationListUiState> = _uiState.asStateFlow()

    val currentUserId: String?
        get() = (authRepository.authState.value as? AuthState.Authenticated)?.user?.uid

    init {
        observeConversations()
    }

    fun observeConversations() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            conversationRepository.observeConversations()
                .catch { error ->
                    android.util.Log.e("ConversationListVM", "Error in observeConversations: ${error.message}", error)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Failed to load conversations."
                    )
                }
                .collect { list ->
                    _uiState.value = _uiState.value.copy(
                        conversations = list,
                        isLoading = false,
                        errorMessage = null
                    )
                }
        }
    }

    fun retry() {
        observeConversations()
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}

class ConversationListViewModelFactory(
    private val conversationRepository: ConversationRepository = ConversationRepositoryProvider.instance,
    private val authRepository: AuthRepository = AuthRepositoryProvider.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ConversationListViewModel::class.java)) {
            return ConversationListViewModel(conversationRepository, authRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
