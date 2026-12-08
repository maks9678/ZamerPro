package com.example.zamerpro.home

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.room.util.copy
import com.example.zamerpro.Dao.AppDatabase
import com.example.zamerpro.Dao.HomeDao
import com.example.zamerpro.Dao.RoomDao
import com.example.zamerpro.Class.House
import com.example.zamerpro.Class.Room
import com.example.zamerpro.Dao.HouseRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HouseUiState(
    val listRoom: List<Room> = emptyList(),
    val isLoading: Boolean = false,
) {
    fun wallArea() = listRoom.sumOf { it.wallArea }
    fun lengthReveals() = listRoom.sumOf { it.windowMetre }
}

sealed interface HouseEvent {
    data class NavigateToNewRoom(val houseId: String) : HouseEvent
    class NavigateToRoom(val roomId: String) : HouseEvent
}

class HouseViewModel(
    private val currentHouseId: String,
    private val houseRepository: HouseRepository,
) : ViewModel() {
    private val _houseUiState = MutableStateFlow(HouseUiState())
    val houseUiState: StateFlow<HouseUiState> = combine(
        _houseUiState,
        houseRepository.getRoomsForHouse(currentHouseId)
    ) { state, bd ->
        state.copy(listRoom = bd)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HouseUiState()
    )

    private val _eventsHouse = Channel<HouseEvent>(Channel.BUFFERED)
    val eventsHouse = _eventsHouse.receiveAsFlow()

    fun addNewRoom(houseId: String) {
        _houseUiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            _eventsHouse.send(HouseEvent.NavigateToNewRoom(houseId))
        }
    }

    fun editRoom(roomId: String) {
        _houseUiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            _eventsHouse.send(HouseEvent.NavigateToRoom(roomId))
        }
    }

    fun deleteRoom(roomId: String) {
        viewModelScope.launch {

        }
    }
}