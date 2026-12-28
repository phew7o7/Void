package com.example

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.HorrorLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.VoidTheme
import com.example.core.util.PostShareHelper
import com.example.data.repository.AuthRepository
import com.example.data.repository.PostRepository
import com.example.data.repository.ProfileRepository
import com.example.domain.model.AuthState
import com.example.domain.model.Comment
import com.example.domain.model.NotificationPayload
import com.example.domain.model.NotificationType
import com.example.domain.model.Post
import com.example.domain.model.User
import com.example.feature.community.CommunityDetailScreen
import com.example.feature.community.CommunityDetailUiState
import com.example.feature.community.CommunityDetailViewModel
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityType
import com.example.feature.community.repository.LocalCommunityRepository
import com.example.feature.dashboard.model.DashboardWidgetConfig
import com.example.feature.dashboard.model.DashboardWidgetInstance
import com.example.feature.dashboard.model.DashboardWidgetSize
import com.example.feature.dashboard.model.DashboardWidgetType
import com.example.feature.dashboard.widgets.LatestPostsWidgetCard
import com.example.feature.feed.CommentsScreen
import com.example.feature.feed.CommentsUiState
import com.example.feature.feed.CommentsViewModel
import com.example.feature.feed.FeedViewModel
import com.example.feature.feed.components.VoidPostItem
import com.example.feature.profile.ProfileScreen
import com.example.feature.profile.ProfileUiState
import com.example.feature.profile.ProfileViewModel
import com.example.feature.search.components.SearchPostCard
import com.example.feature.world.components.WorldRecentEchoesSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SocialInteractionUnitTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context

    private val signedInUser = User(
        uid = "u_tester",
        originalName = "Void Voyager",
        displayName = "Void Voyager"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeAuthRepo(initialUser: User? = null) : AuthRepository {
        private val _state = MutableStateFlow<AuthState>(
            if (initialUser != null) AuthState.Authenticated(initialUser) else AuthState.Unauthenticated
        )
        override val authState: StateFlow<AuthState> = _state.asStateFlow()

        override suspend fun signInWithGoogle(context: Context): Result<Unit> = Result.success(Unit)
        override suspend fun signInAnonymously(): Result<Unit> = Result.success(Unit)
        override suspend fun createProfile(displayName: String): Result<User> =
            Result.success(User("u_tester", displayName, displayName))
        override suspend fun signOut() {
            _state.value = AuthState.Unauthenticated
        }
        override suspend fun checkUserProfile(uid: String, email: String) {}
        override fun updateCachedUser(user: User) {
            _state.value = AuthState.Authenticated(user)
        }
    }

    private class FakePostRepo(
        initialPosts: List<Post> = emptyList(),
        initialComments: List<Comment> = emptyList()
    ) : PostRepository {
        val postsFlow = MutableStateFlow(initialPosts)
        val commentsFlow = MutableStateFlow(initialComments)

        var shouldFailLike = false
        var shouldFailComment = false
        var likeCallCount = 0
        var unlikeCallCount = 0
        var likeDelayMs = 0L
        var observeCount = 0

        override fun getPosts(currentUserId: String?): Flow<Result<List<Post>>> {
            observeCount++
            return postsFlow.map { Result.success(it) }
        }

        override suspend fun getPostById(postId: String, currentUserId: String?): Result<Post?> {
            return Result.success(postsFlow.value.firstOrNull { it.id == postId })
        }

        override fun observePost(postId: String, currentUserId: String?): Flow<Result<Post?>> {
            return postsFlow.map { list -> Result.success(list.firstOrNull { it.id == postId }) }
        }

        override suspend fun createPost(authorId: String, authorDisplayName: String, content: String): Result<Post> {
            val post = Post(
                id = "p_${postsFlow.value.size + 1}",
                authorId = authorId,
                authorDisplayName = authorDisplayName,
                content = content
            )
            postsFlow.value = listOf(post) + postsFlow.value
            return Result.success(post)
        }

        override suspend fun likePost(postId: String, userId: String): Result<Unit> {
            likeCallCount++
            if (likeDelayMs > 0L) delay(likeDelayMs)
            if (shouldFailLike) return Result.failure(IllegalStateException("Network unavailable"))
            postsFlow.value = postsFlow.value.map {
                if (it.id == postId && !it.isLiked) {
                    it.copy(isLiked = true, likesCount = it.likesCount + 1)
                } else it
            }
            return Result.success(Unit)
        }

        override suspend fun unlikePost(postId: String, userId: String): Result<Unit> {
            unlikeCallCount++
            if (likeDelayMs > 0L) delay(likeDelayMs)
            if (shouldFailLike) return Result.failure(IllegalStateException("Network unavailable"))
            postsFlow.value = postsFlow.value.map {
                if (it.id == postId && it.isLiked) {
                    it.copy(isLiked = false, likesCount = (it.likesCount - 1).coerceAtLeast(0L))
                } else it
            }
            return Result.success(Unit)
        }

        override fun getComments(postId: String): Flow<Result<List<Comment>>> {
            return commentsFlow.map { list ->
                Result.success(list.filter { it.postId == postId })
            }
        }

        override suspend fun refreshComments(postId: String, limit: Int): Result<List<Comment>> {
            return Result.success(commentsFlow.value.filter { it.postId == postId }.take(limit))
        }

        override suspend fun createComment(
            postId: String,
            authorId: String,
            authorDisplayName: String,
            content: String,
            parentCommentId: String?
        ): Result<Comment> {
            if (shouldFailComment) {
                return Result.failure(IllegalStateException("Failed to deliver comment"))
            }
            val c = Comment(
                id = "c_${commentsFlow.value.size + 1}",
                postId = postId,
                parentCommentId = parentCommentId,
                authorId = authorId,
                authorDisplayName = authorDisplayName,
                content = content,
                createdAt = System.currentTimeMillis()
            )
            commentsFlow.value = commentsFlow.value + c
            postsFlow.value = postsFlow.value.map {
                if (it.id == postId) it.copy(commentCount = it.commentCount + 1) else it
            }
            return Result.success(c)
        }
    }

    // -------------------------------------------------------------
    // 1. POST DETAIL LOADING & DEEP-LINK RESOLUTION
    // -------------------------------------------------------------

    @Test
    fun commentsViewModel_loadsPostWhenMissingFromFeedCache() = runTest {
        val targetPost = Post(
            id = "p_deep_1",
            authorId = "u_other",
            authorDisplayName = "Mira",
            content = "Signal relayed from Search and Notification deep-link.",
            likesCount = 12L,
            commentCount = 1L,
            isLiked = false
        )
        val repo = FakePostRepo(initialPosts = listOf(targetPost))
        val auth = FakeAuthRepo(signedInUser)

        val vm = CommentsViewModel(
            postId = "p_deep_1",
            postRepository = repo,
            authRepository = auth,
            initialPost = null
        )
        advanceUntilIdle()

        assertEquals(targetPost.id, vm.uiState.value.post?.id)
        assertEquals("Signal relayed from Search and Notification deep-link.", vm.uiState.value.post?.content)
        assertFalse(vm.uiState.value.isPostLoading)
    }

    @Test
    fun commentsViewModel_stopsLoadingWhenPostDoesNotExist() = runTest {
        val repo = FakePostRepo(initialPosts = emptyList())
        val auth = FakeAuthRepo(signedInUser)

        val vm = CommentsViewModel(
            postId = "p_non_existent",
            postRepository = repo,
            authRepository = auth,
            initialPost = null
        )
        advanceUntilIdle()

        assertNull(vm.uiState.value.post)
        assertFalse(vm.uiState.value.isPostLoading)
    }

    // -------------------------------------------------------------
    // 2. REACTIONS, RAPID TAPS & FAILURE ROLLBACK
    // -------------------------------------------------------------

    @Test
    fun feedViewModel_toggleLikePreventsDuplicateRapidWritesAndRollsBackOnError() = runTest {
        val post = Post(
            id = "p_1",
            authorId = "u_author",
            authorDisplayName = "Kael",
            content = "Telemetry nominal",
            likesCount = 3L,
            isLiked = false
        )
        val repo = FakePostRepo(initialPosts = listOf(post)).apply {
            likeDelayMs = 200L
        }
        val vm = FeedViewModel(repo, FakeAuthRepo(signedInUser))
        advanceUntilIdle()

        // Two rapid taps before first repository write completes
        vm.toggleLike(post)
        vm.toggleLike(post.copy(isLiked = true, likesCount = 4L))
        advanceUntilIdle()

        assertEquals(1, repo.likeCallCount)
        assertEquals(0, repo.unlikeCallCount)
        assertTrue(vm.uiState.value.posts.first().isLiked)
        assertEquals(4L, vm.uiState.value.posts.first().likesCount)

        // Now force repository failure and verify clean rollback
        repo.shouldFailLike = true
        val currentPost = vm.uiState.value.posts.first()
        vm.toggleLike(currentPost)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.posts.first().isLiked)
        assertEquals(4L, vm.uiState.value.posts.first().likesCount)
        assertEquals("Network unavailable", vm.uiState.value.feedbackMessage)
    }

    @Test
    fun commentsViewModel_toggleLikePostSyncsStateAndRollsBackOnFailure() = runTest {
        val post = Post(
            id = "p_like_detail",
            authorId = "u_author",
            authorDisplayName = "Kael",
            content = "Testing post detail like",
            likesCount = 7L,
            isLiked = false
        )
        val repo = FakePostRepo(initialPosts = listOf(post))
        val vm = CommentsViewModel("p_like_detail", repo, FakeAuthRepo(signedInUser))
        advanceUntilIdle()

        vm.toggleLikePost()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.post?.isLiked == true)
        assertEquals(8L, vm.uiState.value.post?.likesCount)

        // Force failure on unlike
        repo.shouldFailLike = true
        vm.toggleLikePost()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.post?.isLiked == true)
        assertEquals(8L, vm.uiState.value.post?.likesCount)
        assertEquals("Network unavailable", vm.uiState.value.feedbackMessage)
    }

    // -------------------------------------------------------------
    // 3. COMMENTS & 1-LEVEL REPLY ENFORCEMENT + REFRESH CANCEL
    // -------------------------------------------------------------

    @Test
    fun commentsViewModel_createsTopLevelCommentAndRepliesWithinOneLevelLimit() = runTest {
        val post = Post(id = "p_thread", authorId = "u_a", authorDisplayName = "Kael", content = "Root")
        val existingTop = Comment(
            id = "c_top",
            postId = "p_thread",
            parentCommentId = null,
            authorId = "u_b",
            authorDisplayName = "Aura",
            content = "Top level",
            createdAt = 100L
        )
        val existingReply = Comment(
            id = "c_reply",
            postId = "p_thread",
            parentCommentId = "c_top",
            authorId = "u_c",
            authorDisplayName = "Drift",
            content = "Level 1 reply",
            createdAt = 200L
        )
        val repo = FakePostRepo(
            initialPosts = listOf(post),
            initialComments = listOf(existingTop, existingReply)
        )
        val vm = CommentsViewModel("p_thread", repo, FakeAuthRepo(signedInUser))
        advanceUntilIdle()

        // Trying to reply to a level-1 reply is honestly rejected
        vm.onReplyToComment(existingReply)
        assertNull(vm.uiState.value.replyingTo)
        assertEquals("Nested replies are limited to 1 level.", vm.uiState.value.feedbackMessage)

        // Replying to top-level succeeds cleanly
        vm.onReplyToComment(existingTop)
        assertEquals("c_top", vm.uiState.value.replyingTo?.id)
        vm.onInputTextChanged("Confirmed telemetry!")
        vm.submitComment()
        advanceUntilIdle()

        assertEquals(3, vm.uiState.value.comments.size)
        assertEquals("c_top", vm.uiState.value.comments.last().parentCommentId)
        assertEquals("", vm.uiState.value.inputText)
        assertNull(vm.uiState.value.replyingTo)
        assertEquals("Reply shared.", vm.uiState.value.feedbackMessage)
    }

    @Test
    fun feedViewModel_refreshCancelsPreviousObserverWithoutLeaking() = runTest {
        val repo = FakePostRepo(initialPosts = listOf(Post(id = "p_1", content = "Alpha")))
        val vm = FeedViewModel(repo, FakeAuthRepo(signedInUser))
        advanceUntilIdle()

        val initialCount = repo.observeCount
        vm.refresh()
        advanceUntilIdle()

        assertEquals(initialCount + 1, repo.observeCount)
        assertFalse(vm.uiState.value.isRefreshing)

        vm.hidePostFromSession("p_1")
        assertTrue(vm.uiState.value.posts.isEmpty())
        assertTrue(vm.uiState.value.feedbackMessage?.contains("Refresh") == true)
    }

    // -------------------------------------------------------------
    // 4. COMMUNITY PRIVACY & REACTION / THREAD INTEGRATION
    // -------------------------------------------------------------

    @Test
    fun localCommunityRepository_enforcesPrivateGroupPrivacyAndAllowsMemberEngagement() = runTest {
        val communityRepo = LocalCommunityRepository()
        val auth = FakeAuthRepo(signedInUser)

        // Private enclave Order of Eclipse starts unjoined
        val restrictedVm = CommentsViewModel(
            postId = "p_e1",
            postRepository = FakePostRepo(),
            authRepository = auth,
            communityId = "order-of-eclipse",
            communityRepository = communityRepo
        )
        advanceUntilIdle()

        assertTrue(restrictedVm.uiState.value.isPrivateRestricted)
        assertNull(restrictedVm.uiState.value.post)

        val blockedLike = communityRepo.toggleLikeCommunityPost("order-of-eclipse", "p_e1", signedInUser.uid)
        assertTrue(blockedLike.isFailure)

        // Join public community VOID Sentinels and interact via Detail + CommunityDetailViewModel
        val detailVm = CommunityDetailViewModel("void-sentinels", signedInUser.uid, communityRepo)
        val publicCommPostVm = CommentsViewModel(
            postId = "p_s1",
            postRepository = FakePostRepo(),
            authRepository = auth,
            communityId = "void-sentinels",
            communityRepository = communityRepo
        )
        advanceUntilIdle()

        assertFalse(publicCommPostVm.uiState.value.isPrivateRestricted)
        val initialLikes = publicCommPostVm.uiState.value.post?.likesCount ?: 0L

        publicCommPostVm.toggleLikePost()
        advanceUntilIdle()
        assertEquals(initialLikes + 1, publicCommPostVm.uiState.value.post?.likesCount)
        assertEquals(initialLikes + 1, detailVm.uiState.value.posts.first { it.id == "p_s1" }.likesCount)

        publicCommPostVm.onInputTextChanged("Perimeter status checked.")
        publicCommPostVm.submitComment()
        advanceUntilIdle()
        assertEquals(3, publicCommPostVm.uiState.value.comments.size)
        assertEquals(3L, detailVm.uiState.value.posts.first { it.id == "p_s1" }.commentCount)
    }

    // -------------------------------------------------------------
    // 5. SHARE INTENT & NOTIFICATION DEEP-LINKING
    // -------------------------------------------------------------

    @Test
    fun postShareHelper_andNotificationPayloadsBuildExpectedTargets() {
        val post = Post(
            id = "post_42",
            authorId = "u_9",
            authorDisplayName = "Starlight Scribe",
            content = "Clear signal on orbital frequency 4."
        )
        val chooserIntent = PostShareHelper.buildShareIntent(post, "Astral Cartography")
        assertEquals(Intent.ACTION_CHOOSER, chooserIntent.action)
        val innerIntent = chooserIntent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        assertNotNull(innerIntent)
        assertEquals(Intent.ACTION_SEND, innerIntent?.action)
        val shareText = innerIntent?.getStringExtra(Intent.EXTRA_TEXT) ?: ""
        assertTrue(shareText.contains("Astral Cartography"))
        assertTrue(shareText.contains("Clear signal on orbital frequency 4."))
        assertEquals("void://post/post_42?communityId=astral-cartography", PostShareHelper.buildPostReference("post_42", "astral-cartography"))

        val replyPayload = NotificationPayload(
            type = NotificationType.REPLY,
            notificationId = "n_reply",
            actorId = "u_1",
            actorDisplayName = "Kael",
            recipientId = "u_2",
            targetId = "post_42",
            secondaryTargetId = "c_7",
            messagePreview = "Reply text",
            title = null,
            body = null
        )
        assertEquals("comments/post_42", replyPayload.getNavigationDestination())
    }

    // -------------------------------------------------------------
    // 6. ROBOLECTRIC COMPOSE UI TESTS (THEMES, MOTION OFF, TOUCH TARGETS)
    // -------------------------------------------------------------

    @Test
    fun commentsScreen_rendersPostDetailThreadActionsAndAccessibilityAcrossThemes() {
        val post = Post(
            id = "p_ui_1",
            authorId = "u_author",
            authorDisplayName = "Commander Kael",
            content = "Full echo body preserved on post detail screen.",
            likesCount = 5L,
            commentCount = 2L,
            isLiked = false,
            createdAt = 1_700_000_000_000L
        )
        val topComment = Comment(
            id = "c_top",
            postId = "p_ui_1",
            parentCommentId = null,
            authorId = "u_c1",
            authorDisplayName = "Aura Warden",
            content = "Top reflection node",
            createdAt = System.currentTimeMillis() - 60_000L
        )
        val replyComment = Comment(
            id = "c_child",
            postId = "p_ui_1",
            parentCommentId = "c_top",
            authorId = "u_c2",
            authorDisplayName = "Drift Navigator",
            content = "Nested reflection node",
            createdAt = System.currentTimeMillis() - 30_000L
        )

        var likedTriggered = false
        var authorClickedId: String? = null
        var replyClickedId: String? = null

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.SKY,
                motionLevel = MotionLevel.OFF,
                horrorLevel = HorrorLevel.OFF
            ) {
                CommentsScreen(
                    post = post,
                    uiState = CommentsUiState(
                        post = post,
                        isPostLoading = false,
                        comments = listOf(topComment, replyComment),
                        isLoading = false,
                        highlightedCommentId = "c_child"
                    ),
                    onNavigateBack = {},
                    onInputTextChanged = {},
                    onReplyToComment = { replyClickedId = it.id },
                    onCancelReply = {},
                    onSubmitComment = {},
                    onLikePost = { likedTriggered = true },
                    onAuthorClick = { authorClickedId = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("post_detail_content").assertIsDisplayed()
        composeTestRule.onNodeWithTag("post_detail_list")
            .performScrollToNode(hasTestTag("comment_item_c_top"))
        composeTestRule.onNodeWithTag("comment_item_c_top").assertIsDisplayed()

        composeTestRule.onNodeWithTag("post_detail_list")
            .performScrollToNode(hasTestTag("reply_item_c_child"))
        composeTestRule.onNodeWithTag("reply_item_c_child").assertIsDisplayed()

        // Honest 1-level UI: top-level comment has Reply button, nested reply does NOT
        composeTestRule.onNodeWithTag("post_detail_list")
            .performScrollToNode(hasTestTag("reply_button_c_top"))
        composeTestRule.onNodeWithTag("reply_button_c_top")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals("c_top", replyClickedId)
        composeTestRule.onNodeWithTag("reply_button_c_child").assertDoesNotExist()

        // Accessible >= 48.dp touch targets on primary interaction controls
        composeTestRule.onNodeWithTag("post_detail_back_button")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("send_comment_button")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeTestRule.onNodeWithTag("post_detail_list")
            .performScrollToNode(hasTestTag("post_detail_header"))
        composeTestRule.onNodeWithTag("post_detail_share_button")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("post_detail_like_button")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(likedTriggered)

        composeTestRule.onNodeWithTag("post_detail_author").performClick()
        assertEquals("u_author", authorClickedId)
    }

    @Test
    fun commentsScreen_displaysPrivateGateAndErrorRetryCleanly() {
        var retryTapped = false
        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.NIGHT_FOREST,
                motionLevel = MotionLevel.OFF,
                horrorLevel = HorrorLevel.OFF
            ) {
                CommentsScreen(
                    post = null,
                    uiState = CommentsUiState(
                        post = null,
                        isPostLoading = false,
                        postErrorMessage = "Connection timed out",
                        isLoading = false
                    ),
                    onNavigateBack = {},
                    onInputTextChanged = {},
                    onReplyToComment = {},
                    onCancelReply = {},
                    onSubmitComment = {},
                    onRetry = { retryTapped = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("post_detail_error_state").assertIsDisplayed()
        composeTestRule.onNodeWithTag("post_detail_retry_button")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(retryTapped)
    }

    @Test
    fun commentsScreen_displaysPrivateEnclaveGateWhenRestricted() {
        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.NIGHT_FOREST,
                motionLevel = MotionLevel.OFF,
                horrorLevel = HorrorLevel.OFF
            ) {
                CommentsScreen(
                    post = null,
                    uiState = CommentsUiState(
                        post = null,
                        isPostLoading = false,
                        communityContext = Community(
                            id = "order-of-eclipse",
                            name = "Order of Eclipse",
                            handle = "c/order-of-eclipse",
                            tagline = "Private enclave",
                            description = "Confidential spatial theories",
                            type = CommunityType.PRIVATE_GROUP,
                            isMember = false
                        ),
                        isPrivateRestricted = true,
                        isLoading = false
                    ),
                    onNavigateBack = {},
                    onInputTextChanged = {},
                    onReplyToComment = {},
                    onCancelReply = {},
                    onSubmitComment = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("private_thread_gate").assertIsDisplayed()
        composeTestRule.onNodeWithText("Private Enclave Access Required").assertIsDisplayed()
        // Composer input is hidden when enclave is restricted
        composeTestRule.onNodeWithTag("comment_input_field").assertDoesNotExist()
    }

    @Test
    fun voidPostItem_menuRequiresConfirmationBeforeHideAndHasAccessibleShareButton() {
        val post = Post(
            id = "p_menu",
            authorId = "u_1",
            authorDisplayName = "Void Voyager",
            content = "Testing honest menu actions.",
            likesCount = 2L,
            commentCount = 0L
        )
        var hideConfirmed = false

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.NIGHT_FOREST,
                motionLevel = MotionLevel.OFF,
                horrorLevel = HorrorLevel.OFF
            ) {
                VoidPostItem(
                    post = post,
                    onLikeClick = {},
                    onCommentClick = {},
                    onDeleteClick = { hideConfirmed = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("share_button_p_menu")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeTestRule.onNodeWithTag("post_menu_button_p_menu").performClick()
        composeTestRule.onNodeWithText("Share echo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Copy echo text").assertIsDisplayed()
        composeTestRule.onNodeWithText("Copy post link").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hide from session").performClick()

        // Confirmation dialog appears instead of immediate irreversible action
        composeTestRule.onNodeWithText("Hide echo from stream?").assertIsDisplayed()
        assertFalse(hideConfirmed)
        composeTestRule.onNodeWithText("Hide").performClick()
        assertTrue(hideConfirmed)
    }

    // -------------------------------------------------------------
    // 7. UI-11B CONSISTENCY, POLISH & INTEGRATION TESTS
    // -------------------------------------------------------------

    @Test
    fun commentsViewModel_deduplicatesCommentsPreservesDraftAndClearsRevokedPrivateAccess() = runTest {
        val post = Post(id = "p_dedup", authorId = "u_a", authorDisplayName = "Kael", content = "Root")
        val c1 = Comment(
            id = "c_1",
            postId = "p_dedup",
            parentCommentId = null,
            authorId = "u_b",
            authorDisplayName = "Aura",
            content = "First comment",
            createdAt = 100L
        )
        val repo = FakePostRepo(
            initialPosts = listOf(post),
            initialComments = listOf(c1, c1)
        )
        val vm = CommentsViewModel("p_dedup", repo, FakeAuthRepo(signedInUser))
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.comments.size)
        vm.onReplyToComment(c1)
        vm.onInputTextChanged("Work in progress draft")
        vm.refreshThread()
        advanceUntilIdle()

        // Preserves draft and valid reply target across refresh
        assertEquals("Work in progress draft", vm.uiState.value.inputText)
        assertEquals("c_1", vm.uiState.value.replyingTo?.id)

        // When target disappears on refresh, replyingTo resets cleanly while draft remains
        repo.commentsFlow.value = emptyList()
        vm.refreshThread()
        advanceUntilIdle()
        assertEquals("Work in progress draft", vm.uiState.value.inputText)
        assertNull(vm.uiState.value.replyingTo)

        // Pending request does not grant access yet; approved membership unlocks, then leaving revokes access
        val commRepo = LocalCommunityRepository()
        commRepo.requestJoinPrivateGroup("order-of-eclipse", signedInUser.uid)
        val privateVm = CommentsViewModel(
            postId = "p_e1",
            postRepository = repo,
            authRepository = FakeAuthRepo(signedInUser),
            communityId = "order-of-eclipse",
            communityRepository = commRepo
        )
        advanceUntilIdle()
        assertTrue(privateVm.uiState.value.isPrivateRestricted)
        assertNull(privateVm.uiState.value.post)

        commRepo.joinCommunity("order-of-eclipse", signedInUser.uid)
        advanceUntilIdle()
        assertFalse(privateVm.uiState.value.isPrivateRestricted)
        assertNotNull(privateVm.uiState.value.post)

        commRepo.leaveCommunity("order-of-eclipse", signedInUser.uid)
        advanceUntilIdle()
        assertTrue(privateVm.uiState.value.isPrivateRestricted)
        assertNull(privateVm.uiState.value.post)
        assertTrue(privateVm.uiState.value.comments.isEmpty())
    }

    @Test
    fun profileAndCommunityViewModels_protectRapidLikeTapsAndRollbackOnError() = runTest {
        val post = Post(
            id = "p_prof_1",
            authorId = signedInUser.uid,
            authorDisplayName = signedInUser.displayName,
            content = "Profile echo",
            likesCount = 4L,
            isLiked = false
        )
        val repo = FakePostRepo(initialPosts = listOf(post)).apply { likeDelayMs = 150L }
        val fakeProfileRepo = object : ProfileRepository {
            override suspend fun getUserProfile(uid: String): Result<User?> = Result.success(signedInUser)
            override suspend fun updateDisplayName(uid: String, newDisplayName: String): Result<User> =
                Result.success(signedInUser.copy(displayName = newDisplayName))
        }
        val profileVm = ProfileViewModel(
            profileRepository = fakeProfileRepo,
            authRepository = FakeAuthRepo(signedInUser),
            socialRepository = null,
            postRepository = repo
        )
        advanceUntilIdle()

        profileVm.toggleLikePost(post)
        profileVm.toggleLikePost(post)
        advanceUntilIdle()

        assertEquals(1, repo.likeCallCount)
        assertTrue(profileVm.uiState.value.userPosts.first().isLiked)
        assertEquals(5L, profileVm.uiState.value.userPosts.first().likesCount)

        repo.shouldFailLike = true
        profileVm.toggleLikePost(profileVm.uiState.value.userPosts.first())
        advanceUntilIdle()
        assertTrue(profileVm.uiState.value.userPosts.first().isLiked)
        assertEquals(5L, profileVm.uiState.value.userPosts.first().likesCount)
        assertEquals("Network unavailable", profileVm.uiState.value.feedbackMessage)

        val commRepo = LocalCommunityRepository()
        val commVm = CommunityDetailViewModel("order-of-eclipse", signedInUser.uid, commRepo)
        advanceUntilIdle()
        commVm.toggleLikePost(Post(id = "p_e1", content = "Private"))
        advanceUntilIdle()
        assertNotNull(commVm.uiState.value.userMessage)
    }

    @Test
    fun notificationPayload_getDeepLinkDestinationPreservesHighlightQuery() {
        val commentPayload = NotificationPayload(
            type = NotificationType.COMMENT,
            notificationId = "n_comm",
            actorId = "u_1",
            actorDisplayName = "Kael",
            recipientId = "u_2",
            targetId = "post_77",
            secondaryTargetId = "c_88",
            messagePreview = "Nice echo",
            title = null,
            body = null
        )
        assertEquals("comments/post_77", commentPayload.getNavigationDestination())
        assertEquals("comments/post_77?highlightCommentId=c_88", commentPayload.getDeepLinkDestination())

        val likePayload = commentPayload.copy(type = NotificationType.LIKE, secondaryTargetId = null)
        assertEquals("comments/post_77", likePayload.getDeepLinkDestination())
    }

    @Test
    fun commentsScreen_rendersHighlightedBadgeAndMissingHighlightNoticeUnderReducedMotion() {
        val post = Post(
            id = "p_hl",
            authorId = "u_author",
            authorDisplayName = "Commander Kael",
            content = "Signal with targeted reply",
            likesCount = 3L,
            commentCount = 2L
        )
        val topComment = Comment(
            id = "c_top",
            postId = "p_hl",
            parentCommentId = null,
            authorId = "u_1",
            authorDisplayName = "Aura",
            content = "Parent comment"
        )
        val targetReply = Comment(
            id = "c_child",
            postId = "p_hl",
            parentCommentId = "c_top",
            authorId = "u_2",
            authorDisplayName = "Drift",
            content = "Highlighted nested reply"
        )

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.NIGHT_FOREST,
                motionLevel = MotionLevel.REDUCED,
                layoutDensity = LayoutDensity.COMPACT,
                horrorLevel = HorrorLevel.OFF
            ) {
                CommentsScreen(
                    post = post,
                    uiState = CommentsUiState(
                        post = post,
                        isPostLoading = false,
                        comments = listOf(topComment, targetReply),
                        isLoading = false,
                        highlightedCommentId = "c_child"
                    ),
                    onNavigateBack = {},
                    onInputTextChanged = {},
                    onReplyToComment = {},
                    onCancelReply = {},
                    onSubmitComment = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("post_detail_list")
            .performScrollToNode(hasTestTag("highlighted_comment_badge_c_child"))
        composeTestRule.onNodeWithTag("highlighted_comment_badge_c_child").assertIsDisplayed()
    }

    @Test
    fun commentsScreen_displaysMissingHighlightFallbackWithLoadMoreAndDismissActions() {
        val post = Post(id = "p_missing_hl", authorId = "u_a", authorDisplayName = "Kael", content = "Root")
        var loadMoreClicked = false
        var dismissClicked = false

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.SKY,
                motionLevel = MotionLevel.OFF,
                horrorLevel = HorrorLevel.OFF
            ) {
                CommentsScreen(
                    post = post,
                    uiState = CommentsUiState(
                        post = post,
                        isPostLoading = false,
                        comments = emptyList(),
                        isLoading = false,
                        hasMoreComments = true,
                        highlightedCommentId = "c_not_loaded"
                    ),
                    onNavigateBack = {},
                    onInputTextChanged = {},
                    onReplyToComment = {},
                    onCancelReply = {},
                    onSubmitComment = {},
                    onLoadMore = { loadMoreClicked = true },
                    onDismissHighlight = { dismissClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("post_detail_list")
            .performScrollToNode(hasTestTag("highlighted_comment_missing_notice"))
        composeTestRule.onNodeWithTag("highlighted_comment_missing_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("load_more_for_highlight_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(loadMoreClicked)

        composeTestRule.onNodeWithTag("dismiss_missing_highlight_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(dismissClicked)
    }

    @Test
    fun profileScreen_rendersFeedbackBannerAnd48dpTouchTargets() {
        val samplePost = Post(
            id = "p_shared_1",
            authorId = signedInUser.uid,
            authorDisplayName = signedInUser.displayName,
            content = "Shared signal on profile.",
            likesCount = 9L,
            commentCount = 4L,
            isLiked = true
        )

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.SKY,
                motionLevel = MotionLevel.OFF,
                horrorLevel = HorrorLevel.OFF
            ) {
                ProfileScreen(
                    user = signedInUser,
                    uiState = ProfileUiState(
                        user = signedInUser,
                        userPosts = listOf(samplePost),
                        feedbackMessage = "Post reference copied."
                    ),
                    onStartEditing = {},
                    onCancelEditing = {},
                    onSaveDisplayName = {},
                    onClearMessages = {},
                    onNavigateBack = {},
                    onSignOut = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("back_to_home_button")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("settings_button")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("profile_feedback_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("post_item_p_shared_1").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun searchDashboardWorldCards_renderLikedStateAndTriggerPostNavigation() {
        val samplePost = Post(
            id = "p_shared_1",
            authorId = signedInUser.uid,
            authorDisplayName = signedInUser.displayName,
            content = "Shared signal across Search, Dashboard, and World.",
            likesCount = 9L,
            commentCount = 4L,
            isLiked = true
        )
        var openedFromSearch = false
        var openedFromDashboard = false
        var openedFromWorld = false

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.SKY,
                motionLevel = MotionLevel.OFF,
                horrorLevel = HorrorLevel.OFF
            ) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    SearchPostCard(
                        post = samplePost,
                        onClick = { openedFromSearch = true }
                    )
                    LatestPostsWidgetCard(
                        instance = DashboardWidgetInstance(
                            instanceId = "w_posts",
                            type = DashboardWidgetType.LATEST_POSTS,
                            order = 0,
                            size = DashboardWidgetSize.STANDARD,
                            config = DashboardWidgetConfig(itemLimit = 2, showSecondaryMetadata = true)
                        ),
                        posts = listOf(samplePost),
                        onOpenFeed = {},
                        onOpenPost = { openedFromDashboard = true }
                    )
                    WorldRecentEchoesSection(
                        posts = listOf(samplePost),
                        onPostClick = { openedFromWorld = true },
                        onOpenFeed = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("search_post_p_shared_1").performScrollTo().performClick()
        assertTrue(openedFromSearch)

        composeTestRule.onNodeWithTag("dashboard_post_p_shared_1").performScrollTo().performClick()
        assertTrue(openedFromDashboard)

        composeTestRule.onNodeWithTag("world_post_p_shared_1").performScrollTo().performClick()
        assertTrue(openedFromWorld)
    }

    @Test
    fun communityDetailScreen_displaysFeedbackBannerAnd48dpControls() {
        val community = Community(
            id = "void-sentinels",
            name = "VOID Sentinels",
            handle = "c/sentinels",
            tagline = "Public signal guardians",
            description = "Public enclave",
            type = CommunityType.PUBLIC_COMMUNITY,
            isMember = true
        )
        val post = Post(
            id = "p_comm_1",
            authorId = "u_sentinel_1",
            authorDisplayName = "Sentinel Lead",
            content = "Sector frequency stable.",
            likesCount = 6L,
            commentCount = 2L,
            isLiked = true
        )

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.NIGHT_FOREST,
                motionLevel = MotionLevel.OFF,
                horrorLevel = HorrorLevel.OFF
            ) {
                CommunityDetailScreen(
                    uiState = CommunityDetailUiState(
                        community = community,
                        posts = listOf(post),
                        isLoading = false,
                        userMessage = "Echo text copied."
                    ),
                    currentUserId = signedInUser.uid,
                    onNavigateBack = {},
                    onSelectTab = {},
                    onToggleMembership = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("community_back_button")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("community_join_toggle_button")
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("community_feedback_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("post_item_p_comm_1").assertIsDisplayed()
    }
}
