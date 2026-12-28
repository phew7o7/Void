package com.example.feature.profile

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.util.AuthRepositoryProvider
import com.example.core.util.PostRepositoryProvider
import com.example.core.util.ProfileRepositoryProvider
import com.example.core.util.SocialRepositoryProvider
import com.example.data.repository.AuthRepository
import com.example.data.repository.PostRepository
import com.example.data.repository.ProfileRepository
import com.example.data.repository.SocialRepository
import com.example.domain.model.AuthState
import com.example.domain.model.Post
import com.example.domain.model.ProfileValidator
import com.example.domain.model.User
import com.example.feature.character.model.CharacterConfiguration
import com.example.feature.character.repository.CharacterRepository
import com.example.feature.character.repository.LocalCharacterRepository
import com.example.feature.profile.components.AvatarShape
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: User? = null,
    val isLoading: Boolean = false,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    val userPosts: List<Post> = emptyList(),
    val avatarShape: AvatarShape = AvatarShape.CIRCLE,
    val bio: String = "Wandering through the digital expanse. Attuned to VOID.",
    val characterConfig: CharacterConfiguration = CharacterConfiguration.default(),
    val feedbackMessage: String? = null,
    val inFlightLikePostIds: Set<String> = emptySet()
)

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository,
    private val socialRepository: SocialRepository? = null,
    private val postRepository: PostRepository? = null,
    private val characterRepository: CharacterRepository = LocalCharacterRepository.instance
) : ViewModel() {

    companion object {
        private const val DEBUG_TAG = "VOID_PROFILE_DEBUG"
    }

    private val initialUser: User? = (authRepository.authState.value as? AuthState.Authenticated)?.user

    private val _uiState = MutableStateFlow(ProfileUiState(user = initialUser))
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.authState.collect { authState ->
                if (authState is AuthState.Authenticated) {
                    Log.d(DEBUG_TAG, "AuthState changed -> Authenticated user: '${authState.user.displayName}'")
                    _uiState.value = _uiState.value.copy(
                        user = authState.user,
                        isLoading = false
                    )
                    loadUserMetrics(authState.user.uid)
                }
            }
        }
        initialUser?.let { loadUserMetrics(it.uid) }
    }

    private fun loadUserMetrics(uid: String) {
        val social = socialRepository ?: try { SocialRepositoryProvider.instance } catch (_: Exception) { null }
        val post = postRepository ?: try { PostRepositoryProvider.instance } catch (_: Exception) { null }

        viewModelScope.launch {
            characterRepository.getCharacter(uid).collect { config ->
                _uiState.value = _uiState.value.copy(characterConfig = config)
            }
        }

        if (social == null && post == null) return

        viewModelScope.launch {
            try {
                social?.getPublicProfile(uid, uid)?.onSuccess { publicProfile ->
                    _uiState.value = _uiState.value.copy(
                        followersCount = publicProfile.followersCount,
                        followingCount = publicProfile.followingCount
                    )
                }

                post?.getPosts(uid)?.collect { postResult ->
                    postResult.onSuccess { posts ->
                        val myPosts = posts.filter { it.authorId == uid }
                        _uiState.value = _uiState.value.copy(
                            userPosts = myPosts,
                            postsCount = myPosts.size.toLong()
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w(DEBUG_TAG, "Failed to load user metrics: ${e.message}")
            }
        }
    }

    fun setAvatarShape(shape: AvatarShape) {
        _uiState.value = _uiState.value.copy(avatarShape = shape)
    }

    fun updateBio(newBio: String) {
        _uiState.value = _uiState.value.copy(bio = newBio.take(160))
    }

    fun startEditing() {
        Log.d(DEBUG_TAG, "startEditing() called")
        _uiState.value = _uiState.value.copy(
            isEditing = true,
            errorMessage = null,
            successMessage = null
        )
    }

    fun cancelEditing() {
        Log.d(DEBUG_TAG, "cancelEditing() called")
        _uiState.value = _uiState.value.copy(
            isEditing = false,
            errorMessage = null
        )
    }

    fun updateDisplayName(newDisplayName: String) {
        Log.d(DEBUG_TAG, "Save button pressed with input name: '$newDisplayName'")
        val currentUser = _uiState.value.user ?: run {
            Log.e(DEBUG_TAG, "updateDisplayName failed: currentUser in uiState is null")
            return
        }

        Log.d(DEBUG_TAG, "Current display name in ViewModel: '${currentUser.displayName}'")

        val validationResult = ProfileValidator.validateDisplayName(newDisplayName)
        if (validationResult.isFailure) {
            val errorMsg = validationResult.exceptionOrNull()?.message ?: "Invalid display name."
            Log.w(DEBUG_TAG, "Validation failed: $errorMsg")
            _uiState.value = _uiState.value.copy(
                errorMessage = errorMsg
            )
            return
        }

        val validatedName = validationResult.getOrThrow()
        Log.d(DEBUG_TAG, "Validation succeeded for name: '$validatedName'")

        viewModelScope.launch {
            Log.d(DEBUG_TAG, "Setting isSaving = true")
            _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null, successMessage = null)
            try {
                Log.d(DEBUG_TAG, "Calling profileRepository.updateDisplayName()")
                val result = profileRepository.updateDisplayName(currentUser.uid, validatedName)
                result.onSuccess { updatedUser ->
                    Log.d(DEBUG_TAG, "updateDisplayName SUCCESS -> new name is '${updatedUser.displayName}'")
                    _uiState.value = _uiState.value.copy(
                        user = updatedUser,
                        isEditing = false,
                        isSaving = false,
                        successMessage = "Display name updated successfully."
                    )
                }.onFailure { exception ->
                    Log.w(DEBUG_TAG, "updateDisplayName FAILURE -> ${exception.message}", exception)
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        errorMessage = exception.message ?: "Failed to update display name."
                    )
                }
            } catch (e: Exception) {
                Log.w(DEBUG_TAG, "Exception during save coroutine: ${e.message}", e)
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    errorMessage = e.message ?: "Failed to update display name."
                )
            } finally {
                _uiState.value = _uiState.value.copy(isSaving = false)
                Log.d(DEBUG_TAG, "Finally block completed: isSaving = false forced")
            }
        }
    }

    fun toggleLikePost(post: Post) {
        val currentUser = _uiState.value.user ?: return
        if (_uiState.value.inFlightLikePostIds.contains(post.id)) return

        val repo = postRepository ?: try { PostRepositoryProvider.instance } catch (_: Exception) { null } ?: return
        val wasLiked = post.isLiked
        val targetLiked = !wasLiked
        val targetCount = if (targetLiked) post.likesCount + 1 else (post.likesCount - 1).coerceAtLeast(0L)

        _uiState.value = _uiState.value.copy(
            inFlightLikePostIds = _uiState.value.inFlightLikePostIds + post.id,
            userPosts = _uiState.value.userPosts.map { existing ->
                if (existing.id == post.id) existing.copy(isLiked = targetLiked, likesCount = targetCount) else existing
            }
        )

        viewModelScope.launch {
            val result = if (targetLiked) {
                repo.likePost(post.id, currentUser.uid)
            } else {
                repo.unlikePost(post.id, currentUser.uid)
            }
            if (result.isFailure) {
                _uiState.value = _uiState.value.copy(
                    inFlightLikePostIds = _uiState.value.inFlightLikePostIds - post.id,
                    userPosts = _uiState.value.userPosts.map { existing ->
                        if (existing.id == post.id) existing.copy(isLiked = wasLiked, likesCount = post.likesCount) else existing
                    },
                    feedbackMessage = result.exceptionOrNull()?.message ?: "Failed to update reaction. Please try again."
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    inFlightLikePostIds = _uiState.value.inFlightLikePostIds - post.id
                )
            }
        }
    }

    fun showFeedback(message: String) {
        _uiState.value = _uiState.value.copy(feedbackMessage = message)
    }

    fun clearFeedback() {
        _uiState.value = _uiState.value.copy(feedbackMessage = null)
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(
            errorMessage = null,
            successMessage = null,
            feedbackMessage = null
        )
    }
}

class ProfileViewModelFactory(
    private val profileRepository: ProfileRepository = ProfileRepositoryProvider.instance,
    private val authRepository: AuthRepository = AuthRepositoryProvider.instance,
    private val socialRepository: SocialRepository = SocialRepositoryProvider.instance,
    private val postRepository: PostRepository = PostRepositoryProvider.instance,
    private val characterRepository: CharacterRepository = LocalCharacterRepository.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
            return ProfileViewModel(profileRepository, authRepository, socialRepository, postRepository, characterRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
