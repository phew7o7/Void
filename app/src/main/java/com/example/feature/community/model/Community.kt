package com.example.feature.community.model

import androidx.compose.runtime.Immutable
import com.example.feature.profile.components.AvatarShape

enum class CommunityType {
    PUBLIC_COMMUNITY,
    PRIVATE_GROUP
}

enum class CommunityRole {
    FOUNDER,
    MODERATOR,
    MEMBER,
    VISITOR
}

enum class CommunityMembershipStatus {
    NOT_MEMBER,
    JOINED,
    PENDING_APPROVAL
}

@Immutable
data class CommunityRule(
    val id: String,
    val order: Int,
    val title: String,
    val description: String
)

@Immutable
data class CommunityMember(
    val userId: String,
    val displayName: String,
    val role: CommunityRole = CommunityRole.MEMBER,
    val joinedAt: Long = System.currentTimeMillis(),
    val avatarShape: AvatarShape = AvatarShape.HEXAGON
)

@Immutable
data class Community(
    val id: String,
    val name: String,
    val handle: String, // e.g. "c/void-sentinels"
    val tagline: String,
    val description: String,
    val type: CommunityType = CommunityType.PUBLIC_COMMUNITY,
    val memberCount: Long = 0L,
    val activeVoyagersCount: Long = 0L,
    val rules: List<CommunityRule> = emptyList(),
    val avatarGlyph: String = "✦",
    val accentColor: Long = 0xFF00E5FF,
    val isMember: Boolean = false,
    val userRole: CommunityRole = CommunityRole.VISITOR,
    val membershipStatus: CommunityMembershipStatus = CommunityMembershipStatus.NOT_MEMBER,
    val createdAt: Long = System.currentTimeMillis()
)
