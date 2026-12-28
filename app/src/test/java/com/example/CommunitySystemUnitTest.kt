package com.example

import com.example.feature.community.CommunityFilter
import com.example.feature.community.CommunityHubViewModel
import com.example.feature.community.CommunityDetailViewModel
import com.example.feature.community.model.CommunityMembershipStatus
import com.example.feature.community.model.CommunityRole
import com.example.feature.community.model.CommunityType
import com.example.feature.community.repository.LocalCommunityRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CommunitySystemUnitTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun communityRepository_initializesPredefinedCommunities() = runTest {
        val repository = LocalCommunityRepository()
        val communities = repository.getCommunities().first()

        assertTrue(communities.size >= 4)
        val sentinels = communities.firstOrNull { it.id == "void-sentinels" }
        assertNotNull(sentinels)
        assertEquals("c/void-sentinels", sentinels?.handle)
        assertEquals(CommunityType.PUBLIC_COMMUNITY, sentinels?.type)

        val eclipse = communities.firstOrNull { it.id == "order-of-eclipse" }
        assertNotNull(eclipse)
        assertEquals(CommunityType.PRIVATE_GROUP, eclipse?.type)
    }

    @Test
    fun communityRepository_joinAndLeaveFlow() = runTest {
        val repository = LocalCommunityRepository()
        val userId = "test_user_alpha"
        val commId = "void-sentinels"

        val initial = repository.getCommunity(commId).first()
        assertNotNull(initial)
        val initialCount = initial!!.memberCount

        // 1. Join
        val joinResult = repository.joinCommunity(commId, userId)
        assertTrue(joinResult.isSuccess)

        val joined = repository.getCommunity(commId).first()
        assertTrue(joined!!.isMember)
        assertEquals(CommunityMembershipStatus.JOINED, joined.membershipStatus)
        assertEquals(initialCount + 1, joined.memberCount)

        // 2. Leave
        val leaveResult = repository.leaveCommunity(commId, userId)
        assertTrue(leaveResult.isSuccess)

        val left = repository.getCommunity(commId).first()
        assertFalse(left!!.isMember)
        assertEquals(CommunityMembershipStatus.NOT_MEMBER, left.membershipStatus)
        assertEquals(initialCount, left.memberCount)
    }

    @Test
    fun communityRepository_privateGroupRequestFlow() = runTest {
        val repository = LocalCommunityRepository()
        val userId = "test_user_private"
        val commId = "order-of-eclipse"

        val initial = repository.getCommunity(commId).first()
        assertEquals(CommunityType.PRIVATE_GROUP, initial!!.type)
        assertEquals(CommunityMembershipStatus.NOT_MEMBER, initial.membershipStatus)

        // Request Access
        val reqResult = repository.requestJoinPrivateGroup(commId, userId)
        assertTrue(reqResult.isSuccess)

        val requested = repository.getCommunity(commId).first()
        assertEquals(CommunityMembershipStatus.PENDING_APPROVAL, requested!!.membershipStatus)
        assertFalse(requested.isMember)
    }

    @Test
    fun communityHubViewModel_filteringAndSearch() = runTest {
        val repository = LocalCommunityRepository()
        val viewModel = CommunityHubViewModel("test_user_hub", repository)

        // Initial all
        assertEquals(4, viewModel.getFilteredCommunities().size)

        // Filter Public
        viewModel.selectFilter(CommunityFilter.PUBLIC)
        val publicList = viewModel.getFilteredCommunities()
        assertEquals(3, publicList.size)
        assertTrue(publicList.all { it.type == CommunityType.PUBLIC_COMMUNITY })

        // Filter Private
        viewModel.selectFilter(CommunityFilter.PRIVATE)
        val privateList = viewModel.getFilteredCommunities()
        assertEquals(1, privateList.size)
        assertEquals("order-of-eclipse", privateList.first().id)

        // Reset filter and search by keyword
        viewModel.selectFilter(CommunityFilter.ALL)
        viewModel.updateSearchQuery("forge")
        val searchList = viewModel.getFilteredCommunities()
        assertEquals(1, searchList.size)
        assertEquals("quantum-forge", searchList.first().id)
    }

    @Test
    fun communityDetailViewModel_tabSelectionAndModerationRole() = runTest {
        val repository = LocalCommunityRepository()
        // Founder user in void-sentinels is u_sentinel_1
        val modViewModel = CommunityDetailViewModel("void-sentinels", "u_sentinel_1", repository)

        assertEquals(0, modViewModel.uiState.value.selectedTab)
        assertTrue(modViewModel.uiState.value.isModerator)

        modViewModel.selectTab(2) // MEMBERS tab
        assertEquals(2, modViewModel.uiState.value.selectedTab)

        // Ordinary visitor user
        val visitorViewModel = CommunityDetailViewModel("void-sentinels", "random_visitor_99", repository)
        assertFalse(visitorViewModel.uiState.value.isModerator)
    }
}
