package com.example.zamerpro.domain

import com.example.zamerpro.model.House
import com.example.zamerpro.model.HouseWithRooms
import com.example.zamerpro.model.ItemDimension
import com.example.zamerpro.model.Room
import com.example.zamerpro.model.RoomGeometry
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomMetricsTest {
    private val delta = 1e-9

    private val room = Room(
        houseId = "1",
        name = "Спальня",
        sizeArea = RoomGeometry.Rectangular(width = 3.0, length = 4.0, height = 2.5),
        listWindow = listOf(ItemDimension(width = 1.5, height = 1.0)),
        listDoor = listOf(ItemDimension(width = 1.0, height = 2.0)),
        listCustomArea = listOf(2.0),
        listCustomFootage = listOf(3.0),
    )

    @Test
    fun `wall area subtracts openings and adds custom area`() {
        // (3 + 4) * 2 * 2.5 = 35; 35 - 1.5 - 2 + 2 = 33.5
        assertEquals(33.5, room.netWallArea, delta)
    }

    @Test
    fun `footage counts window slopes and custom footage`() {
        // две высоты и одна ширина окна = 3.5, плюс 3
        assertEquals(6.5, room.netFootage, delta)
    }

    @Test
    fun `wall area never goes below zero`() {
        val tiny = room.copy(sizeArea = RoomGeometry.CustomWalls(listOf(1.0)), listCustomArea = emptyList())
        assertEquals(0.0, tiny.netWallArea, delta)
    }

    @Test
    fun `house totals are sums over rooms`() {
        val house = HouseWithRooms(House(name = "дом"), listOf(room, room))
        assertEquals(67.0, house.totalWallArea, delta)
        assertEquals(13.0, house.totalFootage, delta)
        assertEquals(2, house.totalQuantityWindows)
    }
}
