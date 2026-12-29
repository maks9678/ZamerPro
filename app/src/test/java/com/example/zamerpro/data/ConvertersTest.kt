package com.example.zamerpro.data

import com.example.zamerpro.model.ItemDimension
import com.example.zamerpro.model.RoomGeometry
import com.example.zamerpro.model.Supplies
import org.junit.Assert.assertEquals
import org.junit.Test

/** Всё, что записано в базу, должно читаться обратно без потерь. */
class ConvertersTest {
    private val converters = Converters()

    @Test
    fun `room geometry survives a round trip`() {
        listOf(
            RoomGeometry.Rectangular(width = 3.5, length = 4.0, height = 2.7),
            RoomGeometry.CustomWalls(listOf(1.0, 2.5)),
            RoomGeometry.CustomWalls(emptyList()),
        ).forEach {
            assertEquals(it, converters.toRoomGeometry(converters.fromRoomGeometry(it)))
        }
    }

    @Test
    fun `openings and supplies survive a round trip`() {
        val openings = listOf(ItemDimension(id = "a", width = 1.2, height = 1.4))
        assertEquals(openings, converters.toItemDimension(converters.fromItemDimension(openings)))

        val supplies = listOf(Supplies(id = 1, name = "саморезы", price = 300))
        assertEquals(supplies, converters.toSuppliesList(converters.fromSuppliesList(supplies)))
    }

    @Test
    fun `number lists handle empty values`() {
        assertEquals(emptyList<Int>(), converters.toIntList(converters.fromIntList(emptyList())))
        assertEquals(emptyList<Double>(), converters.fromString(converters.fromList(emptyList())))
        assertEquals(listOf(1, 2), converters.toIntList("1,2"))
    }
}
