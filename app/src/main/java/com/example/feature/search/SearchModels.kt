package com.example.feature.search

import androidx.compose.runtime.Immutable
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidModule
import com.example.core.ui.module.VoidModuleRegistry
import com.example.domain.model.Post
import com.example.domain.model.PublicProfile
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityType
import java.util.Locale

enum class SearchCategory(val label: String) {
    ALL("All"),
    PEOPLE("People"),
    POSTS("Posts"),
    COMMUNITIES("Communities"),
    MODULES("Modules")
}

@Immutable
data class SectionSearchState<T, Cursor>(
    val items: List<T> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val hasSearched: Boolean = false,
    val nextCursor: Cursor? = null,
    val hasMore: Boolean = false,
    val scannedCount: Int = 0
)

@Immutable
data class SearchUiState(
    val query: String = "",
    val selectedCategory: SearchCategory = SearchCategory.ALL,
    val people: SectionSearchState<PublicProfile, String> = SectionSearchState(),
    val posts: SectionSearchState<Post, Long> = SectionSearchState(),
    val communities: List<Community> = emptyList(),
    val allKnownCommunities: List<Community> = emptyList(),
    val modules: List<VoidModule> = emptyList(),
    val moduleStateFilter: ModuleState? = null,
    val hasSearched: Boolean = false,
    val recentQueries: List<String> = emptyList(),
    val saveHistoryEnabled: Boolean = true,
    val showClearHistoryConfirmation: Boolean = false,
    val suggestedProfiles: List<PublicProfile> = emptyList(),
    val isLoadingSuggestions: Boolean = false,
    val suggestionsError: String? = null,
    val statusMessage: String? = null
) {
    val isQueryBlank: Boolean
        get() = query.isBlank()

    val isAnyCategoryLoading: Boolean
        get() = people.isLoading || posts.isLoading

    val totalResultCount: Int
        get() = people.items.size + posts.items.size + communities.size + modules.size
}

/**
 * Pure relevance ranking, multi-token matching, and privacy enforcement for unified search.
 * Never fabricates metrics or accesses private user/community fields.
 */
object SearchFilterEngine {

    private val whitespaceRegex = Regex("\\s+")
    private val wordSplitRegex = Regex("[^\\p{L}\\p{N}]+")

    fun normalizeQuery(query: String): String {
        return query.trim().replace(whitespaceRegex, " ")
    }

    fun tokenize(query: String): List<String> {
        return normalizeQuery(query)
            .lowercase(Locale.ROOT)
            .split(whitespaceRegex)
            .filter { it.isNotBlank() }
    }

    /**
     * Ranks and filters public profiles using only public fields (`displayName`, optional `handle`, `bio`).
     * Stronger display-name / handle matches rank ahead of partial matches while preserving deterministic ordering.
     */
    fun rankAndFilterPeople(
        query: String,
        profiles: List<PublicProfile>
    ): List<PublicProfile> {
        val normalized = normalizeQuery(query).lowercase(Locale.ROOT)
        val tokens = tokenize(query)
        if (tokens.isEmpty()) return emptyList()

        return profiles
            .distinctBy { it.uid }
            .filter { it.uid.isNotBlank() && it.displayName.isNotBlank() }
            .mapNotNull { profile ->
                val score = scoreProfile(normalized, tokens, profile)
                if (score > 0) profile to score else null
            }
            .sortedWith(
                compareByDescending<Pair<PublicProfile, Int>> { it.second }
                    .thenBy { it.first.displayNameLowercase }
                    .thenBy { it.first.uid }
            )
            .map { it.first }
    }

    private fun scoreProfile(
        normalizedQuery: String,
        tokens: List<String>,
        profile: PublicProfile
    ): Int {
        val nameLower = profile.displayName.lowercase(Locale.ROOT)
        val handleLower = profile.handle?.lowercase(Locale.ROOT).orEmpty()
        val bioLower = profile.bio?.lowercase(Locale.ROOT).orEmpty()
        val combined = "$nameLower $handleLower $bioLower"

        if (!tokens.all { combined.contains(it) }) return 0

        var score = 10
        val nameWords = wordsOf(nameLower)

        if (nameLower == normalizedQuery) score += 200
        if (handleLower.isNotBlank() && handleLower.removePrefix("@") == normalizedQuery.removePrefix("@")) score += 180
        if (nameLower.startsWith(normalizedQuery)) score += 120
        if (tokens.all { token -> nameLower.contains(token) }) score += 60
        if (tokens.all { token -> nameWords.any { word -> word.startsWith(token) } }) score += 50
        if (handleLower.isNotBlank() && tokens.all { token -> handleLower.contains(token) }) score += 35

        return score
    }

    /**
     * Ranks and filters posts across `content` and `authorDisplayName`.
     * Preserves all matching posts (including older ones) with deterministic ordering.
     */
    fun rankAndFilterPosts(
        query: String,
        posts: List<Post>
    ): List<Post> {
        val normalized = normalizeQuery(query).lowercase(Locale.ROOT)
        val tokens = tokenize(query)
        if (tokens.isEmpty()) return emptyList()

        return posts
            .distinctBy { it.id }
            .mapNotNull { post ->
                val contentLower = post.content.lowercase(Locale.ROOT)
                val authorLower = post.authorDisplayName.lowercase(Locale.ROOT)
                val searchable = "$contentLower $authorLower"

                if (!tokens.all { searchable.contains(it) }) {
                    null
                } else {
                    var score = 10
                    val contentWords = wordsOf(contentLower)
                    val authorWords = wordsOf(authorLower)

                    if (authorLower == normalized) score += 140
                    if (contentLower.contains(normalized)) score += 90
                    if (authorLower.startsWith(normalized)) score += 70
                    if (tokens.all { token -> contentWords.any { word -> word == token } }) score += 50
                    if (tokens.all { token -> contentWords.any { word -> word.startsWith(token) } }) score += 30
                    if (tokens.all { token -> authorWords.any { word -> word.startsWith(token) } }) score += 25

                    post to score
                }
            }
            .sortedWith(
                compareByDescending<Pair<Post, Int>> { it.second }
                    .thenByDescending { it.first.createdAt }
                    .thenBy { it.first.id }
            )
            .map { it.first }
    }

    fun filterPostsLocally(
        query: String,
        posts: List<Post>
    ): List<Post> = rankAndFilterPosts(query, posts)

    /**
     * Filters and ranks communities using public metadata only for private enclaves the user has not joined.
     * Private community descriptions are never matched or surfaced unless the user is a member.
     */
    fun rankAndFilterCommunities(
        query: String,
        communities: List<Community>
    ): List<Community> {
        val normalized = normalizeQuery(query).lowercase(Locale.ROOT)
        val tokens = tokenize(query)
        if (tokens.isEmpty()) return emptyList()

        return communities
            .distinctBy { it.id }
            .mapNotNull { community ->
                val canViewDescription = community.type == CommunityType.PUBLIC_COMMUNITY || community.isMember
                val nameLower = community.name.lowercase(Locale.ROOT)
                val handleLower = community.handle.lowercase(Locale.ROOT)
                val taglineLower = community.tagline.lowercase(Locale.ROOT)
                val descLower = if (canViewDescription) community.description.lowercase(Locale.ROOT) else ""
                val haystack = "$nameLower $handleLower $taglineLower $descLower"

                if (!tokens.all { haystack.contains(it) }) {
                    null
                } else {
                    var score = 10
                    val nameWords = wordsOf(nameLower)

                    if (nameLower == normalized || handleLower == normalized) score += 200
                    if (nameLower.startsWith(normalized) || handleLower.removePrefix("c/").startsWith(normalized)) score += 120
                    if (tokens.all { token -> nameLower.contains(token) || handleLower.contains(token) }) score += 60
                    if (tokens.all { token -> nameWords.any { it.startsWith(token) } }) score += 45
                    if (tokens.all { token -> taglineLower.contains(token) }) score += 30
                    if (community.isMember) score += 10

                    community to score
                }
            }
            .sortedWith(
                compareByDescending<Pair<Community, Int>> { it.second }
                    .thenByDescending { it.first.isMember }
                    .thenBy { it.first.name.lowercase(Locale.ROOT) }
                    .thenBy { it.first.id }
            )
            .map { it.first }
    }

    fun filterCommunities(
        query: String,
        communities: List<Community>
    ): List<Community> = rankAndFilterCommunities(query, communities)

    /**
     * Matches VOID modules across name, category, description, capabilities, interest tags, and state label,
     * ranking stronger name/tag matches and operational readiness first while preserving all availability states.
     */
    fun filterModules(
        query: String,
        stateFilter: ModuleState? = null,
        allModules: List<VoidModule> = VoidModuleRegistry.allModules
    ): List<VoidModule> {
        val normalized = normalizeQuery(query).lowercase(Locale.ROOT)
        val tokens = tokenize(query)

        val candidates = allModules
            .distinctBy { it.id }
            .filter { stateFilter == null || it.state == stateFilter }

        if (tokens.isEmpty()) return candidates

        return candidates
            .mapNotNull { module ->
                val nameLower = module.displayName.lowercase(Locale.ROOT)
                val categoryLower = module.category.displayName.lowercase(Locale.ROOT)
                val descLower = module.description.lowercase(Locale.ROOT)
                val capLower = module.capabilities.joinToString(" ").lowercase(Locale.ROOT)
                val tagsLower = module.interestTags.joinToString(" ").lowercase(Locale.ROOT)
                val stateLower = module.state.badgeLabel.lowercase(Locale.ROOT)
                val haystack = "$nameLower $categoryLower $descLower $capLower $tagsLower $stateLower"

                if (!tokens.all { haystack.contains(it) }) {
                    null
                } else {
                    var score = 10
                    val nameWords = wordsOf(nameLower)

                    if (nameLower == normalized) score += 220
                    if (nameLower.startsWith(normalized)) score += 140
                    if (tokens.all { token -> nameLower.contains(token) }) score += 80
                    if (tokens.all { token -> nameWords.any { it.startsWith(token) } }) score += 50
                    if (tokens.any { token -> tagsLower.contains(token) || categoryLower.contains(token) }) score += 40
                    if (tokens.all { token -> capLower.contains(token) }) score += 30
                    if (module.state == ModuleState.AVAILABLE) score += 20

                    module to score
                }
            }
            .sortedWith(
                compareByDescending<Pair<VoidModule, Int>> { it.second }
                    .thenBy { it.first.order }
                    .thenBy { it.first.id }
            )
            .map { it.first }
    }

    private fun wordsOf(text: String): List<String> {
        return text.split(wordSplitRegex).filter { it.isNotBlank() }
    }
}
