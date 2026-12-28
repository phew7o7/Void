package com.example.feature.community.repository

import com.example.domain.model.Comment
import com.example.domain.model.CommentValidator
import com.example.domain.model.Post
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityMember
import com.example.feature.community.model.CommunityMembershipStatus
import com.example.feature.community.model.CommunityRole
import com.example.feature.community.model.CommunityRule
import com.example.feature.community.model.CommunityType
import com.example.feature.profile.components.AvatarShape
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

class LocalCommunityRepository : CommunityRepository {

    private val initialCommunities = listOf(
        Community(
            id = "void-sentinels",
            name = "VOID Sentinels",
            handle = "c/void-sentinels",
            tagline = "Guardians of spatial integrity and vessel harmonics.",
            description = "The central enclave for voyagers attuned to defense, structural patrol, and cooperative vessel calibration across deep expanse sectors.",
            type = CommunityType.PUBLIC_COMMUNITY,
            memberCount = 1420L,
            activeVoyagersCount = 56L,
            avatarGlyph = "⚔",
            accentColor = 0xFF00E5FF,
            rules = listOf(
                CommunityRule("r1", 1, "Maintain Signal Integrity", "No spamming frequencies, off-frequency advertisements, or unauthorized transmission echoes."),
                CommunityRule("r2", 2, "Respect Sentinel Ranks", "Honor attunement protocols and assist newly materialized voyagers during first materialization."),
                CommunityRule("r3", 3, "No Void Anomaly Exploits", "Report dimensional boundary rifts immediately to moderators instead of exploiting signal breaches.")
            )
        ),
        Community(
            id = "astral-cartography",
            name = "Astral Cartography",
            handle = "c/astral-cartography",
            tagline = "Mapping rift coordinates and celestial currents.",
            description = "A collaborative circle of navigators recording sector boundaries, cosmic nodes, and anomalous gravity wells throughout the VOID architecture.",
            type = CommunityType.PUBLIC_COMMUNITY,
            memberCount = 890L,
            activeVoyagersCount = 31L,
            avatarGlyph = "◈",
            accentColor = 0xFFD500F9,
            rules = listOf(
                CommunityRule("r1", 1, "Verify Vector Coordinates", "All shared telemetry points must include sector verification before logging."),
                CommunityRule("r2", 2, "Open Planetary Commons", "Public navigational cartography is shared freely for all attuned travelers.")
            )
        ),
        Community(
            id = "order-of-eclipse",
            name = "Order of Eclipse",
            handle = "c/order-of-eclipse",
            tagline = "High-attunement circle exploring esoteric spatial theories.",
            description = "A private, confidential enclave dedicated to classified resonance frequencies, singularity meditation, and high-level attunement experiments.",
            type = CommunityType.PRIVATE_GROUP,
            memberCount = 142L,
            activeVoyagersCount = 18L,
            avatarGlyph = "☾",
            accentColor = 0xFFFFAB00,
            rules = listOf(
                CommunityRule("r1", 1, "Confidentiality of Transmission", "Transmissions within the Order remain within the Order. No external echoing."),
                CommunityRule("r2", 2, "Vouched Attunement", "New initiates must be vetted and verified before full frequency access is granted.")
            )
        ),
        Community(
            id = "quantum-forge",
            name = "Quantum Forge",
            handle = "c/quantum-forge",
            tagline = "3D Vessel crafting, topology, and procedural geometry.",
            description = "Designers and architects sharing 3D vessel parameter configurations, procedural shaders, and polygonal sculpting techniques.",
            type = CommunityType.PUBLIC_COMMUNITY,
            memberCount = 2150L,
            activeVoyagersCount = 74L,
            avatarGlyph = "✦",
            accentColor = 0xFF00E676,
            rules = listOf(
                CommunityRule("r1", 1, "Constructive Vessel Critique", "Provide respectful architectural feedback on fellow voyagers' 3D forms."),
                CommunityRule("r2", 2, "Share Parameter Recipes", "When sharing a custom vessel, describe the continuous sliders used.")
            )
        )
    )

    private val communitiesFlow = MutableStateFlow(initialCommunities)

    private val membersMap = mapOf(
        "void-sentinels" to listOf(
            CommunityMember("u_sentinel_1", "Commander Kael", CommunityRole.FOUNDER, avatarShape = AvatarShape.HEXAGON),
            CommunityMember("u_sentinel_2", "Aura Warden", CommunityRole.MODERATOR, avatarShape = AvatarShape.PENTAGON),
            CommunityMember("u_sentinel_3", "Drift Navigator", CommunityRole.MEMBER, avatarShape = AvatarShape.CIRCLE)
        ),
        "astral-cartography" to listOf(
            CommunityMember("u_astro_1", "Starlight Scribe", CommunityRole.FOUNDER, avatarShape = AvatarShape.STAR),
            CommunityMember("u_astro_2", "Rift Seeker", CommunityRole.MEMBER, avatarShape = AvatarShape.HEXAGON)
        ),
        "order-of-eclipse" to listOf(
            CommunityMember("u_eclipse_1", "Archon Vane", CommunityRole.FOUNDER, avatarShape = AvatarShape.HEXAGON),
            CommunityMember("u_eclipse_2", "Eclipse Prior", CommunityRole.MODERATOR, avatarShape = AvatarShape.PENTAGON)
        ),
        "quantum-forge" to listOf(
            CommunityMember("u_forge_1", "Polygonal Meister", CommunityRole.FOUNDER, avatarShape = AvatarShape.ROUNDED_SQUARE),
            CommunityMember("u_forge_2", "Topology Prime", CommunityRole.MODERATOR, avatarShape = AvatarShape.HEXAGON)
        )
    )

    private val postsFlow = MutableStateFlow(
        mapOf(
            "void-sentinels" to listOf(
                Post(
                    id = "p_s1",
                    authorId = "u_sentinel_1",
                    authorDisplayName = "Commander Kael",
                    content = "Sector 7 perimeter integrity restored. All beacons emitting steady cyan pulse.",
                    createdAt = System.currentTimeMillis() - 3600000,
                    likesCount = 14,
                    commentCount = 2
                ),
                Post(
                    id = "p_s2",
                    authorId = "u_sentinel_2",
                    authorDisplayName = "Aura Warden",
                    content = "Reminder: Joint sentinel patrol scheduled at solar zenith.",
                    createdAt = System.currentTimeMillis() - 7200000,
                    likesCount = 9,
                    commentCount = 1
                )
            ),
            "astral-cartography" to listOf(
                Post(
                    id = "p_a1",
                    authorId = "u_astro_1",
                    authorDisplayName = "Starlight Scribe",
                    content = "New spatial coordinates mapped near the Event Horizon rift. Coordinates: [34.92, -118.04, 12.5].",
                    createdAt = System.currentTimeMillis() - 4800000,
                    likesCount = 22,
                    commentCount = 1
                )
            ),
            "order-of-eclipse" to listOf(
                Post(
                    id = "p_e1",
                    authorId = "u_eclipse_1",
                    authorDisplayName = "Archon Vane",
                    content = "Singularity harmonic test succeeded in inner sanctuary chamber.",
                    createdAt = System.currentTimeMillis() - 1800000,
                    likesCount = 31,
                    commentCount = 1
                )
            ),
            "quantum-forge" to listOf(
                Post(
                    id = "p_q1",
                    authorId = "u_forge_1",
                    authorDisplayName = "Polygonal Meister",
                    content = "Exploring new 4-arm crystalline vessel architectures. High torso depth enhances levitation equilibrium.",
                    createdAt = System.currentTimeMillis() - 1200000,
                    likesCount = 45,
                    commentCount = 1
                )
            )
        )
    )

    private val commentsFlow = MutableStateFlow(
        mapOf(
            "p_s1" to listOf(
                Comment(
                    id = "c_s1_1",
                    postId = "p_s1",
                    parentCommentId = null,
                    authorId = "u_sentinel_2",
                    authorDisplayName = "Aura Warden",
                    content = "Telemetry confirmed from watchtower two. Signal resonance holding.",
                    createdAt = System.currentTimeMillis() - 3000000
                ),
                Comment(
                    id = "c_s1_2",
                    postId = "p_s1",
                    parentCommentId = "c_s1_1",
                    authorId = "u_sentinel_3",
                    authorDisplayName = "Drift Navigator",
                    content = "Appreciate the fast stabilization!",
                    createdAt = System.currentTimeMillis() - 2400000
                )
            ),
            "p_s2" to listOf(
                Comment(
                    id = "c_s2_1",
                    postId = "p_s2",
                    parentCommentId = null,
                    authorId = "u_sentinel_3",
                    authorDisplayName = "Drift Navigator",
                    content = "Will sync beacons prior to zenith departure.",
                    createdAt = System.currentTimeMillis() - 6000000
                )
            ),
            "p_a1" to listOf(
                Comment(
                    id = "c_a1_1",
                    postId = "p_a1",
                    parentCommentId = null,
                    authorId = "u_astro_2",
                    authorDisplayName = "Rift Seeker",
                    content = "Logging these vectors into the shared atlas.",
                    createdAt = System.currentTimeMillis() - 4000000
                )
            ),
            "p_e1" to listOf(
                Comment(
                    id = "c_e1_1",
                    postId = "p_e1",
                    parentCommentId = null,
                    authorId = "u_eclipse_2",
                    authorDisplayName = "Eclipse Prior",
                    content = "Frequency phase remained stable inside the inner chamber.",
                    createdAt = System.currentTimeMillis() - 1500000
                )
            ),
            "p_q1" to listOf(
                Comment(
                    id = "c_q1_1",
                    postId = "p_q1",
                    parentCommentId = null,
                    authorId = "u_forge_2",
                    authorDisplayName = "Topology Prime",
                    content = "Try pairing high torso depth with subtle limb taper for clean silhouettes.",
                    createdAt = System.currentTimeMillis() - 900000
                )
            )
        )
    )

    private fun isAccessible(community: Community?): Boolean {
        if (community == null) return false
        return community.type != CommunityType.PRIVATE_GROUP || community.isMember
    }

    override fun getCommunities(): Flow<List<Community>> = communitiesFlow.asStateFlow()

    override fun getCommunity(id: String): Flow<Community?> {
        return communitiesFlow.map { list -> list.firstOrNull { it.id == id } }
    }

    override fun getCommunityPosts(communityId: String): Flow<List<Post>> {
        return combine(communitiesFlow, postsFlow) { communities, map ->
            val comm = communities.firstOrNull { it.id == communityId }
            if (!isAccessible(comm)) {
                emptyList()
            } else {
                map[communityId] ?: emptyList()
            }
        }
    }

    override fun getCommunityMembers(communityId: String): Flow<List<CommunityMember>> {
        return communitiesFlow.map { communities ->
            val comm = communities.firstOrNull { it.id == communityId }
            if (!isAccessible(comm)) emptyList() else (membersMap[communityId] ?: emptyList())
        }
    }

    override fun observeCommunityPost(communityId: String, postId: String): Flow<Post?> {
        return combine(communitiesFlow, postsFlow) { communities, map ->
            val comm = communities.firstOrNull { it.id == communityId }
            if (!isAccessible(comm)) {
                null
            } else {
                map[communityId]?.firstOrNull { it.id == postId }
            }
        }
    }

    override fun getCommunityPostComments(communityId: String, postId: String): Flow<Result<List<Comment>>> {
        return combine(communitiesFlow, commentsFlow) { communities, map ->
            val comm = communities.firstOrNull { it.id == communityId }
            if (comm == null) {
                Result.failure(IllegalArgumentException("Community not found."))
            } else if (!isAccessible(comm)) {
                Result.failure(SecurityException("Private enclave access required to view transmissions."))
            } else {
                Result.success(map[postId] ?: emptyList())
            }
        }
    }

    override suspend fun toggleLikeCommunityPost(communityId: String, postId: String, userId: String): Result<Unit> {
        val comm = communitiesFlow.value.firstOrNull { it.id == communityId }
            ?: return Result.failure(IllegalArgumentException("Community not found."))
        if (!isAccessible(comm)) {
            return Result.failure(SecurityException("Private enclave access required."))
        }
        val currentMap = postsFlow.value.toMutableMap()
        val list = currentMap[communityId]?.toMutableList()
            ?: return Result.failure(IllegalArgumentException("Post not found in community."))
        val idx = list.indexOfFirst { it.id == postId }
        if (idx == -1) return Result.failure(IllegalArgumentException("Post not found."))

        val post = list[idx]
        val nextLiked = !post.isLiked
        val nextCount = if (nextLiked) post.likesCount + 1 else (post.likesCount - 1).coerceAtLeast(0L)
        list[idx] = post.copy(isLiked = nextLiked, likesCount = nextCount)
        currentMap[communityId] = list
        postsFlow.value = currentMap
        return Result.success(Unit)
    }

    override suspend fun createCommunityPostComment(
        communityId: String,
        postId: String,
        authorId: String,
        authorDisplayName: String,
        content: String,
        parentCommentId: String?
    ): Result<Comment> {
        val comm = communitiesFlow.value.firstOrNull { it.id == communityId }
            ?: return Result.failure(IllegalArgumentException("Community not found."))
        if (!isAccessible(comm)) {
            return Result.failure(SecurityException("Private enclave access required."))
        }

        val validation = CommentValidator.validateContent(content)
        if (validation.isFailure) {
            return Result.failure(validation.exceptionOrNull() ?: IllegalArgumentException("Invalid comment."))
        }
        val cleanContent = validation.getOrThrow()

        val existingComments = commentsFlow.value[postId] ?: emptyList()
        if (!parentCommentId.isNullOrBlank()) {
            val parent = existingComments.firstOrNull { it.id == parentCommentId }
                ?: return Result.failure(IllegalArgumentException("Parent comment not found."))
            if (parent.parentCommentId != null) {
                return Result.failure(IllegalArgumentException("Replies support 1 nesting level only."))
            }
        }

        val newComment = Comment(
            id = "c_${UUID.randomUUID()}",
            postId = postId,
            parentCommentId = parentCommentId?.takeIf { it.isNotBlank() },
            authorId = authorId,
            authorDisplayName = authorDisplayName,
            content = cleanContent,
            createdAt = System.currentTimeMillis()
        )

        val updatedCommentsMap = commentsFlow.value.toMutableMap()
        updatedCommentsMap[postId] = existingComments + newComment
        commentsFlow.value = updatedCommentsMap

        val updatedPostsMap = postsFlow.value.toMutableMap()
        val commPosts = updatedPostsMap[communityId]?.map { post ->
            if (post.id == postId) post.copy(commentCount = post.commentCount + 1) else post
        }
        if (commPosts != null) {
            updatedPostsMap[communityId] = commPosts
            postsFlow.value = updatedPostsMap
        }

        return Result.success(newComment)
    }

    override suspend fun joinCommunity(communityId: String, userId: String): Result<Unit> {
        val currentList = communitiesFlow.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == communityId }
        if (index != -1) {
            val c = currentList[index]
            currentList[index] = c.copy(
                isMember = true,
                membershipStatus = CommunityMembershipStatus.JOINED,
                memberCount = c.memberCount + 1
            )
            communitiesFlow.value = currentList
        }
        return Result.success(Unit)
    }

    override suspend fun leaveCommunity(communityId: String, userId: String): Result<Unit> {
        val currentList = communitiesFlow.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == communityId }
        if (index != -1) {
            val c = currentList[index]
            currentList[index] = c.copy(
                isMember = false,
                membershipStatus = CommunityMembershipStatus.NOT_MEMBER,
                memberCount = (c.memberCount - 1).coerceAtLeast(0)
            )
            communitiesFlow.value = currentList
        }
        return Result.success(Unit)
    }

    override suspend fun requestJoinPrivateGroup(communityId: String, userId: String): Result<Unit> {
        val currentList = communitiesFlow.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == communityId }
        if (index != -1) {
            val c = currentList[index]
            currentList[index] = c.copy(
                membershipStatus = CommunityMembershipStatus.PENDING_APPROVAL
            )
            communitiesFlow.value = currentList
        }
        return Result.success(Unit)
    }

    companion object {
        val instance: LocalCommunityRepository by lazy { LocalCommunityRepository() }
    }
}
