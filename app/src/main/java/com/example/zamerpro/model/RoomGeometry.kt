package com.example.zamerpro.model

import androidx.room.TypeConverters
import com.example.zamerpro.data.Converters

/**
 * Способ задания площади стен комнаты: по прямоугольнику или по стенам вручную.
 */
@TypeConverters(Converters::class)
sealed interface RoomGeometry {
    @TypeConverters(Converters::class)
    data class Rectangular(
        val width: Double = 0.0,
        val length: Double = 0.0,
        val height: Double = 0.0,
    ) : RoomGeometry

    @TypeConverters(Converters::class)
    data class CustomWalls(
        val walls: List<Double> = emptyList()
    ) : RoomGeometry
}
