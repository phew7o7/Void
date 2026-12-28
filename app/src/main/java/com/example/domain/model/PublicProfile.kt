package com.example.domain.model

import java.util.Locale

data class PublicProfile(
    val uid: String,
    val displayName: String,
    val displayNameLowercase: String = displayName.lowercase(Locale.ROOT),
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val isFollowing: Boolean = false,
    val handle: String? = null,
    val bio: String? = null
) {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "uid" to uid,
            "displayName" to displayName,
            "displayNameLowercase" to displayNameLowercase,
            "followersCount" to followersCount,
            "followingCount" to followingCount
        )
    }

    companion object {
        fun fromMap(uid: String, map: Map<String, Any?>, isFollowing: Boolean = false): PublicProfile {
            val displayName = map["displayName"] as? String ?: ""
            val rawHandle = (map["handle"] as? String)?.trim()?.takeIf { it.isNotBlank() }
            val rawBio = (map["bio"] as? String)?.trim()?.takeIf { it.isNotBlank() }
            return PublicProfile(
                uid = uid,
                displayName = displayName,
                displayNameLowercase = map["displayNameLowercase"] as? String ?: displayName.lowercase(Locale.ROOT),
                followersCount = (map["followersCount"] as? Number)?.toLong() ?: 0L,
                followingCount = (map["followingCount"] as? Number)?.toLong() ?: 0L,
                isFollowing = isFollowing,
                handle = rawHandle,
                bio = rawBio
            )
        }
    }
}

data class PublicProfileSearchPage(
    val users: List<PublicProfile> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false
)
