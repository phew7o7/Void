package com.example.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.AuthState
import com.example.feature.auth.AuthScreen
import com.example.feature.auth.AuthViewModel
import com.example.feature.auth.AuthViewModelFactory
import com.example.feature.auth.ProfileSetupScreen
import com.example.feature.main.MainScreen
import com.example.feature.profile.ProfileScreen
import com.example.feature.profile.ProfileViewModel
import com.example.feature.profile.ProfileViewModelFactory

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    deepLinkDestination: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
    authViewModel: AuthViewModel = viewModel(factory = AuthViewModelFactory()),
    profileViewModel: ProfileViewModel = viewModel(factory = ProfileViewModelFactory())
) {
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val profileUiState by profileViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        when (val state = authState) {
            is AuthState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.testTag("app_loading")
                )
            }
            is AuthState.Unauthenticated -> {
                AuthScreen(
                    uiState = uiState,
                    onSignInWithGoogle = { authViewModel.signInWithGoogle(context) },
                    onSignInAsGuest = { authViewModel.signInAsGuest() },
                    onClearError = { authViewModel.clearError() }
                )
            }
            is AuthState.AuthenticatedNeedsProfile -> {
                ProfileSetupScreen(
                    uiState = uiState,
                    onSubmitDisplayName = { name -> authViewModel.createProfile(name) },
                    onClearError = { authViewModel.clearError() }
                )
            }
            is AuthState.Authenticated -> {
                MainScreen(
                    user = state.user,
                    deepLinkDestination = deepLinkDestination,
                    onDeepLinkConsumed = onDeepLinkConsumed,
                    onSignOut = { authViewModel.signOut() }
                )
            }
        }
    }
}
