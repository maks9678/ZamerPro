package com.example.zamerpro.homes

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.zamerpro.Dao.AppDatabase
import com.example.zamerpro.Dao.HouseRepository
import com.example.zamerpro.Dao.HouseRepositoryImpl
import com.example.zamerpro.Class.House
import com.example.zamerpro.Result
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
    val listHouse: List<House> = emptyList(),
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
        houseRepository.getAllHouses(),
    ) { state, bdHouseList ->
        val filterList = bdHouseList.filter { house ->
            house.name.contains(state.searchQuery, ignoreCase = true)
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
            if (show) {
                it.copy(isDialogNewHouseVisible = show, newHouseName = "")
            } else {
                it.copy(isDialogNewHouseVisible = show, newHouseName = "")
            }
        }
    }


    fun createNewHouse(
    ) {
        val nameNewHouse = _uiState.value.newHouseName.trim()
        if (nameNewHouse.isBlank()) {
            return
        }
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val result = houseRepository.safeCreateHouse(name = nameNewHouse)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(isLoading = false,isDialogNewHouseVisible = false, searchQuery = "")
                    }
                    _events.send(HousesEvent.NavigateToHouse(result.data))
                }

                is Result.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false,)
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

class AppViewModelProvider(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HousesListViewModel::class.java)) {
            val database = AppDatabase.getDatabase(application)
            val repository = HouseRepositoryImpl(
                database.houseDao(), database.roomDao()
            )
            @Suppress("UNCHECKED_CAST") return HousesListViewModel(houseRepository = repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}