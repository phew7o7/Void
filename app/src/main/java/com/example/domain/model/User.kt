package com.example.domain.model

import java.util.Locale

data class User(
    val uid: String,
    val displayName: String,
    val originalName: String,
    val email: String? = null,
    val isAnonymous: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val displayNameLowercase: String = displayName.lowercase(Locale.ROOT)
) {
    fun toMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "uid" to uid,
            "displayName" to displayName,
            "displayNameLowercase" to displayName.lowercase(Locale.ROOT),
            "originalName" to originalName,
            "isAnonymous" to isAnonymous,
            "createdAt" to createdAt
        )
        if (!email.isNullOrBlank()) {
            map["email"] = email
        }
        return map
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): User {
            val displayName = map["displayName"] as? String ?: ""
            return User(
                uid = map["uid"] as? String ?: "",
                displayName = displayName,
                originalName = map["originalName"] as? String ?: "",
                email = map["email"] as? String,
                isAnonymous = (map["isAnonymous"] as? Boolean) ?: false,
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                displayNameLowercase = map["displayNameLowercase"] as? String ?: displayName.lowercase(Locale.ROOT)
            )
        }
    }
}
