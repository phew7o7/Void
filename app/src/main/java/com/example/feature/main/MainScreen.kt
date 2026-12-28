package com.example.feature.main

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.example.core.ui.media.LocalVoidVideoCoordinator
import com.example.core.ui.media.VoidVideoPlaybackCoordinator
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidModule
import com.example.core.ui.navigation.VoidFloatingNavIsland
import com.example.core.ui.navigation.rememberFloatingNavScrollState
import com.example.core.util.AndroidMediaMetadataExtractor
import com.example.core.util.FcmTokenRepositoryProvider
import com.example.core.util.MediaUploadRepositoryProvider
import com.example.data.settings.ModulePreferences
import com.example.domain.model.ConversationValidator
import com.example.domain.model.NotificationType
import com.example.domain.model.User
import com.example.feature.character.editor.CharacterEditorScreen
import com.example.feature.character.editor.CharacterEditorViewModel
import com.example.feature.character.editor.CharacterEditorViewModelFactory
import com.example.feature.community.CommunityDetailScreen
import com.example.feature.community.CommunityDetailViewModel
import com.example.feature.community.CommunityDetailViewModelFactory
import com.example.feature.community.CommunityHubScreen
import com.example.feature.community.CommunityHubViewModel
import com.example.feature.community.CommunityHubViewModelFactory
import com.example.feature.customization.CustomizationStudioViewModel
import com.example.feature.customization.CustomizationStudioViewModelFactory
import com.example.feature.customization.ui.CustomizationStudioScreen
import com.example.feature.customization.ThemeCreatorViewModel
import com.example.feature.customization.ThemeCreatorViewModelFactory
import com.example.feature.customization.ui.ThemeCreatorScreen
import com.example.feature.chat.ChatScreen
import com.example.feature.chat.ChatViewModel
import com.example.feature.chat.ChatViewModelFactory
import com.example.feature.chat.ConversationListScreen
import com.example.feature.chat.ConversationListViewModel
import com.example.feature.chat.ConversationListViewModelFactory
import com.example.feature.dashboard.DashboardScreen
import com.example.feature.feed.CommentsScreen
import com.example.feature.feed.CommentsViewModel
import com.example.feature.feed.CommentsViewModelFactory
import com.example.feature.feed.CreatePostScreen
import com.example.feature.feed.CreatePostViewModel
import com.example.feature.feed.CreatePostViewModelFactory
import com.example.feature.feed.FeedScreen
import com.example.feature.feed.FeedViewModel
import com.example.feature.feed.FeedViewModelFactory
import com.example.feature.notifications.NotificationViewModel
import com.example.feature.notifications.NotificationViewModelFactory
import com.example.feature.profile.FollowersScreen
import com.example.feature.profile.FollowingScreen
import com.example.feature.profile.ProfileScreen
import com.example.feature.profile.ProfileViewModel
import com.example.feature.profile.ProfileViewModelFactory
import com.example.feature.profile.PublicProfileScreen
import com.example.feature.profile.PublicProfileViewModel
import com.example.feature.profile.PublicProfileViewModelFactory
import com.example.feature.search.SearchScreen
import com.example.feature.search.SearchViewModel
import com.example.feature.search.SearchViewModelFactory
import com.example.feature.settings.SettingsScreen
import com.example.feature.settings.SettingsViewModel
import com.example.feature.settings.SettingsViewModelFactory
import com.example.feature.world.ComingSoonModuleDialog
import com.example.feature.world.WorldScreen

sealed class BottomNavItem(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Feed : BottomNavItem("feed", "Feed", Icons.Default.Home)
    object Search : BottomNavItem("search", "Search", Icons.Default.Search)
    object Notifications : BottomNavItem("notifications", "Notifications", Icons.Default.Notifications)
    object Profile : BottomNavItem("profile", "Profile", Icons.Default.Person)
}

@Composable
fun MainScreen(
    user: User,
    onSignOut: () -> Unit,
    deepLinkDestination: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val feedViewModel: FeedViewModel = viewModel(factory = FeedViewModelFactory())
    val feedUiState by feedViewModel.uiState.collectAsStateWithLifecycle()
    val notificationViewModel: NotificationViewModel = viewModel(factory = NotificationViewModelFactory())
    val notificationUiState by notificationViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val modulePreferences = remember { ModulePreferences(context) }
    val modulePreferencesState by modulePreferences.state.collectAsStateWithLifecycle()
    var selectedComingSoonModule by remember { mutableStateOf<VoidModule?>(null) }
    val videoCoordinator = remember { VoidVideoPlaybackCoordinator() }

    // Register / update FCM token for the authenticated user
    LaunchedEffect(user.uid) {
        FcmTokenRepositoryProvider.instance.fetchAndSyncCurrentToken(user.uid)
    }

    // Request notification permission on Android 13+ (Tiramisu) non-blockingly
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
            onResult = { isGranted ->
                Log.d("MainScreen", "POST_NOTIFICATIONS granted: $isGranted")
            }
        )
        LaunchedEffect(Unit) {
            val isGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!isGranted) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Navigate to deep link if launched via notification tap
    LaunchedEffect(deepLinkDestination) {
        if (!deepLinkDestination.isNullOrBlank()) {
            try {
                navController.navigate(deepLinkDestination) {
                    launchSingleTop = true
                }
            } catch (e: Exception) {
                Log.w("MainScreen", "Failed to navigate to deep link $deepLinkDestination: ${e.message}")
            }
            onDeepLinkConsumed()
        }
    }

    val topLevelRoutes = remember {
        setOf("feed", "search", "notifications", "profile", "world", "dashboard")
    }
    val navigateFromHub: (String) -> Unit = remember(navController) {
        { route ->
            if (route in topLevelRoutes) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            } else {
                navController.navigate(route) {
                    launchSingleTop = true
                }
            }
        }
    }

    val items = listOf(
        BottomNavItem.Feed,
        BottomNavItem.Search,
        BottomNavItem.Notifications,
        BottomNavItem.Profile
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    val showBottomBar = items.any { it.route == currentRoute } || currentRoute == "world" || currentRoute == "dashboard" || currentDestination == null
    val scrollState = rememberFloatingNavScrollState()

    // Always restore navigation visibility and release inline video when switching destinations
    LaunchedEffect(currentRoute) {
        scrollState.show()
        videoCoordinator.releaseAll()
    }

    DisposableEffect(videoCoordinator) {
        onDispose {
            videoCoordinator.releaseAll()
        }
    }

    CompositionLocalProvider(LocalVoidVideoCoordinator provides videoCoordinator) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .then(
                    if (showBottomBar) Modifier.nestedScroll(scrollState) else Modifier
                )
        ) {
        NavHost(
            navController = navController,
            startDestination = modulePreferencesState.primaryEntryPoint.route,
            modifier = Modifier.fillMaxSize()
        ) {
            composable("world") {
                WorldScreen(
                    modulePreferencesState = modulePreferencesState,
                    onNavigateToRoute = navigateFromHub,
                    onTogglePinModule = { moduleId ->
                        modulePreferences.togglePinModule(moduleId)
                    },
                    userId = user.uid,
                    recentPosts = feedUiState.posts,
                    onRecordModuleOpened = { moduleId ->
                        modulePreferences.recordModuleOpened(moduleId)
                    },
                    onToggleInterest = { interest ->
                        modulePreferences.toggleInterest(interest)
                    },
                    onTogglePersonalizeDiscovery = { enabled ->
                        modulePreferences.setPersonalizeDiscovery(enabled)
                    }
                )
            }
            composable("dashboard") {
                DashboardScreen(
                    user = user,
                    latestPost = feedUiState.posts.firstOrNull(),
                    unreadNotificationsCount = notificationUiState.unreadCount,
                    modulePreferencesState = modulePreferencesState,
                    onNavigateToRoute = navigateFromHub,
                    onTogglePinModule = { moduleId ->
                        modulePreferences.togglePinModule(moduleId)
                    },
                    onSelectPrimaryEntryPoint = { entryPoint ->
                        modulePreferences.primaryEntryPoint = entryPoint
                    },
                    recentPosts = feedUiState.posts,
                    recentNotifications = notificationUiState.notifications,
                    onRecordModuleOpened = { moduleId ->
                        modulePreferences.recordModuleOpened(moduleId)
                    }
                )
            }
            composable(BottomNavItem.Feed.route) {
                FeedScreen(
                    uiState = feedUiState,
                    onCreatePostClick = { navController.navigate("create_post") },
                    onLikeClick = { post -> feedViewModel.toggleLike(post) },
                    onCommentClick = { post -> navController.navigate("comments/${post.id}") },
                    onAuthorClick = { post ->
                        if (post.authorId.isNotBlank()) {
                            navController.navigate("profile/${post.authorId}")
                        }
                    },
                    onDeletePost = { post -> feedViewModel.hidePostFromSession(post.id) },
                    onRefresh = { feedViewModel.refresh() },
                    onStoryViewed = { story -> feedViewModel.markStoryAsViewed(story) },
                    onAddUserStory = { text -> feedViewModel.addUserStory(text) },
                    onMessagesClick = { navController.navigate("conversations") },
                    tabRailModules = modulePreferencesState.resolveTabRailModules(),
                    onModuleSelected = { module ->
                        if (module.state == ModuleState.AVAILABLE) {
                            modulePreferences.recordModuleOpened(module.id)
                            navigateFromHub(module.route)
                        } else {
                            selectedComingSoonModule = module
                        }
                    },
                    onShowFeedback = { message -> feedViewModel.showFeedback(message) },
                    onClearFeedback = { feedViewModel.clearFeedback() }
                )
            }
            composable(BottomNavItem.Search.route) {
                val searchViewModel: SearchViewModel = viewModel(
                    factory = SearchViewModelFactory(context = context)
                )

                SearchScreen(
                    viewModel = searchViewModel,
                    modulePreferencesState = modulePreferencesState,
                    recentFeedPosts = feedUiState.posts,
                    onNavigateToProfile = { uid -> navController.navigate("profile/$uid") },
                    onNavigateToPost = { postId -> navController.navigate("comments/$postId") },
                    onNavigateToCommunity = { communityId -> navController.navigate("community/$communityId") },
                    onNavigateToRoute = navigateFromHub,
                    onRecordModuleOpened = { moduleId ->
                        modulePreferences.recordModuleOpened(moduleId)
                    },
                    onTogglePinModule = { moduleId ->
                        modulePreferences.togglePinModule(moduleId)
                    },
                    onTogglePersonalizeDiscovery = { enabled ->
                        modulePreferences.setPersonalizeDiscovery(enabled)
                    }
                )
            }
            composable(BottomNavItem.Notifications.route) {
                NotificationsScreen(
                    uiState = notificationUiState,
                    onNotificationClick = { notification ->
                        notificationViewModel.markAsRead(notification.id)
                        when (notification.type) {
                            NotificationType.FOLLOW -> {
                                navController.navigate("profile/${notification.actorId}")
                            }
                            NotificationType.LIKE, NotificationType.COMMENT, NotificationType.REPLY -> {
                                notification.targetId?.let { postId ->
                                    val highlightQuery = notification.secondaryTargetId
                                        ?.takeIf { it.isNotBlank() }
                                        ?.let { "?highlightCommentId=$it" }
                                        ?: ""
                                    navController.navigate("comments/$postId$highlightQuery")
                                }
                            }
                            NotificationType.MESSAGE -> {
                                notification.targetId?.let { convId ->
                                    navController.navigate("chat/$convId")
                                }
                            }
                        }
                    },
                    onMarkAllAsRead = { notificationViewModel.markAllAsRead() },
                    onLoadOlder = { notificationViewModel.loadOlderNotifications() },
                    onRetry = { notificationViewModel.observeNotifications() }
                )
            }
            composable(BottomNavItem.Profile.route) {
                val profileViewModel: ProfileViewModel = viewModel(factory = ProfileViewModelFactory())
                val profileUiState by profileViewModel.uiState.collectAsStateWithLifecycle()
                
                ProfileScreen(
                    user = profileUiState.user ?: user,
                    uiState = profileUiState,
                    onStartEditing = { profileViewModel.startEditing() },
                    onCancelEditing = { profileViewModel.cancelEditing() },
                    onSaveDisplayName = { newName -> profileViewModel.updateDisplayName(newName) },
                    onClearMessages = { profileViewModel.clearMessages() },
                    onNavigateBack = { navController.navigate(BottomNavItem.Feed.route) {
                        popUpTo(navController.graph.findStartDestination().id)
                        launchSingleTop = true
                    } },
                    onSignOut = onSignOut,
                    onNavigateToSettings = { navController.navigate("settings") },
                    onNavigateToCharacterEditor = { navController.navigate("character_editor") },
                    onSelectAvatarShape = { shape -> profileViewModel.setAvatarShape(shape) },
                    onFollowersClick = { navController.navigate("followers/${user.uid}") },
                    onFollowingClick = { navController.navigate("following/${user.uid}") },
                    onLikePost = { post -> profileViewModel.toggleLikePost(post) },
                    onCommentPost = { post -> navController.navigate("comments/${post.id}") },
                    onShowFeedback = { msg -> profileViewModel.showFeedback(msg) },
                    onClearFeedback = { profileViewModel.clearFeedback() }
                )
            }
            composable("settings") {
                val settingsViewModel: SettingsViewModel = viewModel(
                    factory = SettingsViewModelFactory(context = context)
                )
                val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()

                SettingsScreen(
                    uiState = settingsUiState,
                    onNavigateBack = { navController.popBackStack() },
                    onTogglePushNotifications = { enabled ->
                        settingsViewModel.setPushNotificationsEnabled(enabled)
                    },
                    onSelectVisualTheme = { theme ->
                        settingsViewModel.setVisualTheme(theme)
                    },
                    onSelectAccent = { accent ->
                        settingsViewModel.setAccent(accent)
                    },
                    onSelectMotionLevel = { level ->
                        settingsViewModel.setMotionLevel(level)
                    },
                    onSelectPrimaryEntryPoint = { entryPoint ->
                        settingsViewModel.setPrimaryEntryPoint(entryPoint)
                    },
                    onSelectHorrorLevel = { level ->
                        settingsViewModel.setHorrorLevel(level)
                    },
                    onOpenCustomizationStudio = {
                        navController.navigate("customization_studio")
                    },
                    onSignOut = {
                        settingsViewModel.signOut {
                            onSignOut()
                        }
                    }
                )
            }
            composable("customization_studio") {
                val studioViewModel: CustomizationStudioViewModel = viewModel(
                    factory = CustomizationStudioViewModelFactory(context = LocalContext.current)
                )
                val studioUiState by studioViewModel.uiState.collectAsStateWithLifecycle()

                CustomizationStudioScreen(
                    state = studioUiState,
                    onNavigateBack = { navController.popBackStack() },
                    onSelectCategory = { cat -> studioViewModel.selectCategory(cat) },
                    onSelectVisualTheme = { theme -> studioViewModel.updateVisualTheme(theme) },
                    onSelectAccent = { accent -> studioViewModel.updateAccent(accent) },
                    onSelectMotionLevel = { level -> studioViewModel.updateMotionLevel(level) },
                    onSelectLayoutDensity = { density -> studioViewModel.updateLayoutDensity(density) },
                    onSelectPrimaryEntryPoint = { entryPoint -> studioViewModel.updatePrimaryEntryPoint(entryPoint) },
                    onSelectHorrorLevel = { level -> studioViewModel.updateHorrorLevel(level) },
                    onUpdateGlassOpacity = { opacity -> studioViewModel.updateGlassOpacity(opacity) },
                    onUpdateBorderIntensity = { intensity -> studioViewModel.updateBorderIntensity(intensity) },
                    onUpdateAtmosphereIntensity = { intensity -> studioViewModel.updateAtmosphereIntensity(intensity) },
                    onToggleHighContrastBorders = { enabled -> studioViewModel.toggleHighContrastBorders(enabled) },
                    onApplyChanges = { studioViewModel.applyChanges() },
                    onRevertChanges = { studioViewModel.revertChanges() },
                    onShowResetCategory = { show -> studioViewModel.showResetCategoryConfirmation(show) },
                    onShowResetAll = { show -> studioViewModel.showResetAllConfirmation(show) },
                    onConfirmResetCategory = { studioViewModel.resetCurrentCategory() },
                    onConfirmResetAll = { studioViewModel.resetAll() },
                    onCreateNewTheme = { navController.navigate("theme_creator") },
                    onEditTheme = { themeId -> navController.navigate("theme_creator?themeId=$themeId") },
                    onDuplicateTheme = { themeId -> studioViewModel.duplicateTheme(themeId) },
                    onDeleteTheme = { theme -> studioViewModel.promptDeleteTheme(theme) },
                    onActivateTheme = { themeId -> studioViewModel.activateTheme(themeId) },
                    onResetToDefaultTheme = { studioViewModel.resetToDefaultTheme() },
                    onDismissDeleteTheme = { studioViewModel.dismissDeleteTheme() },
                    onConfirmDeleteTheme = { studioViewModel.confirmDeleteTheme() },
                    onSelectPersonaPreset = { preset -> studioViewModel.applyPersonaPreset(preset) },
                    onPromptSaveSnapshot = { show -> studioViewModel.promptSaveSnapshot(show) },
                    onSaveSnapshot = { name, desc -> studioViewModel.saveSnapshot(name, desc) },
                    onPromptRestoreSnapshot = { snapshot -> studioViewModel.promptRestoreSnapshot(snapshot) },
                    onDismissRestoreSnapshot = { studioViewModel.dismissRestoreSnapshot() },
                    onConfirmRestoreSnapshot = { studioViewModel.confirmRestoreSnapshot() },
                    onDeleteSnapshot = { id -> studioViewModel.deleteSnapshot(id) }
                )
            }
            composable(
                route = "theme_creator?themeId={themeId}",
                arguments = listOf(
                    navArgument("themeId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val themeId = backStackEntry.arguments?.getString("themeId")
                val creatorViewModel: ThemeCreatorViewModel = viewModel(
                    key = "theme_creator_${themeId ?: "new"}",
                    factory = ThemeCreatorViewModelFactory(context = LocalContext.current, themeId = themeId)
                )
                val creatorUiState by creatorViewModel.uiState.collectAsStateWithLifecycle()

                ThemeCreatorScreen(
                    uiState = creatorUiState,
                    onNavigateBack = { navController.popBackStack() },
                    onUpdateName = { name -> creatorViewModel.updateName(name) },
                    onUpdateEnvironment = { env -> creatorViewModel.updateEnvironment(env) },
                    onSetActiveColorProperty = { prop -> creatorViewModel.setActiveColorProperty(prop) },
                    onUpdateBackgroundColor = { hex -> creatorViewModel.updateBackgroundColor(hex) },
                    onUpdateSurfaceColor = { hex -> creatorViewModel.updateSurfaceColor(hex) },
                    onUpdateElevatedSurfaceColor = { hex -> creatorViewModel.updateElevatedSurfaceColor(hex) },
                    onUpdatePrimaryTextColor = { hex -> creatorViewModel.updatePrimaryTextColor(hex) },
                    onUpdateSecondaryTextColor = { hex -> creatorViewModel.updateSecondaryTextColor(hex) },
                    onUpdateAccentColor = { hex -> creatorViewModel.updateAccentColor(hex) },
                    onUpdateBorderColor = { hex -> creatorViewModel.updateBorderColor(hex) },
                    onUpdateGlassOpacity = { op -> creatorViewModel.updateGlassOpacity(op) },
                    onUpdateGlassBlur = { blur -> creatorViewModel.updateGlassBlur(blur) },
                    onUpdateBorderIntensity = { bi -> creatorViewModel.updateBorderIntensity(bi) },
                    onUpdateAtmosphereIntensity = { ai -> creatorViewModel.updateAtmosphereIntensity(ai) },
                    onUpdateLayoutDensity = { density -> creatorViewModel.updateLayoutDensity(density) },
                    onUpdateMotionLevel = { motion -> creatorViewModel.updateMotionLevel(motion) },
                    onSaveTheme = { creatorViewModel.saveTheme { navController.popBackStack() } },
                    onSaveAsNew = { creatorViewModel.saveAsNew { navController.popBackStack() } },
                    onApplyTheme = { creatorViewModel.applyTheme { navController.popBackStack() } },
                    onShowResetDraft = { show -> creatorViewModel.showResetDraftConfirmation(show) },
                    onConfirmResetDraft = { creatorViewModel.resetDraft() }
                )
            }
            composable("create_post") {
                val createContext = LocalContext.current
                val uploadRepository = remember(createContext) {
                    MediaUploadRepositoryProvider.create(createContext)
                }
                val metadataExtractor = remember(createContext) {
                    AndroidMediaMetadataExtractor(createContext)
                }
                val createPostViewModel: CreatePostViewModel = viewModel(
                    factory = CreatePostViewModelFactory(
                        mediaUploadRepository = uploadRepository,
                        mediaMetadataExtractor = metadataExtractor
                    )
                )
                val uiState by createPostViewModel.uiState.collectAsStateWithLifecycle()

                CreatePostScreen(
                    uiState = uiState,
                    onNavigateBack = { navController.popBackStack() },
                    onCaptionChange = { createPostViewModel.updateCaption(it) },
                    onAddPickedUris = { uris, preferVideo -> createPostViewModel.addPickedUris(uris, preferVideo) },
                    onRemoveAttachment = { createPostViewModel.removeAttachment(it) },
                    onMoveAttachment = { from, to -> createPostViewModel.moveAttachment(from, to) },
                    onRetryUpload = { createPostViewModel.retryUpload(it) },
                    onCancelUpload = { createPostViewModel.cancelUpload(it) },
                    onClearDraft = { createPostViewModel.clearDraft() },
                    onSubmit = { createPostViewModel.submitPost() },
                    onClearError = { createPostViewModel.clearError() },
                    onClearStatusMessage = { createPostViewModel.clearStatusMessage() }
                )
            }
            composable(
                route = "comments/{postId}?communityId={communityId}&highlightCommentId={highlightCommentId}",
                arguments = listOf(
                    navArgument("postId") { type = NavType.StringType },
                    navArgument("communityId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("highlightCommentId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val postId = backStackEntry.arguments?.getString("postId") ?: ""
                val communityId = backStackEntry.arguments?.getString("communityId")
                val highlightCommentId = backStackEntry.arguments?.getString("highlightCommentId")
                val cachedPost = if (communityId == null) {
                    feedUiState.posts.find { it.id == postId }
                } else {
                    null
                }
                val commentsViewModel: CommentsViewModel = viewModel(
                    key = "comments_${postId}_${communityId ?: "public"}_${highlightCommentId ?: "none"}",
                    factory = CommentsViewModelFactory(
                        postId = postId,
                        communityId = communityId,
                        highlightCommentId = highlightCommentId,
                        initialPost = cachedPost
                    )
                )
                val commentsUiState by commentsViewModel.uiState.collectAsStateWithLifecycle()

                CommentsScreen(
                    post = cachedPost,
                    uiState = commentsUiState,
                    onNavigateBack = { navController.popBackStack() },
                    onInputTextChanged = { text -> commentsViewModel.onInputTextChanged(text) },
                    onReplyToComment = { comment -> commentsViewModel.onReplyToComment(comment) },
                    onCancelReply = { commentsViewModel.onCancelReply() },
                    onSubmitComment = { commentsViewModel.submitComment() },
                    onLikePost = { commentsViewModel.toggleLikePost() },
                    onAuthorClick = { authorId ->
                        val isLocalCommunityPersona = communityId != null && (
                            authorId.startsWith("u_sentinel_") ||
                                authorId.startsWith("u_astro_") ||
                                authorId.startsWith("u_eclipse_") ||
                                authorId.startsWith("u_forge_")
                            )
                        if (isLocalCommunityPersona) {
                            commentsViewModel.showFeedback("Community persona profiles are local to this enclave.")
                        } else if (authorId.isNotBlank()) {
                            navController.navigate("profile/$authorId")
                        }
                    },
                    onRefresh = { commentsViewModel.refreshThread() },
                    onLoadMore = { commentsViewModel.loadMoreComments() },
                    onRetry = { commentsViewModel.retryAll() },
                    onClearFeedback = { commentsViewModel.clearFeedback() },
                    onShowFeedback = { msg -> commentsViewModel.showFeedback(msg) },
                    onDismissHighlight = { commentsViewModel.dismissHighlight() }
                )
            }
            composable("profile/{userId}") { backStackEntry ->
                val targetUserId = backStackEntry.arguments?.getString("userId") ?: ""
                val publicProfileViewModel: PublicProfileViewModel = viewModel(
                    key = "public_profile_$targetUserId",
                    factory = PublicProfileViewModelFactory(targetUserId = targetUserId)
                )
                val publicProfileUiState by publicProfileViewModel.uiState.collectAsStateWithLifecycle()

                PublicProfileScreen(
                    uiState = publicProfileUiState,
                    onNavigateBack = { navController.popBackStack() },
                    onToggleFollow = { publicProfileViewModel.toggleFollow() },
                    onMessageClick = {
                        val convIdResult = ConversationValidator.generateDeterministicConversationId(user.uid, targetUserId)
                        convIdResult.onSuccess { convId ->
                            navController.navigate("chat/$convId?otherUserId=$targetUserId")
                        }
                    },
                    onFollowersClick = { navController.navigate("followers/$targetUserId") },
                    onFollowingClick = { navController.navigate("following/$targetUserId") },
                    onRetry = { publicProfileViewModel.loadProfile() }
                )
            }
            composable("followers/{userId}") { backStackEntry ->
                val userId = backStackEntry.arguments?.getString("userId") ?: ""
                FollowersScreen(
                    userId = userId,
                    onNavigateBack = { navController.popBackStack() },
                    onUserClick = { user -> navController.navigate("profile/${user.uid}") }
                )
            }
            composable("following/{userId}") { backStackEntry ->
                val userId = backStackEntry.arguments?.getString("userId") ?: ""
                FollowingScreen(
                    userId = userId,
                    onNavigateBack = { navController.popBackStack() },
                    onUserClick = { user -> navController.navigate("profile/${user.uid}") }
                )
            }
            composable("conversations") {
                val conversationListViewModel: ConversationListViewModel = viewModel(factory = ConversationListViewModelFactory())
                val convUiState by conversationListViewModel.uiState.collectAsStateWithLifecycle()

                ConversationListScreen(
                    uiState = convUiState,
                    currentUserId = conversationListViewModel.currentUserId,
                    onNavigateBack = { navController.popBackStack() },
                    onConversationClick = { conversation ->
                        val otherId = conversation.getOtherParticipantId(conversationListViewModel.currentUserId)
                        if (otherId != null) {
                            navController.navigate("chat/${conversation.id}?otherUserId=$otherId")
                        } else {
                            navController.navigate("chat/${conversation.id}")
                        }
                    },
                    onRetry = { conversationListViewModel.retry() }
                )
            }
            composable(
                route = "chat/{conversationId}?otherUserId={otherUserId}",
                arguments = listOf(
                    navArgument("otherUserId") {
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val conversationId = backStackEntry.arguments?.getString("conversationId") ?: ""
                val otherUserId = backStackEntry.arguments?.getString("otherUserId")
                val chatViewModel: ChatViewModel = viewModel(
                    key = "chat_$conversationId",
                    factory = ChatViewModelFactory(conversationId = conversationId, otherUserId = otherUserId)
                )
                val chatUiState by chatViewModel.uiState.collectAsStateWithLifecycle()

                ChatScreen(
                    uiState = chatUiState,
                    currentUserId = chatViewModel.currentUserId,
                    onNavigateBack = { navController.popBackStack() },
                    onSendMessage = { content, onSuccess -> chatViewModel.sendMessage(content, onSuccess) },
                    onLoadOlderMessages = { chatViewModel.loadOlderMessages() }
                )
            }
            composable("chat/{conversationId}") { backStackEntry ->
                val conversationId = backStackEntry.arguments?.getString("conversationId") ?: ""
                val chatViewModel: ChatViewModel = viewModel(
                    key = "chat_$conversationId",
                    factory = ChatViewModelFactory(conversationId = conversationId, otherUserId = null)
                )
                val chatUiState by chatViewModel.uiState.collectAsStateWithLifecycle()

                ChatScreen(
                    uiState = chatUiState,
                    currentUserId = chatViewModel.currentUserId,
                    onNavigateBack = { navController.popBackStack() },
                    onSendMessage = { content, onSuccess -> chatViewModel.sendMessage(content, onSuccess) },
                    onLoadOlderMessages = { chatViewModel.loadOlderMessages() }
                )
            }
            composable("character_editor") {
                val editorViewModel: CharacterEditorViewModel = viewModel(
                    factory = CharacterEditorViewModelFactory(userId = user.uid)
                )
                val editorUiState by editorViewModel.uiState.collectAsStateWithLifecycle()

                CharacterEditorScreen(
                    uiState = editorUiState,
                    onNavigateBack = { navController.popBackStack() },
                    onSelectTab = { tab -> editorViewModel.selectTab(tab) },
                    onUndo = { editorViewModel.undo() },
                    onRedo = { editorViewModel.redo() },
                    onUpdateBody = { update -> editorViewModel.updateBody(update) },
                    onUpdateHead = { update -> editorViewModel.updateHead(update) },
                    onUpdateFace = { update -> editorViewModel.updateFace(update) },
                    onUpdateLimbs = { update -> editorViewModel.updateLimbs(update) },
                    onAddLimb = { type -> editorViewModel.addLimb(type) },
                    onRemoveLimb = { id -> editorViewModel.removeLimb(id) },
                    onUpdateClothing = { update -> editorViewModel.updateClothing(update) },
                    onUpdateAccessories = { update -> editorViewModel.updateAccessories(update) },
                    onUpdateMaterial = { update -> editorViewModel.updateMaterial(update) },
                    onUpdateAnimation = { update -> editorViewModel.updateAnimation(update) },
                    onLoadPreset = { preset -> editorViewModel.loadPreset(preset) },
                    onResetCurrentCategory = { editorViewModel.resetCurrentCategory() },
                    onResetEntireVessel = { editorViewModel.resetEntireVessel() },
                    onRequestExit = { onExit -> editorViewModel.requestExit(onExit) },
                    onDismissExitConfirmation = { editorViewModel.dismissExitConfirmation() },
                    onSaveCharacter = { onSaved -> editorViewModel.saveCharacter(onSaved) },
                    onClearMessage = { editorViewModel.clearMessage() }
                )
            }
            composable("communities") {
                val hubViewModel: CommunityHubViewModel = viewModel(
                    factory = CommunityHubViewModelFactory(userId = user.uid)
                )
                val hubUiState by hubViewModel.uiState.collectAsStateWithLifecycle()

                CommunityHubScreen(
                    uiState = hubUiState,
                    filteredCommunities = hubViewModel.getFilteredCommunities(),
                    onNavigateBack = { navController.popBackStack() },
                    onCommunityClick = { communityId -> navController.navigate("community/$communityId") },
                    onSearchChange = { q -> hubViewModel.updateSearchQuery(q) },
                    onFilterSelect = { f -> hubViewModel.selectFilter(f) },
                    onToggleJoin = { c -> hubViewModel.toggleJoin(c) }
                )
            }
            composable(
                route = "community/{communityId}",
                arguments = listOf(navArgument("communityId") { type = NavType.StringType })
            ) { backStackEntry ->
                val communityId = backStackEntry.arguments?.getString("communityId") ?: ""
                val detailViewModel: CommunityDetailViewModel = viewModel(
                    key = "community_$communityId",
                    factory = CommunityDetailViewModelFactory(communityId = communityId, userId = user.uid)
                )
                val detailUiState by detailViewModel.uiState.collectAsStateWithLifecycle()

                CommunityDetailScreen(
                    uiState = detailUiState,
                    currentUserId = user.uid,
                    onNavigateBack = { navController.popBackStack() },
                    onSelectTab = { tab -> detailViewModel.selectTab(tab) },
                    onToggleMembership = { detailViewModel.toggleMembership() },
                    onPostClick = { post -> navController.navigate("comments/${post.id}?communityId=$communityId") },
                    onLikeClick = { post -> detailViewModel.toggleLikePost(post) },
                    onAuthorClick = { post ->
                        val authorId = post.authorId
                        val isLocalCommunityPersona =
                            authorId.startsWith("u_sentinel_") ||
                                authorId.startsWith("u_astro_") ||
                                authorId.startsWith("u_eclipse_") ||
                                authorId.startsWith("u_forge_")
                        if (isLocalCommunityPersona) {
                            detailViewModel.showFeedback("Community persona profiles are local to this enclave.")
                        } else if (authorId.isNotBlank()) {
                            navController.navigate("profile/$authorId")
                        }
                    },
                    onShowFeedback = { msg -> detailViewModel.showFeedback(msg) },
                    onClearFeedback = { detailViewModel.clearMessage() }
                )
            }
        }

        // VOID Floating Glass Navigation Island
        if (showBottomBar) {
            VoidFloatingNavIsland(
                currentRoute = currentRoute,
                unreadNotificationsCount = notificationUiState.unreadCount,
                isVisible = scrollState.isVisible,
                onNavigate = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onCreateAction = {
                    navController.navigate("create_post")
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            )
        }

        // Sector Detail Dialog
        selectedComingSoonModule?.let { module ->
            ComingSoonModuleDialog(
                module = module,
                isPinned = modulePreferencesState.pinnedModuleIds.contains(module.id),
                onTogglePin = { modulePreferences.togglePinModule(module.id) },
                onOpenModule = { m ->
                    modulePreferences.recordModuleOpened(m.id)
                    selectedComingSoonModule = null
                    navigateFromHub(m.route)
                },
                onDismiss = { selectedComingSoonModule = null }
            )
        }
        }
    }
}
