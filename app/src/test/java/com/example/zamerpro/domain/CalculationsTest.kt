package com.example.zamerpro.domain

import com.example.zamerpro.model.House
import com.example.zamerpro.model.HouseWithRooms
import com.example.zamerpro.model.Room
import com.example.zamerpro.model.RoomGeometry
import com.example.zamerpro.model.Material
import com.example.zamerpro.model.Work
import com.example.zamerpro.ui.price.Multiplicand
import com.example.zamerpro.ui.materials.MaterialType
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculationsTest {
    // Стены 10 м², окон и проёмов нет
    private val house = HouseWithRooms(
        house = House(name = "test"),
        rooms = listOf(
            Room(
                houseId = "1",
                name = "test",
                sizeArea = RoomGeometry.CustomWalls(listOf(10.0)),
                listWindow = emptyList(),
                listDoor = emptyList(),
                listCustomArea = emptyList(),
                listCustomFootage = listOf(4.0),
            )
        ),
    )

    @Test
    fun materialAreaQuantity() {
        val material = Material(name = " шпаклёвка", unit = MaterialType.AREA, intake = 3)
        assertEquals(30, calculateMaterialQuantity(material, house))
    }

    @Test
    fun workCustomAmount() {
        val work = Work(
            name = "лючок",
            priceWork = 50,
            areaMetreCustom = Multiplicand.CUSTOM,
            customMultiplicand = 6,
        )
        assertEquals(300, calculateWorkAmount(work, house))
    }
}
