package com.example.domain.model

data class Comment(
    val id: String = "",
    val postId: String = "",
    val parentCommentId: String? = null,
    val authorId: String = "",
    val authorDisplayName: String = "",
    val content: String = "",
    val createdAt: Long = 0L
) {
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "postId" to postId,
            "parentCommentId" to parentCommentId,
            "authorId" to authorId,
            "authorDisplayName" to authorDisplayName,
            "content" to content,
            "createdAt" to createdAt
        )
    }

    companion object {
        fun fromMap(id: String, map: Map<String, Any?>): Comment {
            return Comment(
                id = id,
                postId = map["postId"] as? String ?: "",
                parentCommentId = map["parentCommentId"] as? String,
                authorId = map["authorId"] as? String ?: "",
                authorDisplayName = map["authorDisplayName"] as? String ?: "",
                content = map["content"] as? String ?: "",
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: 0L
            )
        }
    }
}
