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
import com.example.domain.model.Message
import com.example.domain.model.PublicProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class ChatUiState(
    val conversation: Conversation? = null,
    val otherUser: PublicProfile? = null,
    val messages: List<Message> = emptyList(),
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val isLoadingOlder: Boolean = false,
    val hasOlderMessages: Boolean = true,
    val errorMessage: String? = null
)

class ChatViewModel(
    private val conversationId: String,
    private val otherUserId: String? = null,
    private val conversationRepository: ConversationRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    val currentUserId: String?
        get() = (authRepository.authState.value as? AuthState.Authenticated)?.user?.uid

    init {
        loadConversationAndMessages()
    }

    private fun loadConversationAndMessages() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            // If otherUserId was passed, ensure conversation exists
            if (otherUserId != null) {
                val initResult = conversationRepository.getOrCreateConversation(otherUserId)
                initResult.onSuccess { conv ->
                    val otherProfile = conv.getOtherParticipantProfile(currentUserId)
                    _uiState.value = _uiState.value.copy(
                        conversation = conv,
                        otherUser = otherProfile
                    )
                }
            } else {
                val convResult = conversationRepository.getConversation(conversationId)
                convResult.onSuccess { conv ->
                    val otherProfile = conv.getOtherParticipantProfile(currentUserId)
                    _uiState.value = _uiState.value.copy(
                        conversation = conv,
                        otherUser = otherProfile
                    )
                }
            }

            // Real-time messages listener
            conversationRepository.observeMessages(conversationId, limit = 50)
                .catch { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Failed to load messages."
                    )
                }
                .collect { messagesList ->
                    _uiState.value = _uiState.value.copy(
                        messages = messagesList,
                        isLoading = false,
                        hasOlderMessages = messagesList.size >= 50
                    )
                }
        }
    }

    fun sendMessage(content: String, onSuccess: () -> Unit) {
        if (_uiState.value.isSending) return
        if (content.trim().isBlank()) return

        _uiState.value = _uiState.value.copy(isSending = true, errorMessage = null)

        viewModelScope.launch {
            try {
                val result = conversationRepository.sendMessage(conversationId, content)
                result.onSuccess {
                    _uiState.value = _uiState.value.copy(isSending = false)
                    onSuccess()
                }.onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isSending = false,
                        errorMessage = error.message ?: "Failed to send message."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSending = false,
                    errorMessage = e.message ?: "An unexpected error occurred."
                )
            }
        }
    }

    fun loadOlderMessages() {
        val oldest = _uiState.value.messages.firstOrNull() ?: return
        if (_uiState.value.isLoadingOlder || !_uiState.value.hasOlderMessages) return

        _uiState.value = _uiState.value.copy(isLoadingOlder = true)

        viewModelScope.launch {
            try {
                val result = conversationRepository.loadOlderMessages(
                    conversationId = conversationId,
                    beforeCreatedAt = oldest.createdAt,
                    limit = 50
                )
                result.onSuccess { olderList ->
                    val currentList = _uiState.value.messages
                    _uiState.value = _uiState.value.copy(
                        messages = olderList + currentList,
                        isLoadingOlder = false,
                        hasOlderMessages = olderList.size >= 50
                    )
                }.onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoadingOlder = false,
                        errorMessage = error.message ?: "Failed to load older messages."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingOlder = false,
                    errorMessage = e.message ?: "An unexpected error occurred."
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}

class ChatViewModelFactory(
    private val conversationId: String,
    private val otherUserId: String? = null,
    private val conversationRepository: ConversationRepository = ConversationRepositoryProvider.instance,
    private val authRepository: AuthRepository = AuthRepositoryProvider.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
            return ChatViewModel(conversationId, otherUserId, conversationRepository, authRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
