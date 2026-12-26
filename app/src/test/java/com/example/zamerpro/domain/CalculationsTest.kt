package com.example.zamerpro.domain

import com.example.zamerpro.Class.House
import com.example.zamerpro.Class.Material
import com.example.zamerpro.Class.Work
import com.example.zamerpro.Price.Multiplicand
import com.example.zamerpro.materials.MaterialType
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculationsTest {
    private val house = House(
        name = "test",
        totalWallArea = 10,
        totalWindowMetre = 4,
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
