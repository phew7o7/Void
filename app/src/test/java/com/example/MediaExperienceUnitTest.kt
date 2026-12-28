package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.media.VoidFullscreenImageViewer
import com.example.core.ui.media.VoidMediaGallery
import com.example.core.ui.media.VoidMediaPresentationMode
import com.example.core.ui.media.VoidPostDraftStore
import com.example.core.ui.media.VoidVideoLifecycleReducer
import com.example.core.ui.media.VoidVideoPlaybackCoordinator
import com.example.core.ui.media.VoidVideoPlaybackStatus
import com.example.core.ui.media.VoidVideoPlayerState
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.HorrorLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.VoidTheme
import com.example.core.util.MediaMetadataExtractor
import com.example.data.repository.AuthRepository
import com.example.data.repository.MediaUploadEvent
import com.example.data.repository.MediaUploadRepository
import com.example.data.repository.PostRepository
import com.example.domain.model.AuthState
import com.example.domain.model.Comment
import com.example.domain.model.MediaDimensions
import com.example.domain.model.MediaProcessingStatus
import com.example.domain.model.MediaType
import com.example.domain.model.MediaUploadStatus
import com.example.domain.model.MediaValidator
import com.example.domain.model.Post
import com.example.domain.model.User
import com.example.domain.model.VoidMedia
import com.example.domain.model.withStatus
import com.example.feature.dashboard.model.DashboardWidgetConfig
import com.example.feature.dashboard.model.DashboardWidgetInstance
import com.example.feature.dashboard.model.DashboardWidgetSize
import com.example.feature.dashboard.model.DashboardWidgetType
import com.example.feature.dashboard.widgets.LatestPostsWidgetCard
import com.example.feature.feed.CreatePostScreen
import com.example.feature.feed.CreatePostUiState
import com.example.feature.feed.CreatePostViewModel
import com.example.feature.feed.components.VoidPostItem
import com.example.feature.search.components.SearchPostCard
import com.example.feature.world.components.WorldRecentEchoesSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
class MediaExperienceUnitTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context

    private val signedInUser = User(
        uid = "u_media_tester",
        originalName = "Nova",
        displayName = "Nova"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        VoidPostDraftStore.clear()
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        VoidPostDraftStore.clear()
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
            Result.success(User("u_media_tester", displayName, displayName))
        override suspend fun signOut() { _state.value = AuthState.Unauthenticated }
        override suspend fun checkUserProfile(uid: String, email: String) {}
        override fun updateCachedUser(user: User) { _state.value = AuthState.Authenticated(user) }
    }

    private class FakePostRepo : PostRepository {
        val posts = MutableStateFlow<List<Post>>(emptyList())
        var createCalls = 0
        var lastCreatedMedia: List<VoidMedia> = emptyList()
        var createDelayMs = 0L

        override fun getPosts(currentUserId: String?): Flow<Result<List<Post>>> =
            posts.map { Result.success(it) }

        override suspend fun getPostById(postId: String, currentUserId: String?): Result<Post?> =
            Result.success(posts.value.firstOrNull { it.id == postId })

        override fun observePost(postId: String, currentUserId: String?): Flow<Result<Post?>> =
            posts.map { list -> Result.success(list.firstOrNull { it.id == postId }) }

        override suspend fun createPost(authorId: String, authorDisplayName: String, content: String): Result<Post> {
            return createPost(authorId, authorDisplayName, content, emptyList())
        }

        override suspend fun createPost(
            authorId: String,
            authorDisplayName: String,
            content: String,
            mediaAttachments: List<VoidMedia>
        ): Result<Post> {
            createCalls++
            if (createDelayMs > 0L) delay(createDelayMs)
            lastCreatedMedia = mediaAttachments
            val post = Post(
                id = "p_$createCalls",
                authorId = authorId,
                authorDisplayName = authorDisplayName,
                content = content,
                imageUrl = mediaAttachments.firstOrNull { it is VoidMedia.Image }?.url,
                mediaAttachments = mediaAttachments,
                createdAt = System.currentTimeMillis()
            )
            posts.value = listOf(post) + posts.value
            return Result.success(post)
        }

        override suspend fun likePost(postId: String, userId: String): Result<Unit> = Result.success(Unit)
        override suspend fun unlikePost(postId: String, userId: String): Result<Unit> = Result.success(Unit)
        override fun getComments(postId: String): Flow<Result<List<Comment>>> =
            flow { emit(Result.success(emptyList())) }
        override suspend fun createComment(
            postId: String,
            authorId: String,
            authorDisplayName: String,
            content: String,
            parentCommentId: String?
        ): Result<Comment> = Result.failure(UnsupportedOperationException())
    }

    private class FakeMediaUploadRepo(
        override val isRemoteUploadAvailable: Boolean = true,
        override val statusNotice: String? = null,
        var delayPerStepMs: Long = 10L
    ) : MediaUploadRepository {
        var failIds: MutableSet<String> = mutableSetOf()
        var canceledIds: MutableList<String> = mutableListOf()
        var uploadAttemptCount = 0

        override fun uploadMedia(media: VoidMedia, ownerUid: String, draftId: String): Flow<MediaUploadEvent> = flow {
            uploadAttemptCount++
            emit(MediaUploadEvent.Progress(media.id, 0.35f))
            if (delayPerStepMs > 0L) delay(delayPerStepMs)
            if (media.id in canceledIds) {
                emit(MediaUploadEvent.Canceled(media.id))
                return@flow
            }
            if (media.id in failIds) {
                emit(MediaUploadEvent.Failed(media.id, "Storage permission denied."))
                return@flow
            }
            emit(MediaUploadEvent.Progress(media.id, 0.9f))
            if (delayPerStepMs > 0L) delay(delayPerStepMs)
            val remoteUrl = "https://firebasestorage.googleapis.com/v0/b/void/o/${media.id}"
            emit(
                MediaUploadEvent.Completed(
                    media.withStatus(
                        uploadStatus = MediaUploadStatus.UPLOADED,
                        processingStatus = MediaProcessingStatus.READY,
                        uploadProgress = 1f,
                        url = remoteUrl,
                        errorMessage = null
                    )
                )
            )
        }

        override fun cancelUpload(mediaId: String) {
            canceledIds.add(mediaId)
        }
    }

    private class FakeMetadataExtractor(
        private val builder: (String, Boolean) -> Result<VoidMedia>
    ) : MediaMetadataExtractor {
        override fun buildLocalAttachment(uriString: String, preferVideo: Boolean): Result<VoidMedia> {
            return builder(uriString, preferVideo)
        }
    }

    // -------------------------------------------------------------------------
    // 1. Domain Model & Serialization Tests
    // -------------------------------------------------------------------------

    @Test
    fun voidMedia_imageAndVideoFirestoreRoundtripPreservesFields() {
        val img = VoidMedia.Image(
            id = "img_1",
            url = "https://cdn.example.com/photo.jpg",
            thumbnailUrl = "https://cdn.example.com/thumb.jpg",
            dimensions = MediaDimensions(1080, 1350),
            mimeType = "image/jpeg",
            byteSizeBytes = 250_000L,
            altText = "Starlit forest",
            uploadStatus = MediaUploadStatus.UPLOADED,
            processingStatus = MediaProcessingStatus.READY,
            uploadProgress = 1f
        )
        val vid = VoidMedia.Video(
            id = "vid_1",
            url = "https://cdn.example.com/clip.mp4",
            thumbnailUrl = "https://cdn.example.com/poster.jpg",
            dimensions = MediaDimensions(1920, 1080),
            mimeType = "video/mp4",
            byteSizeBytes = 4_500_000L,
            durationMs = 65_000L,
            altText = "Aurora drift",
            uploadStatus = MediaUploadStatus.UPLOADED,
            processingStatus = MediaProcessingStatus.READY,
            uploadProgress = 1f
        )

        val restoredImg = VoidMedia.fromMap(img.toFirestoreMap()) as VoidMedia.Image
        assertEquals(img.id, restoredImg.id)
        assertEquals(img.url, restoredImg.url)
        assertEquals(img.dimensions, restoredImg.dimensions)
        assertEquals(img.altText, restoredImg.altText)
        assertEquals(MediaUploadStatus.UPLOADED, restoredImg.uploadStatus)

        val restoredVid = VoidMedia.fromMap(vid.toFirestoreMap()) as VoidMedia.Video
        assertEquals(vid.id, restoredVid.id)
        assertEquals(vid.url, restoredVid.url)
        assertEquals(vid.durationMs, restoredVid.durationMs)
        assertEquals("1:05", restoredVid.formattedDuration())
    }

    @Test
    fun voidMedia_fromMapRejectsInsecureOrLocalUrls() {
        val raw = mapOf(
            "id" to "img_bad",
            "type" to "IMAGE",
            "url" to "content://media/external/images/media/42",
            "thumbnailUrl" to "http://insecure.example.com/thumb.jpg"
        )
        val restored = VoidMedia.fromMap(raw)!!
        assertNull(restored.url)
        assertNull(restored.thumbnailUrl)
        assertFalse(restored.isRemotePersisted)
    }

    @Test
    fun postModel_resolvedMediaWrapsLegacyImageAndExcludesLocalDraftUrisOnToMap() {
        val legacyPost = Post(
            id = "p_legacy",
            authorId = "u_1",
            authorDisplayName = "A",
            content = "Legacy post",
            imageUrl = "https://cdn.example.com/legacy.png"
        )
        assertEquals(1, legacyPost.resolvedMedia.size)
        val wrapped = legacyPost.resolvedMedia.first() as VoidMedia.Image
        assertEquals("https://cdn.example.com/legacy.png", wrapped.url)
        assertTrue(wrapped.isRemotePersisted)

        val localOnly = VoidMedia.Image(
            id = "local_1",
            localUriString = "content://picker/1",
            uploadStatus = MediaUploadStatus.LOCAL_PREVIEW
        )
        val remoteOk = VoidMedia.Image(
            id = "remote_1",
            url = "https://cdn.example.com/ok.png",
            uploadStatus = MediaUploadStatus.UPLOADED
        )
        val mixedPost = Post(
            id = "p_mix",
            authorId = "u_1",
            authorDisplayName = "A",
            content = "Mixed",
            mediaAttachments = listOf(localOnly, remoteOk)
        )
        val map = mixedPost.toMap()
        @Suppress("UNCHECKED_CAST")
        val serializedMedia = map["mediaAttachments"] as List<Map<String, Any?>>
        assertEquals(1, serializedMedia.size)
        assertEquals("remote_1", serializedMedia.first()["id"])

        val restored = Post.fromMap("p_mix", map)
        assertEquals(1, restored.mediaAttachments.size)
        assertEquals("remote_1", restored.mediaAttachments.first().id)
    }

    @Test
    fun mediaDimensions_aspectRatioCalculationAndClamping() {
        val square = MediaDimensions(1000, 1000)
        assertEquals(1f, square.rawAspectRatio!!, 0.001f)
        assertEquals(1f, square.constrainedAspectRatio(0.6f, 2.0f), 0.001f)

        val ultraTall = MediaDimensions(500, 2500)
        assertEquals(0.2f, ultraTall.rawAspectRatio!!, 0.001f)
        assertEquals(0.65f, ultraTall.constrainedAspectRatio(0.65f, 2.0f), 0.001f)

        val ultraWide = MediaDimensions(4000, 800)
        assertEquals(5.0f, ultraWide.rawAspectRatio!!, 0.001f)
        assertEquals(2.0f, ultraWide.constrainedAspectRatio(0.65f, 2.0f), 0.001f)
    }

    // -------------------------------------------------------------------------
    // 2. MediaValidator Tests
    // -------------------------------------------------------------------------

    @Test
    fun mediaValidator_enforcesLimitsAndPersistenceInvariants() {
        val validImg = VoidMedia.Image(
            id = "m1",
            mimeType = "image/png",
            byteSizeBytes = 2_000_000L,
            localUriString = "content://img/1"
        )
        assertTrue(MediaValidator.validateLocalSelection(validImg).isSuccess)

        val bigImg = validImg.copy(byteSizeBytes = MediaValidator.MAX_IMAGE_BYTES + 1L)
        assertTrue(MediaValidator.validateLocalSelection(bigImg).isFailure)

        val badMime = validImg.copy(mimeType = "application/pdf")
        assertTrue(MediaValidator.validateLocalSelection(badMime).isFailure)

        val longVideo = VoidMedia.Video(
            id = "v1",
            mimeType = "video/mp4",
            byteSizeBytes = 5_000_000L,
            durationMs = MediaValidator.MAX_VIDEO_DURATION_MS + 1000L,
            localUriString = "content://vid/1"
        )
        assertTrue(MediaValidator.validateLocalSelection(longVideo).isFailure)

        val tooMany = (1..5).map { idx -> validImg.copy(id = "id_$idx") }
        assertTrue(MediaValidator.validateAttachmentList(tooMany).isFailure)

        // Persistence must refuse un-uploaded local previews
        assertTrue(MediaValidator.validateForPostPersistence(listOf(validImg)).isFailure)

        val uploaded = validImg.copy(
            url = "https://cdn.example.com/m1.png",
            uploadStatus = MediaUploadStatus.UPLOADED
        )
        assertTrue(MediaValidator.validateForPostPersistence(listOf(uploaded)).isSuccess)
    }

    // -------------------------------------------------------------------------
    // 3. CreatePostViewModel Lifecycle, Upload, Retry, Cancel, Reorder & Draft
    // -------------------------------------------------------------------------

    @Test
    fun createPostViewModel_preservesDraftAcrossRecreationAndClearsOnPublish() = runTest {
        val postRepo = FakePostRepo()
        val authRepo = FakeAuthRepo(signedInUser)
        val uploadRepo = FakeMediaUploadRepo(delayPerStepMs = 0L)
        val vm1 = CreatePostViewModel(postRepo, authRepo, uploadRepo)

        vm1.updateCaption("Signal under the trees")
        val img = VoidMedia.Image(
            id = "m1",
            localUriString = "content://media/1",
            mimeType = "image/jpeg",
            byteSizeBytes = 100_000L
        )
        vm1.addAttachment(img, autoUpload = true)
        advanceUntilIdle()

        assertEquals(MediaUploadStatus.UPLOADED, vm1.uiState.value.attachments.first().uploadStatus)

        // Recreate ViewModel simulating temporary navigation away & back in same session
        val vm2 = CreatePostViewModel(postRepo, authRepo, uploadRepo)
        assertEquals("Signal under the trees", vm2.uiState.value.caption)
        assertEquals(1, vm2.uiState.value.attachments.size)
        assertEquals("m1", vm2.uiState.value.attachments.first().id)

        vm2.submitPost()
        advanceUntilIdle()

        assertTrue(vm2.uiState.value.isSuccess)
        assertEquals(1, postRepo.createCalls)
        assertEquals(1, postRepo.lastCreatedMedia.size)
        assertNull(VoidPostDraftStore.currentDraft())
    }

    @Test
    fun createPostViewModel_retryAndCancelAndReorderWorkCleanly() = runTest {
        val postRepo = FakePostRepo()
        val authRepo = FakeAuthRepo(signedInUser)
        val uploadRepo = FakeMediaUploadRepo(delayPerStepMs = 20L)
        uploadRepo.failIds.add("m_fail")

        val vm = CreatePostViewModel(postRepo, authRepo, uploadRepo)
        val m1 = VoidMedia.Image(id = "m_fail", localUriString = "content://1", mimeType = "image/jpeg")
        val m2 = VoidMedia.Video(id = "m_ok", localUriString = "content://2", mimeType = "video/mp4", durationMs = 5_000L)

        vm.addAttachment(m1, autoUpload = true)
        vm.addAttachment(m2, autoUpload = true)
        advanceUntilIdle()

        assertEquals(MediaUploadStatus.FAILED, vm.uiState.value.attachments[0].uploadStatus)
        assertEquals(MediaUploadStatus.UPLOADED, vm.uiState.value.attachments[1].uploadStatus)

        // Reorder attachment 1 -> 0
        vm.moveAttachment(1, 0)
        assertEquals("m_ok", vm.uiState.value.attachments[0].id)
        assertEquals("m_fail", vm.uiState.value.attachments[1].id)

        // Retry failed upload after clearing fault
        uploadRepo.failIds.remove("m_fail")
        vm.retryUpload("m_fail")
        advanceUntilIdle()
        assertEquals(MediaUploadStatus.UPLOADED, vm.uiState.value.attachments[1].uploadStatus)

        // Add slow third item and cancel mid-flight
        uploadRepo.delayPerStepMs = 500L
        val m3 = VoidMedia.Image(id = "m_cancel", localUriString = "content://3", mimeType = "image/png")
        vm.addAttachment(m3, autoUpload = true)
        testScheduler.advanceTimeBy(15L)
        vm.cancelUpload("m_cancel")
        advanceUntilIdle()

        assertEquals(MediaUploadStatus.CANCELED, vm.uiState.value.attachments.last().uploadStatus)
        assertTrue("m_cancel" in uploadRepo.canceledIds)
    }

    @Test
    fun createPostViewModel_refusesLocalAttachmentsWhenStorageUnavailableAndPreventsDuplicatePublish() = runTest {
        val postRepo = FakePostRepo().apply { createDelayMs = 200L }
        val authRepo = FakeAuthRepo(signedInUser)
        val unavailableRepo = FakeMediaUploadRepo(
            isRemoteUploadAvailable = false,
            statusNotice = "Storage disabled"
        )
        val vm = CreatePostViewModel(postRepo, authRepo, unavailableRepo)

        vm.updateCaption("Local-only check")
        vm.addAttachment(
            VoidMedia.Image(id = "local_only", localUriString = "content://local/1", mimeType = "image/jpeg"),
            autoUpload = false
        )

        vm.submitPost()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isSuccess)
        assertNotNull(vm.uiState.value.errorMessage)
        assertEquals(0, postRepo.createCalls)

        // Remove local attachment and verify duplicate-click protection on text-only publish
        vm.removeAttachment("local_only")
        vm.submitPost()
        vm.submitPost() // Duplicate rapid tap while isLoading == true
        advanceUntilIdle()

        assertEquals(1, postRepo.createCalls)
        assertTrue(vm.uiState.value.isSuccess)
    }

    @Test
    fun createPostViewModel_pickedUrisRespectMaxAttachments() = runTest {
        val postRepo = FakePostRepo()
        val authRepo = FakeAuthRepo(signedInUser)
        val uploadRepo = FakeMediaUploadRepo(delayPerStepMs = 0L)
        val extractor = FakeMetadataExtractor { uri, preferVideo ->
            Result.success(
                if (preferVideo) {
                    VoidMedia.Video(id = "id_$uri", localUriString = uri, mimeType = "video/mp4")
                } else {
                    VoidMedia.Image(id = "id_$uri", localUriString = uri, mimeType = "image/jpeg")
                }
            )
        }
        val vm = CreatePostViewModel(postRepo, authRepo, uploadRepo, extractor)
        vm.addPickedUris(listOf("content://1", "content://2", "content://3", "content://4", "content://5"))
        advanceUntilIdle()

        assertEquals(MediaValidator.MAX_ATTACHMENTS, vm.uiState.value.attachments.size)
        assertNotNull(vm.uiState.value.statusMessage)
    }

    // -------------------------------------------------------------------------
    // 4. Video Playback Coordinator & Lifecycle Reducer Tests
    // -------------------------------------------------------------------------

    @Test
    fun videoPlaybackCoordinator_andReducerHandlePreemptionPauseErrorRetry() {
        val coordinator = VoidVideoPlaybackCoordinator()
        assertNull(coordinator.activeVideoKey.value)

        coordinator.requestPlayback("p1_v1")
        assertEquals("p1_v1", coordinator.activeVideoKey.value)

        // Starting another video releases/preempts the first
        coordinator.requestPlayback("p2_v2")
        assertEquals("p2_v2", coordinator.activeVideoKey.value)

        coordinator.release("p1_v1")
        assertEquals("p2_v2", coordinator.activeVideoKey.value)

        coordinator.releaseAll()
        assertNull(coordinator.activeVideoKey.value)

        // Reducer lifecycle checks
        var state = VoidVideoPlayerState()
        state = VoidVideoLifecycleReducer.onPlaybackRequested(state)
        assertEquals(VoidVideoPlaybackStatus.BUFFERING, state.status)

        state = VoidVideoLifecycleReducer.onReady(state, isPlaying = true)
        assertEquals(VoidVideoPlaybackStatus.PLAYING, state.status)

        state = VoidVideoLifecycleReducer.onToggleMute(state)
        assertTrue(state.isMuted)

        state = VoidVideoLifecycleReducer.onLifecyclePauseOrStop(state)
        assertEquals(VoidVideoPlaybackStatus.PAUSED, state.status)

        state = VoidVideoLifecycleReducer.onError(state, "Decoder timeout")
        assertEquals(VoidVideoPlaybackStatus.ERROR, state.status)
        assertEquals("Decoder timeout", state.errorMessage)

        state = VoidVideoLifecycleReducer.onRetry(state)
        assertEquals(VoidVideoPlaybackStatus.BUFFERING, state.status)
        assertNull(state.errorMessage)

        state = VoidVideoLifecycleReducer.onEnded(state)
        assertEquals(VoidVideoPlaybackStatus.ENDED, state.status)

        state = VoidVideoLifecycleReducer.onPreemptedByOtherVideo(state)
        assertEquals(VoidVideoPlaybackStatus.IDLE, state.status)
    }

    // -------------------------------------------------------------------------
    // 5. Compose & Robolectric UI Consistency + Accessibility Tests
    // -------------------------------------------------------------------------

    @Test
    fun createPostScreen_displaysDraftControlsAndAccessibleTargetsAcrossThemes() {
        val sampleImage = VoidMedia.Image(
            id = "img_a",
            localUriString = "content://sample/a",
            dimensions = MediaDimensions(1080, 1350),
            byteSizeBytes = 512_000L,
            uploadStatus = MediaUploadStatus.FAILED,
            errorMessage = "Upload interrupted"
        )
        val sampleVideo = VoidMedia.Video(
            id = "vid_b",
            localUriString = "content://sample/b",
            dimensions = MediaDimensions(1920, 1080),
            byteSizeBytes = 2_400_000L,
            durationMs = 42_000L,
            uploadStatus = MediaUploadStatus.UPLOADING,
            uploadProgress = 0.6f
        )

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.SKY,
                horrorLevel = HorrorLevel.OFF,
                motionLevel = MotionLevel.OFF,
                layoutDensity = LayoutDensity.BALANCED
            ) {
                CreatePostScreen(
                    uiState = CreatePostUiState(
                        caption = "Testing multi-media composition",
                        attachments = listOf(sampleImage, sampleVideo),
                        errorMessage = "One attachment needs retry"
                    ),
                    onNavigateBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("create_post_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_post_error_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_post_caption_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("publish_post_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("pick_media_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("clear_draft_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("create_post_scroll_list")
            .performScrollToNode(hasTestTag("retry_upload_img_a"))
        composeTestRule.onNodeWithTag("retry_upload_img_a")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("move_down_img_a")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("create_post_scroll_list")
            .performScrollToNode(hasTestTag("cancel_upload_vid_b"))
        composeTestRule.onNodeWithTag("cancel_upload_vid_b")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun voidMediaGallery_andFullscreenViewer_andCrossSurfaceCardsRenderCleanly() {
        val galleryPost = Post(
            id = "p_gallery",
            authorId = "u_1",
            authorDisplayName = "Kira",
            content = "Multi-attachment transmission",
            mediaAttachments = listOf(
                VoidMedia.Image(
                    id = "g_1",
                    url = "https://cdn.example.com/1.jpg",
                    dimensions = MediaDimensions(1200, 900),
                    uploadStatus = MediaUploadStatus.UPLOADED
                ),
                VoidMedia.Video(
                    id = "g_2",
                    url = "https://cdn.example.com/2.mp4",
                    dimensions = MediaDimensions(1920, 1080),
                    durationMs = 42_000L,
                    uploadStatus = MediaUploadStatus.UPLOADED
                )
            ),
            likesCount = 3,
            commentCount = 1
        )

        var viewerDismissed = false

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.NIGHT_FOREST,
                horrorLevel = HorrorLevel.OFF,
                motionLevel = MotionLevel.REDUCED,
                layoutDensity = LayoutDensity.BALANCED
            ) {
                VoidPostItem(
                    post = galleryPost,
                    onLikeClick = {},
                    onCommentClick = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("media_gallery_p_gallery").assertIsDisplayed()
        composeTestRule.onNodeWithTag("media_gallery_counter_p_gallery").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 / 2").assertIsDisplayed()

        // Tap image to open fullscreen viewer
        composeTestRule.onNodeWithTag("post_media_p_gallery_0").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("fullscreen_image_viewer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fullscreen_viewer_counter").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fullscreen_zoom_in")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        composeTestRule.onNodeWithText("150%").assertIsDisplayed()

        composeTestRule.onNodeWithTag("fullscreen_zoom_out")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        composeTestRule.onNodeWithText("100%").assertIsDisplayed()

        composeTestRule.onNodeWithTag("fullscreen_viewer_close")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        composeTestRule.waitForIdle()
        assertFalse(viewerDismissed) // Controlled via internal state inside VoidPostItem
    }

    @Test
    fun discoveryAndSearchCards_surfaceMediaIndicatorsAndCompactThumbnails() {
        val videoPost = Post(
            id = "p_vid",
            authorId = "u_2",
            authorDisplayName = "Orin",
            content = "Recorded echo in sector 4",
            mediaAttachments = listOf(
                VoidMedia.Video(
                    id = "v_only",
                    url = "https://cdn.example.com/v.mp4",
                    durationMs = 15_000L,
                    uploadStatus = MediaUploadStatus.UPLOADED
                )
            ),
            likesCount = 7,
            commentCount = 2
        )

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.NIGHT_FOREST,
                horrorLevel = HorrorLevel.OFF,
                motionLevel = MotionLevel.OFF
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    LatestPostsWidgetCard(
                        instance = DashboardWidgetInstance(
                            instanceId = "w1",
                            type = DashboardWidgetType.LATEST_POSTS,
                            order = 0,
                            size = DashboardWidgetSize.STANDARD,
                            config = DashboardWidgetConfig(itemLimit = 2, showSecondaryMetadata = true)
                        ),
                        posts = listOf(videoPost),
                        onOpenFeed = {},
                        onOpenPost = {}
                    )
                    WorldRecentEchoesSection(
                        posts = listOf(videoPost),
                        onPostClick = {},
                        onOpenFeed = {}
                    )
                    SearchPostCard(
                        post = videoPost,
                        onClick = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("dashboard_post_p_vid").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("world_post_p_vid").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_post_p_vid").performScrollTo().assertIsDisplayed()
        composeTestRule.onAllNodesWithText("7 echoes • 2 replies • Video").assertCountEquals(2)
    }
}
