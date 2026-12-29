package com.example.zamerpro.testutil

import com.example.zamerpro.data.HouseMediaRepository
import com.example.zamerpro.data.HouseRepository
import com.example.zamerpro.di.Result
import com.example.zamerpro.model.House
import com.example.zamerpro.model.HouseMedia
import com.example.zamerpro.model.HouseWithRooms
import com.example.zamerpro.model.MediaType
import com.example.zamerpro.model.Room
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Репозиторий в памяти: только то, что нужно тестам ViewModel. */
class FakeHouseRepository(
    house: House = House(id = "h1", name = "дом"),
    var storedRoom: Room? = null,
) : HouseRepository {
    val house = MutableStateFlow<House?>(house)
    val savedRooms = mutableListOf<Room>()
    var saveError: Throwable? = null

    override fun getHouseById(houseId: String): Flow<House?> = house
    override suspend fun updateHouse(house: House) {
        this.house.value = house
    }

    override fun getRoomsForHouse(houseId: String): Flow<List<Room>> =
        MutableStateFlow(listOfNotNull(storedRoom))

    override fun getRoom(roomId: Int): Flow<Room?> = MutableStateFlow(storedRoom)

    override suspend fun safeRoom(room: Room): Result<Unit> {
        saveError?.let { return Result.Error(it) }
        savedRooms += room
        return Result.Success(Unit)
    }

    override fun getAllHouses(): Flow<List<House>> = house.map { listOfNotNull(it) }
    override fun searchHousesByName(query: String): Flow<List<House>> = getAllHouses()
    override fun getHousesWithRooms(idHouse: String): Flow<HouseWithRooms?> =
        house.map { it?.let { h -> HouseWithRooms(h, listOfNotNull(storedRoom)) } }

    override fun getAllHousesWithRooms(): Flow<List<HouseWithRooms>> =
        getHousesWithRooms("").map { listOfNotNull(it) }

    override suspend fun createHouse(name: String): String = "h1"
    override suspend fun deleteHouse(house: House) = Unit
    override suspend fun deleteRoom(idRoom: Int) = Unit
    override suspend fun safeCreateHouse(name: String): Result<String> = Result.Success("h1")
    override suspend fun safeDeleteHouse(house: House): Result<Unit> = Result.Success(Unit)
    override suspend fun safeDeleteRoom(idRoom: Int): Result<Unit> = Result.Success(Unit)
}

class FakeHouseMediaRepository : HouseMediaRepository {
    private val items = MutableStateFlow<List<HouseMedia>>(emptyList())

    override fun getForHouse(houseId: String): Flow<List<HouseMedia>> = items

    override suspend fun addMedia(houseId: String, uri: String, type: MediaType): Result<Unit> {
        items.value += HouseMedia(id = items.value.size + 1L, houseId = houseId, type = type, uri = uri)
        return Result.Success(Unit)
    }

    override suspend fun deleteMedia(media: HouseMedia): Result<Unit> {
        items.value -= media
        return Result.Success(Unit)
    }
}
