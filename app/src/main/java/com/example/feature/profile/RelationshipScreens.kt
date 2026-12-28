package com.example.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.PublicProfile

@Composable
fun FollowersScreen(
    userId: String,
    onNavigateBack: () -> Unit,
    onUserClick: (PublicProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: RelationshipListViewModel = viewModel(
        key = "followers_$userId",
        factory = RelationshipListViewModelFactory(targetUserId = userId, relationshipType = RelationshipType.FOLLOWERS)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    RelationshipListScreen(
        title = "Followers",
        emptyMessage = "No followers yet.",
        uiState = uiState,
        currentUserId = viewModel.currentUserId,
        onNavigateBack = onNavigateBack,
        onUserClick = onUserClick,
        onToggleFollow = { user -> viewModel.toggleFollow(user) },
        onLoadMore = { viewModel.loadNextPage() },
        onRetry = { viewModel.loadInitial() },
        modifier = modifier
    )
}

@Composable
fun FollowingScreen(
    userId: String,
    onNavigateBack: () -> Unit,
    onUserClick: (PublicProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: RelationshipListViewModel = viewModel(
        key = "following_$userId",
        factory = RelationshipListViewModelFactory(targetUserId = userId, relationshipType = RelationshipType.FOLLOWING)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    RelationshipListScreen(
        title = "Following",
        emptyMessage = "Not following anyone yet.",
        uiState = uiState,
        currentUserId = viewModel.currentUserId,
        onNavigateBack = onNavigateBack,
        onUserClick = onUserClick,
        onToggleFollow = { user -> viewModel.toggleFollow(user) },
        onLoadMore = { viewModel.loadNextPage() },
        onRetry = { viewModel.loadInitial() },
        modifier = modifier
    )
}
