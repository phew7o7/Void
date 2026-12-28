package com.example.domain.model

data class SocialGraphPage(
    val users: List<PublicProfile>,
    val nextCursor: Long?,
    val hasMore: Boolean
)
