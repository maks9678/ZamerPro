package com.example.zamerpro.data

import androidx.room.TypeConverter
import com.example.zamerpro.model.ItemDimension
import com.example.zamerpro.model.RoomGeometry
import com.example.zamerpro.model.Supplies
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {
    private val gson = Gson()

    @TypeConverter
    fun fromItemDimension(value: List<ItemDimension>): String {
        return gson.toJson(value)
    }

    @TypeConverter
    fun toItemDimension(value: String): List<ItemDimension> {
        val type = object : TypeToken<List<ItemDimension>>() {}.type
        return gson.fromJson(value, type)
    }

    @TypeConverter
    fun fromString(value: String?): List<Double> {
        return value?.split(',')?.mapNotNull { it.toDoubleOrNull() } ?: emptyList()
    }

    @TypeConverter
    fun fromList(list: List<Double>): String {
        return list.joinToString(",")
    }

    @TypeConverter
    fun fromIntList(value: List<Int>): String = value.joinToString(",")

    @TypeConverter
    fun toIntList(value: String): List<Int> =
        if (value.isEmpty()) emptyList() else value.split(",").map { it.toInt() }

    @TypeConverter
    fun fromSuppliesList(value: List<Supplies>?): String? {
        return if (value == null) null else gson.toJson(value)
    }

    @TypeConverter
    fun toSuppliesList(value: String?): List<Supplies>? {
        if (value == null) return null
        val type = object : TypeToken<List<Supplies>>() {}.type
        return gson.fromJson(value, type)
    }

    @TypeConverter
    fun fromRoomGeometry(value: RoomGeometry): String =
        when (value) {
            is RoomGeometry.CustomWalls -> "CUSTOM|${value.walls.joinToString(",")}"
            is RoomGeometry.Rectangular -> "RECT|${value.width}|${value.length}|${value.height}"
        }

    @TypeConverter
    fun toRoomGeometry(value: String): RoomGeometry {
        val parts = value.split("|")
        return when (parts.firstOrNull()) {
            "RECT" -> RoomGeometry.Rectangular(
                width = parts[1].toDouble(),
                length = parts[2].toDouble(),
                height = parts[3].toDouble()
            )

            "CUSTOM" -> {
                val wallsPart = parts.getOrNull(1).orEmpty()
                if (wallsPart.isEmpty()) {
                    RoomGeometry.CustomWalls(emptyList())
                } else {
                    RoomGeometry.CustomWalls(
                        walls = wallsPart.split(",").mapNotNull { it.toDoubleOrNull() }
                    )
                }
            }

            else -> RoomGeometry.Rectangular()
        }
    }
}
