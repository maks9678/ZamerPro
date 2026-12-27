package com.example.zamerpro.ui.materials

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.zamerpro.model.House
import com.example.zamerpro.model.Material
import com.example.zamerpro.data.HouseRepository
import com.example.zamerpro.data.MaterialsRepository
import com.example.zamerpro.di.Result
import com.example.zamerpro.domain.calculateMaterialQuantity
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MaterialType {
    AREA,
    METRE
}

enum class DialogMode { ADD, EDIT }

data class MaterialEditorState(
    val id: Int? = null,
    val name: String = "",
    val intake: Int = 0,
    val unit: MaterialType = MaterialType.AREA,
) {
    val isValid: Boolean
        get() = name.isNotBlank() && intake > 0
}

data class MaterialRow(
    val material: Material,
    val quantity: Int,
)

data class MaterialsUiState(
    val house: House? = null,
    val houseMaterials: List<MaterialRow> = emptyList(),
    val catalogMaterials: List<Material> = emptyList(),
    val editor: MaterialEditorState = MaterialEditorState(),
    val dialogVisible: Boolean = false,
    val dialogMode: DialogMode = DialogMode.ADD,
    val isLoading: Boolean = true,
) {
    val availableCatalog: List<Material>
        get() {
            val used = house?.listMaterial.orEmpty()
            return catalogMaterials.filter { it.id !in used }
        }
}

sealed interface MaterialsIntent {
    data object StartAdd : MaterialsIntent
    data class StartEdit(val material: Material) : MaterialsIntent
    data object DismissDialog : MaterialsIntent
    data class UpdateName(val name: String) : MaterialsIntent
    data class UpdateIntake(val intake: Int) : MaterialsIntent
    data class UpdateUnit(val unit: MaterialType) : MaterialsIntent
    data object Save : MaterialsIntent
    data class AddCatalogToHouse(val materialId: Int) : MaterialsIntent
    data class RemoveFromHouse(val materialId: Int) : MaterialsIntent
}

sealed interface MaterialsEffect {
    data class ShowMessage(val message: String) : MaterialsEffect
}

class MaterialsViewModel(
    val houseId: String,
    private val materialsRepository: MaterialsRepository,
    private val houseRepository: HouseRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MaterialsUiState())
    val uiState: StateFlow<MaterialsUiState> = combine(
        _uiState,
        houseRepository.getHousesWithRooms(houseId),
        materialsRepository.getHouseMaterials(houseId),
        materialsRepository.getAllMaterials(),
    ) { local, houseWithRooms, houseMaterials, catalog ->
        local.copy(
            house = houseWithRooms?.house,
            houseMaterials = houseWithRooms?.let { current ->
                houseMaterials.map { material ->
                    MaterialRow(material, calculateMaterialQuantity(material, current))
                }
            }.orEmpty(),
            catalogMaterials = catalog,
            isLoading = houseWithRooms == null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MaterialsUiState()
    )

    private val _effects = Channel<MaterialsEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    fun onIntent(intent: MaterialsIntent) {
        when (intent) {
            MaterialsIntent.StartAdd -> {
                _uiState.update {
                    it.copy(
                        dialogVisible = true,
                        dialogMode = DialogMode.ADD,
                        editor = MaterialEditorState(),
                    )
                }
            }
            is MaterialsIntent.StartEdit -> {
                _uiState.update {
                    it.copy(
                        dialogVisible = true,
                        dialogMode = DialogMode.EDIT,
                        editor = MaterialEditorState(
                            id = intent.material.id,
                            name = intent.material.name,
                            intake = intent.material.intake,
                            unit = intent.material.unit,
                        ),
                    )
                }
            }
            MaterialsIntent.DismissDialog -> {
                _uiState.update {
                    it.copy(dialogVisible = false, editor = MaterialEditorState())
                }
            }
            is MaterialsIntent.UpdateName -> {
                _uiState.update { it.copy(editor = it.editor.copy(name = intent.name)) }
            }
            is MaterialsIntent.UpdateIntake -> {
                _uiState.update { it.copy(editor = it.editor.copy(intake = intent.intake)) }
            }
            is MaterialsIntent.UpdateUnit -> {
                _uiState.update { it.copy(editor = it.editor.copy(unit = intent.unit)) }
            }
            MaterialsIntent.Save -> saveMaterial()
            is MaterialsIntent.AddCatalogToHouse -> addToHouse(intent.materialId)
            is MaterialsIntent.RemoveFromHouse -> removeFromHouse(intent.materialId)
        }
    }

    private fun saveMaterial() {
        val editor = _uiState.value.editor
        if (!editor.isValid) return
        viewModelScope.launch {
            if (editor.id == null) {
                val id = materialsRepository.insert(
                    Material(
                        name = editor.name,
                        intake = editor.intake,
                        unit = editor.unit,
                    )
                )
                when (val result = materialsRepository.addMaterialToHouse(houseId, id.toInt())) {
                    is Result.Error -> _effects.send(
                        MaterialsEffect.ShowMessage(result.throwable.message ?: "Не удалось добавить материал")
                    )
                    else -> Unit
                }
            } else {
                materialsRepository.update(
                    Material(
                        id = editor.id,
                        name = editor.name,
                        intake = editor.intake,
                        unit = editor.unit,
                    )
                )
            }
            _uiState.update {
                it.copy(dialogVisible = false, editor = MaterialEditorState())
            }
        }
    }

    private fun addToHouse(materialId: Int) {
        viewModelScope.launch {
            when (val result = materialsRepository.addMaterialToHouse(houseId, materialId)) {
                is Result.Error -> _effects.send(
                    MaterialsEffect.ShowMessage(result.throwable.message ?: "Не удалось добавить материал")
                )
                else -> _uiState.update {
                    it.copy(dialogVisible = false, editor = MaterialEditorState())
                }
            }
        }
    }

    private fun removeFromHouse(materialId: Int) {
        viewModelScope.launch {
            when (val result = materialsRepository.removeMaterialFromHouse(houseId, materialId)) {
                is Result.Error -> _effects.send(
                    MaterialsEffect.ShowMessage(result.throwable.message ?: "Не удалось удалить материал")
                )
                else -> Unit
            }
        }
    }
}
