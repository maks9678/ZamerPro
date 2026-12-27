package com.example.zamerpro.model

import androidx.room.Embedded
import androidx.room.Relation

data class HouseWithRooms(
    @Embedded val house: House,

    @Relation(
        parentColumn = "id",
        entityColumn = "houseId"
    ) val rooms: List<Room>
) {
    val totalWallArea: Double get() = rooms.sumOf { it.netWallArea }
    val totalFootage: Double get() = rooms.sumOf { it.netFootage }
    val totalQuantityWindows: Int get() = rooms.sumOf { it.listWindow.size }
}
