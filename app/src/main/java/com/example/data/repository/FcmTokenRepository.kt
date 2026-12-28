package com.example.data.repository

interface FcmTokenRepository {
    suspend fun registerToken(userId: String, token: String): Result<Unit>
    suspend fun unregisterToken(userId: String, token: String): Result<Unit>
    suspend fun fetchAndSyncCurrentToken(userId: String): Result<String>
}
