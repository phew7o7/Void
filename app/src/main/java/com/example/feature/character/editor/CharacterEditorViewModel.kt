package com.example.feature.character.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.feature.character.model.AccessoryConfig
import com.example.feature.character.model.AnimationConfig
import com.example.feature.character.model.BodyConfig
import com.example.feature.character.model.CharacterConfiguration
import com.example.feature.character.model.ClothingConfig
import com.example.feature.character.model.FaceConfig
import com.example.feature.character.model.HeadConfig
import com.example.feature.character.model.LimbConfig
import com.example.feature.character.model.LimbDefinition
import com.example.feature.character.model.LimbType
import com.example.feature.character.model.MaterialConfig
import com.example.feature.character.repository.CharacterRepository
import com.example.feature.character.repository.LocalCharacterRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class CharacterEditorUiState(
    val configuration: CharacterConfiguration = CharacterConfiguration.default(),
    val selectedTab: Int = 0,
    val isSaving: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showExitConfirmation: Boolean = false,
    val userMessage: String? = null
)

class CharacterEditorViewModel(
    private val userId: String,
    private val repository: CharacterRepository = LocalCharacterRepository.instance
) : ViewModel() {

    private val undoStack = mutableListOf<CharacterConfiguration>()
    private val redoStack = mutableListOf<CharacterConfiguration>()
    private val maxHistorySize = 25

    private val _uiState = MutableStateFlow(CharacterEditorUiState())
    val uiState: StateFlow<CharacterEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getCharacter(userId).collect { config ->
                _uiState.value = _uiState.value.copy(
                    configuration = config,
                    hasUnsavedChanges = false,
                    canUndo = false,
                    canRedo = false
                )
            }
        }
    }

    private fun pushHistory(newConfig: CharacterConfiguration) {
        val current = _uiState.value.configuration
        if (undoStack.size >= maxHistorySize) {
            undoStack.removeAt(0)
        }
        undoStack.add(current)
        redoStack.clear()

        _uiState.value = _uiState.value.copy(
            configuration = newConfig,
            hasUnsavedChanges = true,
            canUndo = true,
            canRedo = false
        )
    }

    fun selectTab(tabIndex: Int) {
        _uiState.value = _uiState.value.copy(selectedTab = tabIndex)
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val previous = undoStack.removeAt(undoStack.lastIndex)
        val current = _uiState.value.configuration
        redoStack.add(current)

        _uiState.value = _uiState.value.copy(
            configuration = previous,
            hasUnsavedChanges = true,
            canUndo = undoStack.isNotEmpty(),
            canRedo = true,
            userMessage = "Reverted change."
        )
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeAt(redoStack.lastIndex)
        val current = _uiState.value.configuration
        undoStack.add(current)

        _uiState.value = _uiState.value.copy(
            configuration = next,
            hasUnsavedChanges = true,
            canUndo = true,
            canRedo = redoStack.isNotEmpty(),
            userMessage = "Restored change."
        )
    }

    fun updateBody(bodyUpdate: (BodyConfig) -> BodyConfig) {
        val current = _uiState.value.configuration
        val newBody = bodyUpdate(current.body)
        pushHistory(current.copy(body = newBody))
    }

    fun updateHead(headUpdate: (HeadConfig) -> HeadConfig) {
        val current = _uiState.value.configuration
        val newHead = headUpdate(current.head)
        pushHistory(current.copy(head = newHead))
    }

    fun updateFace(faceUpdate: (FaceConfig) -> FaceConfig) {
        val current = _uiState.value.configuration
        val newFace = faceUpdate(current.face)
        pushHistory(current.copy(face = newFace))
    }

    fun updateLimbs(limbUpdate: (LimbConfig) -> LimbConfig) {
        val current = _uiState.value.configuration
        val newLimbs = limbUpdate(current.limbs)
        pushHistory(current.copy(limbs = newLimbs))
    }

    fun addLimb(type: LimbType) {
        val current = _uiState.value.configuration
        val newLimb = LimbDefinition(
            id = UUID.randomUUID().toString(),
            type = type,
            isLeft = current.limbs.customLimbs.size % 2 == 0,
            length = 1.0f,
            thickness = 1.0f,
            offsetX = if (current.limbs.customLimbs.size % 2 == 0) -0.35f else 0.35f,
            offsetY = -0.1f
        )
        val updatedLimbs = current.limbs.copy(customLimbs = current.limbs.customLimbs + newLimb)
        pushHistory(current.copy(limbs = updatedLimbs))
    }

    fun removeLimb(limbId: String) {
        val current = _uiState.value.configuration
        val updatedLimbs = current.limbs.copy(
            customLimbs = current.limbs.customLimbs.filter { it.id != limbId }
        )
        pushHistory(current.copy(limbs = updatedLimbs))
    }

    fun updateClothing(clothingUpdate: (ClothingConfig) -> ClothingConfig) {
        val current = _uiState.value.configuration
        val newClothing = clothingUpdate(current.clothing)
        pushHistory(current.copy(clothing = newClothing))
    }

    fun updateAccessories(accessoryUpdate: (AccessoryConfig) -> AccessoryConfig) {
        val current = _uiState.value.configuration
        val newAccessories = accessoryUpdate(current.accessories)
        pushHistory(current.copy(accessories = newAccessories))
    }

    fun updateMaterial(materialUpdate: (MaterialConfig) -> MaterialConfig) {
        val current = _uiState.value.configuration
        val newMaterial = materialUpdate(current.material)
        pushHistory(current.copy(material = newMaterial))
    }

    fun updateAnimation(animUpdate: (AnimationConfig) -> AnimationConfig) {
        val current = _uiState.value.configuration
        val newAnimation = animUpdate(current.animation)
        pushHistory(current.copy(animation = newAnimation))
    }

    fun loadPreset(preset: CharacterConfiguration) {
        pushHistory(preset)
        _uiState.value = _uiState.value.copy(
            userMessage = "Loaded ${preset.name} template."
        )
    }

    fun resetCurrentCategory() {
        val current = _uiState.value.configuration
        val updated = when (_uiState.value.selectedTab) {
            0 -> current.copy(body = BodyConfig())
            1 -> current.copy(head = HeadConfig())
            2 -> current.copy(face = FaceConfig())
            3 -> current.copy(limbs = LimbConfig())
            4 -> current.copy(clothing = ClothingConfig())
            5 -> current.copy(accessories = AccessoryConfig())
            6 -> current.copy(material = MaterialConfig())
            7 -> current.copy(animation = AnimationConfig())
            else -> current
        }
        pushHistory(updated)
        _uiState.value = _uiState.value.copy(userMessage = "Category reset to defaults.")
    }

    fun resetEntireVessel() {
        viewModelScope.launch {
            val result = repository.resetToDefault(userId)
            result.onSuccess { defaultConfig ->
                undoStack.clear()
                redoStack.clear()
                _uiState.value = _uiState.value.copy(
                    configuration = defaultConfig,
                    hasUnsavedChanges = false,
                    canUndo = false,
                    canRedo = false,
                    userMessage = "Vessel reset to Genesis defaults."
                )
            }
        }
    }

    fun requestExit(onDirectExit: () -> Unit) {
        if (_uiState.value.hasUnsavedChanges) {
            _uiState.value = _uiState.value.copy(showExitConfirmation = true)
        } else {
            onDirectExit()
        }
    }

    fun dismissExitConfirmation() {
        _uiState.value = _uiState.value.copy(showExitConfirmation = false)
    }

    fun saveCharacter(onSaved: (() -> Unit)? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            val result = repository.saveCharacter(userId, _uiState.value.configuration)
            result.onSuccess {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    hasUnsavedChanges = false,
                    showExitConfirmation = false,
                    userMessage = "Vessel attuned and synchronized."
                )
                onSaved?.invoke()
            }.onFailure {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    userMessage = "Failed to save vessel configuration."
                )
            }
        }
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(userMessage = null)
    }
}

class CharacterEditorViewModelFactory(
    private val userId: String,
    private val repository: CharacterRepository = LocalCharacterRepository.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CharacterEditorViewModel::class.java)) {
            return CharacterEditorViewModel(userId, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
