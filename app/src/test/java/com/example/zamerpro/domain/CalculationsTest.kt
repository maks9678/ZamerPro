package com.example.zamerpro.domain

import com.example.zamerpro.model.House
import com.example.zamerpro.model.HouseWithRooms
import com.example.zamerpro.model.Material
import com.example.zamerpro.model.MaterialType
import com.example.zamerpro.model.Multiplicand
import com.example.zamerpro.model.Room
import com.example.zamerpro.model.RoomGeometry
import com.example.zamerpro.model.Work
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculationsTest {
    // Стены 10 м², метраж 4 м
    private val house = house(wall = 10.0, footage = 4.0)

    private fun house(wall: Double, footage: Double) = HouseWithRooms(
        house = House(name = "test"),
        rooms = listOf(
            Room(
                houseId = "1",
                name = "test",
                sizeArea = RoomGeometry.CustomWalls(listOf(wall)),
                listWindow = emptyList(),
                listDoor = emptyList(),
                listCustomArea = emptyList(),
                listCustomFootage = listOf(footage),
            )
        ),
    )

    private fun material(unit: MaterialType, intake: Int) =
        Material(name = "шпаклёвка", unit = unit, intake = intake)

    private fun work(kind: Multiplicand, price: Int, custom: Int = 0) =
        Work(name = "работа", priceWork = price, areaMetreCustom = kind, customMultiplicand = custom)

    @Test
    fun `material is counted by wall area or footage`() {
        assertEquals(30, calculateMaterialQuantity(material(MaterialType.AREA, 3), house))
        assertEquals(12, calculateMaterialQuantity(material(MaterialType.METRE, 3), house))
    }

    @Test
    fun `material quantity is rounded up`() {
        val fractional = house(wall = 10.1, footage = 0.0)
        assertEquals(31, calculateMaterialQuantity(material(MaterialType.AREA, 3), fractional))
    }

    @Test
    fun `double precision error does not add an extra unit`() {
        // 0.1 * 3 * 10 = 3.0000000000000004
        val almostWhole = house(wall = 0.1 + 0.2, footage = 0.0)
        assertEquals(3, calculateMaterialQuantity(material(MaterialType.AREA, 10), almostWhole))
    }

    @Test
    fun `work amount for every multiplicand`() {
        assertEquals(500, calculateWorkAmount(work(Multiplicand.SQUARE, 50), house))
        assertEquals(200, calculateWorkAmount(work(Multiplicand.METRE, 50), house))
        assertEquals(300, calculateWorkAmount(work(Multiplicand.CUSTOM, 50, custom = 6), house))
    }

    @Test
    fun `size is formatted with one decimal and a dot`() {
        assertEquals("12.3", formatSize(12.34))
    }
}
