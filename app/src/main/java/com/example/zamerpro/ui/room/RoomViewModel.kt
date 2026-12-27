package com.example.zamerpro.ui.room

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.zamerpro.model.ItemDimension
import com.example.zamerpro.model.Room
import com.example.zamerpro.model.RoomGeometry
import com.example.zamerpro.data.HouseRepository
import com.example.zamerpro.di.Result
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class RoomUiState(
    val roomName: String = "",
    val height: String = "",
    val width: String = "",
    val length: String = "",
    val customWalls: List<SingleValueInput> = emptyList(),
    val variantCountingWall: VariantCountingWall = VariantCountingWall.STANDARD,
    val listWindows: List<DimensionInput> = emptyList(),
    val listDoor: List<DimensionInput> = emptyList(),
    val listCustomArea: List<SingleValueInput> = emptyList(),
    val listCustomFootage:List<SingleValueInput> = emptyList(),
    val isLoading: Boolean = false,

    ) {
    val isSaveEnabled: Boolean get() = roomName.isNotBlank() && !isLoading
}

sealed interface RoomAction {
    data object SaveClicked : RoomAction
    data object AddCustomWall : RoomAction
    data object AddWindow : RoomAction
    data object AddDoor : RoomAction
    data object AddCustomArea : RoomAction
    data object AddCustomFootage: RoomAction

    data class BilletNameRoomChanged(val name: BilletNameRoom) : RoomAction
    data class VariantCountingWallChanged(val variant: VariantCountingWall) : RoomAction

    data class RoomNameChanged(val name: String) : RoomAction
    data class RoomWightChanged(val wight: String) : RoomAction
    data class RoomHeightChanged(val height: String) : RoomAction
    data class RoomLengthChanged(val length: String) : RoomAction

    data class RoomCustomWallChanged(val item: SingleValueInput) : RoomAction
    data class RoomCustomAreaChanged(val id: String, val newCustomWalls: String) : RoomAction
    data class RoomDoorChanged(val item: DimensionInput) : RoomAction
    data class RoomWindowChanged(val item: DimensionInput) : RoomAction
    data class RoomCustomFootageChanged(val id: String, val newCustomWalls: String): RoomAction

    data class RemoveCustomWall(val id: String) : RoomAction
    data class RemoveDoor(val id: String) : RoomAction
    data class RemoveWindow(val id: String) : RoomAction
    data class RemoveCustomArea(val id: String) : RoomAction
    data class RemoveCustomFootage(val id:String): RoomAction

}

enum class BilletNameRoom(val displayName: String) {
    LIVING_ROOM("Кухня-Гостиная"),
    BEDROOM("Спальня"),
    BATHROOM("Сан.узел"),
    HALLWAY("Коридор"),

}

enum class VariantCountingWall(val nameVariant: String) {
    STANDARD("Стандартно"),
    CUSTOM("Постенно")
}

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

    fun onAction(action: RoomAction) {
        when (action) {

            RoomAction.SaveClicked -> saveRoomData()
            RoomAction.AddCustomArea -> addCustomArea()
            RoomAction.AddDoor -> addDoor()
            RoomAction.AddWindow -> addWindow()
            RoomAction.AddCustomWall -> addCustomWall()
            RoomAction.AddCustomFootage -> addCustomFootage()

            is RoomAction.RemoveDoor -> removeDoor(action.id)
            is RoomAction.RemoveCustomArea -> removeCustomArea(action.id)
            is RoomAction.RemoveWindow -> removeWindow(action.id)
            is RoomAction.RemoveCustomWall -> removeCustomWall(action.id)
            is RoomAction.RemoveCustomFootage -> removeCustomFootage(action.id)

            is RoomAction.RoomNameChanged -> updateRoomName(action.name)
            is RoomAction.RoomHeightChanged -> updateRoomHeight(action.height)
            is RoomAction.RoomLengthChanged -> updateRoomLength(action.length)
            is RoomAction.RoomWightChanged -> updateRoomWidth(action.wight)

            is RoomAction.BilletNameRoomChanged -> clickBilletNameRoom(action.name)
            is RoomAction.RoomCustomWallChanged -> updateCustomWall(
                action.item
            )

            is RoomAction.RoomCustomAreaChanged -> updateCustomArea(
                action.id,
                action.newCustomWalls
            )
            is RoomAction.RoomCustomFootageChanged -> updateCustomFootage(action.id,action.newCustomWalls)

            is RoomAction.RoomDoorChanged -> updateDoor(
                DimensionInput(
                    action.item.id,
                    action.item.width,
                    action.item.height
                )
            )

            is RoomAction.RoomWindowChanged -> updateWindows(
                DimensionInput(
                    action.item.id,
                    action.item.width,
                    action.item.height
                )
            )

            is RoomAction.VariantCountingWallChanged -> updateVariantCountingWall(action.variant)



        }
    }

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
                                SingleValueInput(value = item.toString())
                            },
                            listCustomFootage = room.listCustomFootage.map { item ->
                                SingleValueInput(value = item.toString())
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
                                    SingleValueInput(value = item.toString())
                                },
                            )
                        }
                    }
                }
                _uiStateRoom.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun updateVariantCountingWall(variant: VariantCountingWall) {
        _uiStateRoom.update { it.copy(variantCountingWall = variant) }
    }

    private fun clickBilletNameRoom(name: BilletNameRoom) {
        _uiStateRoom.update { it.copy(roomName = name.displayName) }
    }


    private fun updateRoomName(newName: String) {
        _uiStateRoom.update { it.copy(roomName = newName) }
    }

    private fun updateRoomHeight(newHeight: String) {
        _uiStateRoom.update { it.copy(height = newHeight) }
    }

    private fun updateRoomWidth(newWidth: String) {
        _uiStateRoom.update { it.copy(width = newWidth) }
    }

    private fun updateRoomLength(newLength: String) {
        _uiStateRoom.update { it.copy(length = newLength) }
    }

    private fun addCustomArea() {
        _uiStateRoom.update { it.copy(listCustomArea = it.listCustomArea + SingleValueInput()) }
    }

    private fun updateCustomArea(id: String, newCustomArea: String) {
        _uiStateRoom.update {
            it.copy(listCustomArea = it.listCustomArea.map { item ->
                if (item.id == id) item.copy(value = newCustomArea)
                else item
            })
        }
    }

    private fun removeCustomArea(idCustomArea: String) {
        _uiStateRoom.update { it.copy(listCustomArea = it.listCustomArea.filterNot { it.id == idCustomArea }) }
    }
    private fun addCustomFootage() {
        _uiStateRoom.update { it.copy(listCustomFootage = it.listCustomFootage + SingleValueInput()) }
    }

    private fun updateCustomFootage(id: String, newCustomFootage: String) {
        _uiStateRoom.update {
            it.copy(listCustomFootage = it.listCustomFootage.map { item ->
                if (item.id == id) item.copy(value = newCustomFootage)
                else item
            })
        }
    }

    private fun removeCustomFootage(idCustomFootage: String) {
        _uiStateRoom.update { it.copy(listCustomFootage = it.listCustomFootage.filterNot { it.id == idCustomFootage }) }
    }


    private fun updateDoor(newDoor: DimensionInput) {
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

    private fun addDoor() {
        _uiStateRoom.update { it.copy(listDoor = it.listDoor + DimensionInput()) }
    }

    private fun removeDoor(idDoor: String) {
        _uiStateRoom.update { it -> it.copy(listDoor = it.listDoor.filterNot { it.id == idDoor }) }
    }


    private fun removeWindow(idWindows: String) {
        _uiStateRoom.update { it.copy(listWindows = it.listWindows.filterNot { it.id == idWindows }) }
    }

    private fun addWindow() {
        _uiStateRoom.update { it.copy(listWindows = it.listWindows + DimensionInput()) }
    }

    private fun updateWindows(item: DimensionInput) {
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


    private fun removeCustomWall(idCustomWall: String) {
        _uiStateRoom.update { it.copy(customWalls = it.customWalls.filterNot { it.id == idCustomWall }) }
    }

    private fun addCustomWall() {
        _uiStateRoom.update { it.copy(customWalls = it.customWalls + SingleValueInput()) }
    }

    private fun updateCustomWall(item: SingleValueInput) {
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
     * Проверяет валидность данных перед конвретацией в класс Room
     */
    private fun String.toPositiveDoubleOrNull(): Double? {
        return this.trim()
            .replace(',', '.')
            .toDoubleOrNull()
            ?.takeIf { it > 0.0 && it.isFinite() }
    }

    /**
     * Собирает все данные, рассчитывает параметры и готовит объекты для сохранения в БД.
     * Возвращает пару: объект Room и список его проемов (Openings).
     * Возвращает null, если основные данные некорректны.
     */
    private fun prepareRoomForSave(): Room? {
        return uiStateRoom.value.run {
            val validName = roomName.trim().takeIf { it.isNotEmpty() } ?: run {
                _events.trySend(RoomEvent.ShowError("Введите название комнаты"))
                return null
            }
            val roomGeometry = when (variantCountingWall) {
                VariantCountingWall.STANDARD -> {
                    val w = width.toPositiveDoubleOrNull() ?: run {
                        _events.trySend(RoomEvent.ShowError("Укажите корректную ширину комнаты"))
                        return null
                    }
                    val l = length.toPositiveDoubleOrNull() ?: run {
                        _events.trySend(RoomEvent.ShowError("Укажите корректную длину комнаты"))
                        return null
                    }
                    val h = height.toPositiveDoubleOrNull() ?: run {
                        _events.trySend(RoomEvent.ShowError("Укажите корректную высоту потолков"))
                        return null
                    }
                    RoomGeometry.Rectangular(width = w, height = h, length = l)
                }

                VariantCountingWall.CUSTOM -> {
                    val walls = customWalls.mapIndexed { index, wallInput ->
                        val value = wallInput.value.toPositiveDoubleOrNull() ?: run {
                            _events.trySend(RoomEvent.ShowError("Укажитье корректную длину стены №${index + 1}"))
                            return null
                        }
                        value
                    }
                    RoomGeometry.CustomWalls(walls = walls)
                }
            }
            val validWindows = listWindows.mapIndexed { index, item ->
                val w = item.width.toPositiveDoubleOrNull() ?: run {
                    _events.trySend(RoomEvent.ShowError("Неверная ширина у окна №${index + 1}"))
                    return null
                }
                val h = item.height.toPositiveDoubleOrNull() ?: run {
                    _events.trySend(RoomEvent.ShowError("Неверная высота у окна №${index + 1}"))
                    return null
                }
                ItemDimension(width = w, height = h)
            }

            val validDoors = listDoor.mapIndexed { index, item ->
                val w = item.width.toPositiveDoubleOrNull() ?: run {
                    _events.trySend(RoomEvent.ShowError("Неверная ширина у двери №${index + 1}"))
                    return null
                }
                val h = item.height.toPositiveDoubleOrNull() ?: run {
                    _events.trySend(RoomEvent.ShowError("Неверная высота у двери №${index + 1}"))
                    return null
                }
                ItemDimension(width = w, height = h)
            }

            val validCustomAreas = listCustomArea.mapIndexed { index, areaStr ->
                areaStr.value.toPositiveDoubleOrNull() ?: run {
                    _events.trySend(RoomEvent.ShowError("Неверно указана доп. площадь №${index + 1}"))
                    return null
                }
            }
            val validCustomFootage = listCustomFootage.mapIndexed{index,footage->
                footage.value.toPositiveDoubleOrNull() ?: run{
                    _events.trySend(RoomEvent.ShowError("Неверно указан доп. метраж №${index+1}"))
                    return null
                }
            }
            Room(
                id = currentRoomId ?: 0,
                houseId = houseId,
                name = validName,
                sizeArea = roomGeometry,
                listWindow = validWindows,
                listDoor = validDoors,
                listCustomArea = validCustomAreas,
                listCustomFootage = validCustomFootage,
            )

        }
    }

    /**
     * Вспомогательная функция для конвертации UI-состояния (ItemDimension) в сущность БД (Opening).
     * Возвращает null, если данные некорректны.
     */

    private fun saveRoomData() {
        if (_uiStateRoom.value.isLoading) return
        val room = prepareRoomForSave() ?: return

        // Блокируем повторное нажатие до запуска корутины
        _uiStateRoom.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val result = repository.safeRoom(room)) {
                // isLoading не сбрасываем: экран закрывается
                is Result.Success -> _events.send(RoomEvent.NavigateBackToHouse)
                is Result.Error -> {
                    _uiStateRoom.update { it.copy(isLoading = false) }
                    _events.send(
                        RoomEvent.ShowError("Не удалось сохранить комнату: ${result.throwable.message}")
                    )
                }
                Result.Loading -> Unit
            }
        }
    }
}
