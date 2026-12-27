package com.example.zamerpro.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.example.zamerpro.data.Converters

@Entity(tableName = "rooms")
@TypeConverters(Converters::class)
data class Room(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val houseId: String,
    val name: String,
    val sizeArea: RoomGeometry,
    val listWindow: List<ItemDimension>,
    val listDoor: List<ItemDimension>,
    val listCustomArea: List<Double>,
    val listCustomFootage: List<Double>,
) {
    val netWallArea: Double
        get() = grossWallArea.coerceAtLeast(0.0)

    private val grossWallArea: Double
        get() = when (sizeArea) {
            is RoomGeometry.Rectangular ->
                ((sizeArea.length + sizeArea.width) * 2 * sizeArea.height) -
                    (listDoor.sumOf { it.height * it.width }) -
                    (listWindow.sumOf { it.height * it.width }) +
                    (listCustomArea.sumOf { it })

            is RoomGeometry.CustomWalls ->
                (sizeArea.walls.sumOf { it }) -
                    (listDoor.sumOf { it.height * it.width }) -
                    (listWindow.sumOf { it.height * it.width }) +
                    (listCustomArea.sumOf { it })
        }

    val netFootage: Double
        get() = (listWindow.sumOf { it.height * 2 + it.width }) + listCustomFootage.sumOf { it }
}
