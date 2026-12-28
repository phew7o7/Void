package com.example.domain.model

data class FcmToken(
    val token: String,
    val platform: String = "android",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "token" to token,
            "platform" to platform,
            "createdAt" to createdAt,
            "updatedAt" to updatedAt
        )
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): FcmToken? {
            val token = map["token"] as? String ?: return null
            return FcmToken(
                token = token,
                platform = map["platform"] as? String ?: "android",
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }
    }
}
