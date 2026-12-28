package com.example.feature.character.repository

import com.example.feature.character.model.CharacterConfiguration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * In-memory / local storage implementation of CharacterRepository.
 * Provides instant reactive updates across Profile and 3D Character Editor.
 */
class LocalCharacterRepository : CharacterRepository {

    private val userCharacterFlows = ConcurrentHashMap<String, MutableStateFlow<CharacterConfiguration>>()

    private fun getOrCreateFlow(userId: String): MutableStateFlow<CharacterConfiguration> {
        return userCharacterFlows.computeIfAbsent(userId) {
            MutableStateFlow(CharacterConfiguration.default())
        }
    }

    override fun getCharacter(userId: String): Flow<CharacterConfiguration> {
        return getOrCreateFlow(userId).asStateFlow()
    }

    override suspend fun saveCharacter(userId: String, configuration: CharacterConfiguration): Result<Unit> {
        val flow = getOrCreateFlow(userId)
        flow.value = configuration
        return Result.success(Unit)
    }

    override suspend fun resetToDefault(userId: String): Result<CharacterConfiguration> {
        val defaultConfig = CharacterConfiguration.default()
        val flow = getOrCreateFlow(userId)
        flow.value = defaultConfig
        return Result.success(defaultConfig)
    }

    companion object {
        val instance: LocalCharacterRepository by lazy { LocalCharacterRepository() }
    }
}
