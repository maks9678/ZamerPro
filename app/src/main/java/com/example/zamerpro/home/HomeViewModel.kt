package com.example.zamerpro.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.zamerpro.Class.House
import com.example.zamerpro.Class.HouseWithRooms
import com.example.zamerpro.Class.Room
import com.example.zamerpro.Dao.HouseRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.example.zamerpro.di.Result

data class HouseUiState(
    val listRoom: List<Room> = emptyList(),
    val house: House? = null,
    val isLoading: Boolean = false,
) {
    fun wallArea() = listRoom.sumOf { it.netWallArea }
    fun wallFootage() = listRoom.sumOf { it.netFootage }
}

sealed interface HouseEvent {
    data class NavigateToNewRoom(val houseId: String) : HouseEvent
    class NavigateToRoom(val roomId: Int) : HouseEvent
    data class ShowError(val message: String) : HouseEvent
}

class HouseViewModel(
    private val currentHouseId: String,
    private val houseRepository: HouseRepository,
) : ViewModel() {

    // ---------- НОВОЕ: общий поток HouseWithRooms ----------
    val houseWithRooms: StateFlow<HouseWithRooms?> = combine(
        houseRepository.getHouseById(currentHouseId),
        houseRepository.getRoomsForHouse(currentHouseId)
    ) { house, rooms ->
        if (house == null) null else HouseWithRooms(house = house, rooms = rooms ?: emptyList())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    private val _houseUiState = MutableStateFlow(HouseUiState())
    val houseUiState: StateFlow<HouseUiState> = combine(
        _houseUiState,
        houseRepository.getRoomsForHouse(currentHouseId),
        houseRepository.getHouseById(currentHouseId)
    ) { state, bd, house ->
        state.copy(listRoom = bd, house = house)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HouseUiState()
    )

    private val _eventsHouse = Channel<HouseEvent>(Channel.BUFFERED)
    val eventsHouse = _eventsHouse.receiveAsFlow()

    fun addNewRoom(houseId: String) {
        viewModelScope.launch {
            _eventsHouse.send(HouseEvent.NavigateToNewRoom(houseId))
        }
    }

    fun editRoom(roomId: Int) {
        viewModelScope.launch {
            _eventsHouse.send(HouseEvent.NavigateToRoom(roomId))
        }
    }

    fun deleteRoom(roomId: Int) {
        viewModelScope.launch {
            when (val result = houseRepository.safeDeleteRoom(roomId)) {
                is Result.Success -> {
                    Unit
                }

                is Result.Error -> {
                    _eventsHouse.send(
                        HouseEvent.ShowError(
                            result.throwable.message ?: "Не удалось удалисть комнату"
                        )
                    )
                }

                is Result.Loading -> Unit
            }
        }
    }
}