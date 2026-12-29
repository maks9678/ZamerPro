package com.example.zamerpro.ui.price

import com.example.zamerpro.model.Multiplicand
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.zamerpro.model.House
import com.example.zamerpro.model.Supplies
import com.example.zamerpro.model.Work
import com.example.zamerpro.data.HouseRepository
import com.example.zamerpro.data.WorkRepository
import com.example.zamerpro.di.Result
import com.example.zamerpro.domain.calculateWorkAmount
import com.example.zamerpro.domain.workMultiplierLabel
import com.example.zamerpro.ui.materials.DialogMode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PriceEditorState(
    val idWork: Int? = null,
    val name: String = "",
    val priceWork: Int = 0,
    val areaMetreCustom: Multiplicand = Multiplicand.SQUARE,
    val customMultiplicand: Int = 0,
) {
    val isValid: Boolean
        get() = name.isNotBlank() && priceWork > 0 &&
            (areaMetreCustom != Multiplicand.CUSTOM || customMultiplicand > 0)
}

data class WorkRow(
    val work: Work,
    val amount: Int,
    val multiplierLabel: String,
)

data class PriceUiState(
    val house: House? = null,
    val worksInHouse: List<WorkRow> = emptyList(),
    val allWorks: List<Work> = emptyList(),
    val editor: PriceEditorState = PriceEditorState(),
    val dialogVisible: Boolean = false,
    val dialogMode: DialogMode = DialogMode.ADD,
    val suppliesName: String = "",
    val suppliesPrice: String = "",
    val worksTotal: Int = 0,
    val suppliesTotal: Int = 0,
    val grandTotal: Int = 0,
    val isLoading: Boolean = true,
) {
    val availableWorks: List<Work>
        get() {
            val used = house?.listWork.orEmpty()
            return allWorks.filter { it.idWork !in used }
        }
}

sealed interface PriceIntent {
    data object StartAdd : PriceIntent
    data class StartEdit(val work: Work) : PriceIntent
    data object DismissDialog : PriceIntent
    data class UpdateName(val name: String) : PriceIntent
    data class UpdatePrice(val price: Int) : PriceIntent
    data class UpdateMultiplicand(val type: Multiplicand) : PriceIntent
    data class UpdateCustom(val number: Int) : PriceIntent
    data object Save : PriceIntent
    data class AddCatalogWork(val workId: Int) : PriceIntent
    data class RemoveWork(val work: Work) : PriceIntent
    data class UpdateSuppliesName(val name: String) : PriceIntent
    data class UpdateSuppliesPrice(val price: String) : PriceIntent
    data object AddSupplies : PriceIntent
    data class DeleteSupplies(val supplies: Supplies) : PriceIntent
    data object ShareReport : PriceIntent
}

sealed interface PriceEffect {
    data class ShowMessage(val message: String) : PriceEffect
    data object RequestShareReport : PriceEffect
}

class PriceViewModel(
    val idHouse: String,
    private val houseRepository: HouseRepository,
    private val workRepository: WorkRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PriceUiState())
    val uiState: StateFlow<PriceUiState> = combine(
        _uiState,
        houseRepository.getHousesWithRooms(idHouse),
        workRepository.getHouseWorks(idHouse),
        workRepository.getAllWorks(),
    ) { local, houseWithRooms, houseWorks, allWorks ->
        val house = houseWithRooms?.house
        val rows = houseWithRooms?.let { current ->
            houseWorks.map { work ->
                WorkRow(
                    work = work,
                    amount = calculateWorkAmount(work, current),
                    multiplierLabel = workMultiplierLabel(work, current),
                )
            }
        }.orEmpty()
        val worksTotal = rows.sumOf { it.amount }
        val suppliesTotal = house?.listSupplies.orEmpty().sumOf { it.price }
        local.copy(
            house = house,
            worksInHouse = rows,
            allWorks = allWorks,
            worksTotal = worksTotal,
            suppliesTotal = suppliesTotal,
            grandTotal = worksTotal + suppliesTotal,
            isLoading = house == null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PriceUiState()
    )

    private val _effects = Channel<PriceEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    fun onIntent(intent: PriceIntent) {
        when (intent) {
            PriceIntent.StartAdd -> {
                _uiState.update {
                    it.copy(
                        dialogVisible = true,
                        dialogMode = DialogMode.ADD,
                        editor = PriceEditorState(),
                    )
                }
            }
            is PriceIntent.StartEdit -> {
                _uiState.update {
                    it.copy(
                        dialogVisible = true,
                        dialogMode = DialogMode.EDIT,
                        editor = PriceEditorState(
                            idWork = intent.work.idWork,
                            name = intent.work.name,
                            priceWork = intent.work.priceWork,
                            areaMetreCustom = intent.work.areaMetreCustom,
                            customMultiplicand = intent.work.customMultiplicand,
                        ),
                    )
                }
            }
            PriceIntent.DismissDialog -> {
                _uiState.update {
                    it.copy(dialogVisible = false, editor = PriceEditorState())
                }
            }
            is PriceIntent.UpdateName -> {
                _uiState.update { it.copy(editor = it.editor.copy(name = intent.name)) }
            }
            is PriceIntent.UpdatePrice -> {
                _uiState.update { it.copy(editor = it.editor.copy(priceWork = intent.price)) }
            }
            is PriceIntent.UpdateMultiplicand -> {
                _uiState.update { it.copy(editor = it.editor.copy(areaMetreCustom = intent.type)) }
            }
            is PriceIntent.UpdateCustom -> {
                _uiState.update { it.copy(editor = it.editor.copy(customMultiplicand = intent.number)) }
            }
            PriceIntent.Save -> saveWork()
            is PriceIntent.AddCatalogWork -> addWork(intent.workId)
            is PriceIntent.RemoveWork -> removeWork(intent.work)
            is PriceIntent.UpdateSuppliesName -> {
                _uiState.update { it.copy(suppliesName = intent.name) }
            }
            is PriceIntent.UpdateSuppliesPrice -> {
                _uiState.update { it.copy(suppliesPrice = intent.price) }
            }
            PriceIntent.AddSupplies -> addSupplies()
            is PriceIntent.DeleteSupplies -> deleteSupplies(intent.supplies)
            PriceIntent.ShareReport -> {
                viewModelScope.launch { _effects.send(PriceEffect.RequestShareReport) }
            }
        }
    }

    private fun saveWork() {
        val editor = _uiState.value.editor
        if (!editor.isValid) return
        viewModelScope.launch {
            if (editor.idWork == null) {
                val id = workRepository.insert(
                    Work(
                        name = editor.name,
                        priceWork = editor.priceWork,
                        areaMetreCustom = editor.areaMetreCustom,
                        customMultiplicand = editor.customMultiplicand,
                    )
                )
                when (val result = workRepository.addWorkToHouse(idHouse, id.toInt())) {
                    is Result.Error -> _effects.send(
                        PriceEffect.ShowMessage(result.throwable.message ?: "Не удалось добавить работу")
                    )
                    else -> Unit
                }
            } else {
                workRepository.update(
                    Work(
                        idWork = editor.idWork,
                        name = editor.name,
                        priceWork = editor.priceWork,
                        areaMetreCustom = editor.areaMetreCustom,
                        customMultiplicand = editor.customMultiplicand,
                    )
                )
            }
            _uiState.update {
                it.copy(dialogVisible = false, editor = PriceEditorState())
            }
        }
    }

    private fun addWork(workId: Int) {
        viewModelScope.launch {
            when (val result = workRepository.addWorkToHouse(idHouse, workId)) {
                is Result.Error -> _effects.send(
                    PriceEffect.ShowMessage(result.throwable.message ?: "Не удалось добавить работу")
                )
                else -> _uiState.update {
                    it.copy(dialogVisible = false, editor = PriceEditorState())
                }
            }
        }
    }

    private fun removeWork(work: Work) {
        viewModelScope.launch {
            when (val result = workRepository.removeWorkFromHouse(idHouse, work.idWork)) {
                is Result.Error -> _effects.send(
                    PriceEffect.ShowMessage(result.throwable.message ?: "Не удалось удалить работу")
                )
                else -> Unit
            }
        }
    }

    private fun addSupplies() {
        val state = _uiState.value
        val name = state.suppliesName.trim()
        val price = state.suppliesPrice.toIntOrNull()
        if (name.isEmpty() || price == null) {
            viewModelScope.launch {
                _effects.send(PriceEffect.ShowMessage("Заполните все поля"))
            }
            return
        }
        viewModelScope.launch {
            when (val result = workRepository.addSupplies(idHouse, Supplies(name = name, price = price))) {
                is Result.Error -> _effects.send(
                    PriceEffect.ShowMessage(result.throwable.message ?: "Не удалось добавить расходник")
                )
                else -> _uiState.update { it.copy(suppliesName = "", suppliesPrice = "") }
            }
        }
    }

    private fun deleteSupplies(supplies: Supplies) {
        viewModelScope.launch {
            when (val result = workRepository.deleteSupplies(idHouse, supplies)) {
                is Result.Error -> _effects.send(
                    PriceEffect.ShowMessage(result.throwable.message ?: "Не удалось удалить расходник")
                )
                else -> Unit
            }
        }
    }
}
