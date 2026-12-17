package com.example.zamerpro.room

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.util.copy
import androidx.room.withTransaction
import com.example.zamerpro.Class.ItemDimension
import com.example.zamerpro.Class.DimensionItem
import com.example.zamerpro.Class.Room
import com.example.zamerpro.Class.RoomGeometry
import com.example.zamerpro.Class.WallItem
import com.example.zamerpro.Dao.HouseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.collections.plus

data class RoomUiState(
    val roomName: String = "",
    val height: String = "",
    val width: String = "",
    val length: String = "",
    val customWalls: List<SingleValueInput> = emptyList(),
    val variantCountingWall: VariantCountingWall = VariantCountingWall.STANDARD,
    val listWindows: List<DimensionInput> = emptyList(),
    val listDoor: List<DimensionInput> = emptyList(),
    val listCustomArea: List<String> = emptyList(),
    val isLoading: Boolean = false,

    )

data class DimensionInput(
    val id: String = UUID.randomUUID().toString(),
    val width: String = "",
    val height: String = "",
)

data class SingleValueInput
    (
    val id: String = UUID.randomUUID().toString(),
    val value: String = ""
)

sealed interface RoomEvent {
    object NavigateBackToHouse : RoomEvent

    data class ShowError(val message: String) : RoomEvent
}

class RoomViewModel(
    private val houseId: String,
    val currentRoomId: Int?,
    private val repository: HouseRepository
) : ViewModel() {

    private val _uiStateRoom = MutableStateFlow(RoomUiState())
    val uiStateRoom: StateFlow<RoomUiState> = _uiStateRoom.asStateFlow()

    private val _events = Channel<RoomEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()


    init {
        if (currentRoomId != null) {
            _uiStateRoom.update { it.copy(isLoading = true) }
            viewModelScope.launch {
                val roomIsBD = repository.getRoom(currentRoomId).firstOrNull()
                roomIsBD?.let { room ->
                    _uiStateRoom.update {
                        it.copy(
                            roomName = room.name,
                            listDoor = room.listDoor.map { item ->
                                DimensionInput(
                                    id = item.id,
                                    width = item.width.toString(),
                                    height = item.height.toString()
                                )
                            },
                            listWindows = room.listWindow.map { item ->
                                DimensionInput(
                                    id = item.id,
                                    width = item.width.toString(),
                                    height = item.height.toString()
                                )
                            },
                            listCustomArea = room.listCustomArea.map { item ->
                                item.toString()
                            },
                        )
                    }
                    when (val geo = room.sizeArea) {
                        is RoomGeometry.Rectangular -> _uiStateRoom.update {
                            it.copy(
                                variantCountingWall = VariantCountingWall.STANDARD,
                                width = geo.width.toString(),
                                height = geo.height.toString(),
                                length = geo.length.toString(),
                            )
                        }

                        is RoomGeometry.CustomWalls -> _uiStateRoom.update {
                            it.copy(
                                variantCountingWall = VariantCountingWall.CUSTOM,
                                customWalls = geo.walls.map { item ->
                                    SingleValueInput(value = item.area.toString())
                                },
                            )
                        }
                    }
                }
                _uiStateRoom.update { it.copy(isLoading = false) }
            }
        }
    }


    fun updateRoomName(newName: String) {
        _uiStateRoom.update { it.copy(roomName = newName) }
    }

    fun updateRoomHeight(newHeight: String) {
        _uiStateRoom.update { it.copy(height = newHeight) }
    }

    fun updateRoomWidth(newWidth: String) {
        _uiStateRoom.update { it.copy(width = newWidth) }
    }

    fun updateRoomLength(newLength: String) {
        _uiStateRoom.update { it.copy(length = newLength) }
    }

    fun addCustomWalls() {
        _uiStateRoom.update { it.copy(customWalls = it.customWalls + SingleValueInput()) }
    }

    fun updateCustomWalls(id: String, newCustomWalls: String) {
        _uiStateRoom.update {
            it.copy(customWalls = it.customWalls.map { item ->
                if (item.id == id) item.copy(value = newCustomWalls)
                else item
            })
        }
    }

    fun removeCustomWall(id: String) {
        _uiStateRoom.update { it.copy(customWalls = it.customWalls.filterNot { it.id == id }) }
    }

    fun addDoor() {
        _uiStateRoom.update { it.copy(listDoor = it.listDoor + DimensionInput()) }
    }

    fun updateDoor(newDoor: DimensionInput) {
        _uiStateRoom.update { state ->
            state.copy(listDoor = state.listDoor.map { door ->
                if (door.id == newDoor.id) door.copy(
                    width = newDoor.width,
                    height = newDoor.height
                )
                else door
            })
        }
    }

    fun removeDoor(item: DimensionInput) {
        _uiStateRoom.update { it -> it.copy(listDoor = it.listDoor.filterNot { it.id == item.id }) }
    }


    fun addWindow() {
        _uiStateRoom.update { it.copy(listWindows = it.listWindows + DimensionInput()) }
    }

    fun removeWindow(item: DimensionInput) {
        _uiStateRoom.update { it.copy(listWindows = it.listWindows.filterNot { it.id == item.id }) }
    }

    fun updateWindows(item: DimensionInput) {
        _uiStateRoom.update { state ->
            state.copy(listWindows = state.listWindows.map { windows ->
                if (windows.id == item.id) {
                    windows.copy(
                        height = item.height,
                        width = item.width,
                    )
                } else windows
            })
        }
    }


    fun addCustomWall() {
        _uiStateRoom.update { it.copy(customWalls = it.customWalls + SingleValueInput()) }
    }
    fun removeCustomWall(item: SingleValueInput) {
        _uiStateRoom.update { it.copy(customWalls = it.customWalls.filterNot { it.id == item.id }) }
    }
    fun updateCustomWall(item: SingleValueInput) {
        _uiStateRoom.update {
            it.copy(customWalls = it.customWalls.map { wallItem ->
                if (wallItem.id == item.id) {
                    wallItem.copy(
                        value = item.value
                    )
                } else wallItem
            })
        }
    }

    /**
     * Собирает все данные, рассчитывает параметры и готовит объекты для сохранения в БД.
     * Возвращает пару: объект Room и список его проемов (Openings).
     * Возвращает null, если основные данные некорректны.
     */
    fun prepareRoomForSave(): Room? {
        // 1. Валидация основных полей
        if (name.isEmpty() || width == null || width <= 0 || length == null || length <= 0 || height == null || height <= 0) {
            return null
        }

        // 2. Расчет основных параметров комнаты
        val windowMetre = _windows.value.sumOf { window ->
            val w = window.width.toDoubleOrNull() ?: 0.0
            val h = window.height.toDoubleOrNull() ?: 0.0
            if (w > 0 && h > 0) {
                (h * 2) + w
            } else {
                0.0
            }
        }
        val windowArea =
            _windows.value.sumOf { itemDimension -> itemDimension.width.toDouble() * itemDimension.height.toDouble() }
        val doorArea =
            _doors.value.sumOf { itemDimension -> itemDimension.width.toDouble() * itemDimension.height.toDouble() }
        val floorArea = width * length
        val wallArea = (width + length) * 2 * height - windowArea - doorArea
        val countingWindows = _windows.value.filter { window ->
            val w = window.width.toDoubleOrNull() ?: 0.0
            val h = window.height.toDoubleOrNull() ?: 0.0
            w > 0 && h > 0
        }.size

        // 3. Создаем объект Room для сохранения
        val roomToSave = Room(
            id = currentRoomId ?: 0, // 0 для новой комнаты, чтобы Room сгенерировал ID
            houseId = houseId, // ID дома, к которому комната принадлежит
            name = name,
            width = width,
            length = length,
            height = height,
            floorArea = floorArea,
            windowMetre = windowMetre,
            wallArea = wallArea,
            countingWindows = countingWindows
        )

        // 4. Собираем и конвертируем все проемы (двери, окна и т.д.) в список Opening
        val openingsToSave = mutableListOf<DimensionItem>()

        val doorsList = _doors.value
            .mapNotNull { it.toOpening(OpeningType.DOOR, currentRoomId ?: 0) }
        val windowsList = _windows.value
            .mapNotNull { it.toOpening(OpeningType.WINDOW, currentRoomId ?: 0) }
        val customWallsList = _customWalls.value
            .mapNotNull { it.toOpening(OpeningType.OTHER_METRE, currentRoomId ?: 0) }
        val customAreaList = _customWalls.value
            .mapNotNull { it.toOpening(OpeningType.OTHER_AREA, currentRoomId ?: 0) }

        openingsToSave.addAll(doorsList)
        openingsToSave.addAll(windowsList)
        openingsToSave.addAll(customWallsList)
        openingsToSave.addAll(customAreaList)

        return Pair(roomToSave, openingsToSave)
    }

    /**
     * Вспомогательная функция для конвертации UI-состояния (ItemDimension) в сущность БД (Opening).
     * Возвращает null, если данные некорректны.
     */
    private fun ItemDimension.toOpening(type: OpeningType, roomId: Int): DimensionItem? {
        val w = this.width.toDoubleOrNull()
        val h = this.height.toDoubleOrNull()
        if (w == null || w <= 0 || h == null || h <= 0) return null
        return DimensionItem(id = this.id, roomId = roomId, type = type, width = w, height = h)
    }

    suspend fun saveRoomData() {
        val roomDataPair = prepareRoomForSave() ?: return
        val roomToSave = roomDataPair.first
        val openingsToSave = roomDataPair.second

        db.withTransaction {

            val savedRoomId = roomDao.insertRoom(roomToSave)
            roomDao.deleteOpeningsByRoomId(savedRoomId.toInt())
            openingsToSave.forEach { opening ->
                roomDao.insertOpening(opening.copy(roomId = savedRoomId.toInt()))
            }

            // 2. Сразу же обновляем дом в той же транзакции
            updateHouseTotals()
        }
    }

    private suspend fun updateHouseTotals() {
        val rooms = roomDao.getRoomsForHouseSuspend(houseId)
        val totalWallArea = rooms.sumOf { it.wallArea }.toInt()
        val totalWindowMetre = rooms.sumOf { it.windowMetre }.toInt()
        val totalQuantityWindows = rooms.sumOf { it.countingWindows }
        val houseToUpdate = homeDao.getHouseByIdSuspend(houseId)
        houseToUpdate?.let {
            homeDao.updateHouse(
                it.copy(
                    totalWallArea = totalWallArea,
                    totalWindowMetre = totalWindowMetre,
                    totalQuantityWindows = totalQuantityWindows,
                    lastModified = System.currentTimeMillis()
                )
            )
        }
    }

    fun onRoomTypeSelected(roomType: TypeRoom) {
        viewModelScope.launch(Dispatchers.IO) { // Выполняем запрос к БД в фоновом потоке
            if (roomType == TypeRoom.BEDROOM) {
                val existingRooms = roomDao.getRoomsForHouseSuspend(houseId)
                val bedroomCount = existingRooms.count {
                    it.name.startsWith(TypeRoom.BEDROOM.displayName) && (currentRoomId == null || it.id != currentRoomId)
                }
                // Обновляем StateFlow в основном потоке
                withContext(Dispatchers.Main) {
                    _roomName.value = "${TypeRoom.BEDROOM.displayName} ${bedroomCount + 1}"
                }
            } else {
                withContext(Dispatchers.Main) {
                    _roomName.value = roomType.displayName
                }
            }
        }
    }

    fun updateVariantCountingWall(variant: VariantCountingWall) {
        _standardOrCustomWall.value = variant
    }
}