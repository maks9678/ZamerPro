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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HouseUiState(
    val listRoom: List<Room> = emptyList(),
) {
    fun wallArea() = listRoom.sumOf { it.wallArea }
    fun lengthReveals() = listRoom.sumOf { it.windowMetre }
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

    fun addRoom(newRoomData: Room) {
        viewModelScope.launch {
            val roomWithHouseId = newRoomData.copy(houseId = currentHouseId)
            houseRepository.(roomWithHouseId)
            // Обновление дома произойдет автоматически, так как roomsInHouse изменится
            recalculateTotalsAndUpdateHouse()
        }
    }

    fun updateRoom(room: Room) {
        viewModelScope.launch {
            roomDao.updateRoom(room)
            recalculateTotalsAndUpdateHouse()
        }
    }

    fun removeRoom(roomToRemove: Room) {
        viewModelScope.launch {
            roomDao.deleteRoom(roomToRemove)
            recalculateTotalsAndUpdateHouse()
        }
    }

    // 3. УПРОЩЕННЫЙ МЕТОД ПЕРЕСЧЕТА
    private fun recalculateTotalsAndUpdateHouse() {
        viewModelScope.launch {
            val house = currentHouse.value ?: return@launch
            val rooms = roomsInHouse.value

            val newTotalWallArea = rooms.sumOf { it.wallArea }.toInt()
            val newTotalWindowMetre = rooms.sumOf { it.windowMetre }.toInt()

            // 4. ПРОВЕРЯЕМ, НУЖНО ЛИ ОБНОВЛЕНИЕ, ИСПОЛЬЗУЯ ПОЛЯ HOUSE
            if (house.totalWallArea != newTotalWallArea || house.totalWindowMetre != newTotalWindowMetre) {
                val updatedHouse = house.copy(
                    totalWallArea = newTotalWallArea,
                    totalWindowMetre = newTotalWindowMetre,
                    lastModified = System.currentTimeMillis()
                )
                houseDao.updateHouse(updatedHouse)
            }
        }
    }

    class HouseViewModelFactory(
        private val application: Application,
        private val houseId: String
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(HouseViewModel::class.java)) {
                val db = AppDatabase.getDatabase(application)
                @Suppress("UNCHECKED_CAST")
                return HouseViewModel(houseId, db.houseDao() as HouseRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}