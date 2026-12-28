package com.example.data.repository

import com.example.domain.model.User

interface ProfileRepository {
    suspend fun getUserProfile(uid: String): Result<User?>
    suspend fun updateDisplayName(uid: String, newDisplayName: String): Result<User>
}
