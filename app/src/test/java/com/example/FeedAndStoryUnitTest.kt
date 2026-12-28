package com.example

import com.example.domain.model.StoryItem
import com.example.domain.model.UserStoryGroup
import com.example.feature.feed.FeedUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedAndStoryUnitTest {

    @Test
    fun storyItem_instantiatesWithExpectedDefaults() {
        val now = System.currentTimeMillis()
        val story = StoryItem(
            id = "s-1",
            authorId = "u-1",
            authorDisplayName = "Traveler",
            text = "An echo into the stream",
            createdAt = now
        )

        assertEquals("s-1", story.id)
        assertEquals("u-1", story.authorId)
        assertEquals("Traveler", story.authorDisplayName)
        assertEquals("An echo into the stream", story.text)
        assertNull(story.mediaUrl)
        assertFalse(story.isViewed)
        assertEquals(now, story.createdAt)
    }

    @Test
    fun userStoryGroup_detectsUnviewedStoriesCorrectly() {
        val story1 = StoryItem(id = "1", authorId = "u1", authorDisplayName = "User 1", isViewed = true)
        val story2 = StoryItem(id = "2", authorId = "u1", authorDisplayName = "User 1", isViewed = false)

        val groupWithUnviewed = UserStoryGroup(
            authorId = "u1",
            authorDisplayName = "User 1",
            stories = listOf(story1, story2)
        )
        assertTrue(groupWithUnviewed.hasUnviewedStories)

        val groupAllViewed = UserStoryGroup(
            authorId = "u1",
            authorDisplayName = "User 1",
            stories = listOf(story1, story2.copy(isViewed = true))
        )
        assertFalse(groupAllViewed.hasUnviewedStories)

        val emptyGroup = UserStoryGroup(
            authorId = "u1",
            authorDisplayName = "User 1",
            stories = emptyList()
        )
        assertFalse(emptyGroup.hasUnviewedStories)
    }

    @Test
    fun userStoryGroup_latestStoryResolution() {
        val storyOld = StoryItem(id = "1", authorId = "u1", authorDisplayName = "User 1", createdAt = 100L)
        val storyNew = StoryItem(id = "2", authorId = "u1", authorDisplayName = "User 1", createdAt = 500L)
        val storyMid = StoryItem(id = "3", authorId = "u1", authorDisplayName = "User 1", createdAt = 300L)

        val group = UserStoryGroup(
            authorId = "u1",
            authorDisplayName = "User 1",
            stories = listOf(storyOld, storyNew, storyMid)
        )

        val latest = group.latestStory
        assertNotNull(latest)
        assertEquals("2", latest?.id)
        assertEquals(500L, latest?.createdAt)
    }

    @Test
    fun feedUiState_defaultValuesArePreserved() {
        val state = FeedUiState()
        assertTrue(state.posts.isEmpty())
        assertTrue(state.isLoading)
        assertFalse(state.isRefreshing)
        assertNull(state.errorMessage)
        assertTrue(state.storyGroups.isEmpty())
    }

    @Test
    fun feedUiState_supportsStoriesAndRefreshingState() {
        val group = UserStoryGroup(
            authorId = "test_user",
            authorDisplayName = "Tester",
            isCurrentUser = true,
            stories = listOf(StoryItem(id = "s-100", authorId = "test_user", authorDisplayName = "Tester", text = "Hi"))
        )

        val state = FeedUiState(
            posts = emptyList(),
            isLoading = false,
            isRefreshing = true,
            errorMessage = null,
            storyGroups = listOf(group)
        )

        assertFalse(state.isLoading)
        assertTrue(state.isRefreshing)
        assertEquals(1, state.storyGroups.size)
        assertTrue(state.storyGroups.first().isCurrentUser)
        assertEquals("s-100", state.storyGroups.first().stories.first().id)
    }
}
