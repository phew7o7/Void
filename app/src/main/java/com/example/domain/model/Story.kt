package com.example.domain.model

/**
 * Domain model representing a single momentary Story item in VOID.
 */
data class StoryItem(
    val id: String,
    val authorId: String,
    val authorDisplayName: String,
    val authorAvatarUrl: String? = null,
    val mediaUrl: String? = null,
    val text: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isViewed: Boolean = false
)

/**
 * Group of stories belonging to a single user in the VOID ecosystem.
 */
data class UserStoryGroup(
    val authorId: String,
    val authorDisplayName: String,
    val authorAvatarUrl: String? = null,
    val isCurrentUser: Boolean = false,
    val stories: List<StoryItem> = emptyList()
) {
    val hasUnviewedStories: Boolean
        get() = stories.any { !it.isViewed }

    val latestStory: StoryItem?
        get() = stories.maxByOrNull { it.createdAt }
}
