package com.example.feature.character.repository

import com.example.feature.character.model.CharacterConfiguration
import kotlinx.coroutines.flow.Flow

/**
 * Clean, Firebase-independent repository interface for 3D character persistence.
 * Allows local and future cloud persistence strategies to be swapped without affecting UI.
 */
interface CharacterRepository {
    fun getCharacter(userId: String): Flow<CharacterConfiguration>
    suspend fun saveCharacter(userId: String, configuration: CharacterConfiguration): Result<Unit>
    suspend fun resetToDefault(userId: String): Result<CharacterConfiguration>
}
