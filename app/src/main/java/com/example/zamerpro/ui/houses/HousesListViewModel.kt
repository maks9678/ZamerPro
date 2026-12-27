package com.example.zamerpro.ui.houses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.zamerpro.data.HouseRepository
import com.example.zamerpro.model.House
import com.example.zamerpro.model.HouseWithRooms
import com.example.zamerpro.di.Result
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HousesUiState(
    val listHouse: List<HouseWithRooms> = emptyList(),
    val searchQuery: String = "",
    val isDialogNewHouseVisible: Boolean = false,
    val newHouseName: String = "",
    val isLoading: Boolean = false,

    )

sealed interface HousesEvent {
    data class NavigateToHouse(val houseId: String) : HousesEvent
    data class ShowError(val message: String) : HousesEvent
}

class HousesListViewModel(
    private val houseRepository: HouseRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(HousesUiState())
    val uiState: StateFlow<HousesUiState> = combine(
        _uiState,
        houseRepository.getAllHousesWithRooms(),
    ) { state, bdHouseList ->
            val filterList = bdHouseList.filter { house->
                house.house.name.contains(state.searchQuery, ignoreCase = true)
            }
            state.copy(listHouse = filterList)

    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HousesUiState()
    )

    private val _events = Channel<HousesEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onShowDialogChange(show: Boolean) {
        _uiState.update {
            it.copy(isDialogNewHouseVisible = show, newHouseName = "")
        }
    }


    fun createNewHouse(
    ) {
        val nameNewHouse = _uiState.value.newHouseName.trim()
        if (nameNewHouse.isBlank() || _uiState.value.isLoading) {
            return
        }
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val result = houseRepository.safeCreateHouse(name = nameNewHouse)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isDialogNewHouseVisible = false,
                            searchQuery = "",
                            newHouseName = ""
                        )
                    }
                    _events.send(HousesEvent.NavigateToHouse(result.data))
                }

                is Result.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false)
                    }
                    _events.send(
                        HousesEvent.ShowError(
                            result.throwable.message ?: "Не удалось создать дом"
                        )
                    )
                }

                is Result.Loading -> Unit
            }
        }
    }

    fun deleteHouse(house: House) {
        viewModelScope.launch {
            when (val result = houseRepository.safeDeleteHouse(house)) {
                is Result.Success -> Unit
                is Result.Error -> _events.send(
                    HousesEvent.ShowError(
                        result.throwable.message ?: "Ошибка при удалении"
                    )
                )

                is Result.Loading -> Unit
            }
        }
    }

    fun onNewHouseNameChange(name: String) {
        _uiState.update { it.copy(newHouseName = name) }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }
}

