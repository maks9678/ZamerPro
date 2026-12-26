package com.example.zamerpro.Class

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.zamerpro.Price.Multiplicand
import com.example.zamerpro.materials.MaterialType
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.serialization.Serializable
import java.util.UUID

data class Supplies(
    val id: Int = UUID.randomUUID().hashCode(),
    val name: String,
    val price: Int,
)

@Serializable
@TypeConverters(Converters::class)
sealed interface RoomGeometry {
    @Serializable
    @TypeConverters(Converters::class)
    data class Rectangular(
        val width: Double = 0.0,
        val length: Double = 0.0,
        val height: Double = 0.0,
    ) : RoomGeometry

    @Serializable
    @TypeConverters(Converters::class)
    data class CustomWalls(
        val walls: List<Double> = emptyList()
    ) : RoomGeometry
}


@TypeConverters(Converters::class)
@Entity(
    tableName = "workList"
)
data class Work(
    @PrimaryKey(autoGenerate = true) val idWork: Int = 0,
    val name: String,
    val priceWork: Int = 0,
    val areaMetreCustom: Multiplicand = Multiplicand.SQUARE,
    val customMultiplicand: Int = 0,
)

enum class Measurement(val displayName: String, val shortForm: String) {
    METRE("метр", "м"), PIECE("штука", "шт"), SQUARE_METRE(
        "квадратный метр",
        "м²"
    ),
    KILOGRAM("килограмм", "кг"), LITRE("литр", "л");
    // Можете добавить сюда другие единицы, если нужно
}

@Entity(tableName = "material")
data class Material(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val unit: MaterialType,
    val intake: Int,
)


@Entity(
    tableName = "openings", foreignKeys = [ForeignKey(
        entity = Room::class,                // С какой таблицей связываем
        parentColumns = ["id"],              // Поле в родительской таблице (Room)
        childColumns = ["roomId"],           // Поле в этой таблице (Opening)
        onDelete = ForeignKey.CASCADE        // Что делать при удалении комнаты
    )], indices = [Index("roomId")]
)
data class DimensionItem(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val roomId: Int,
    val width: Double,
    val height: Double
)

@Serializable
data class ItemDimension(
    val id: String = UUID.randomUUID().toString(),
    val width: Double = 0.0,
    val height: Double = 0.0,
)

@TypeConverters(Converters::class)
@Entity(tableName = "houses")
data class House(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val lastModified: Long = System.currentTimeMillis(),
    val listMaterial: List<Int> = emptyList(),
    val listWork: List<Int> = emptyList(),
    val listSupplies: List<Supplies> = emptyList(),
)
data class HouseWithRooms(
    @Embedded val house: House,

    @Relation(
        parentColumn = "id",      // Поле в House
        entityColumn = "houseId"  // Поле в Room
    ) val rooms: List<Room>
) {
    val totalWallArea: Double get() = rooms.sumOf { it.netWallArea }
    val totalFootage: Double get() = rooms.sumOf { it.netFootage }
    val totalQuantityWindows: Int get() = rooms.sumOf { it.listWindow.size }
}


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
        get() = when (sizeArea) {
            is RoomGeometry.Rectangular -> {
                ((sizeArea.length + sizeArea.width) * 2 * sizeArea.height) - (listDoor.sumOf { it.height * it.width }) -
                        (listWindow.sumOf { it.height * it.width }) + (listCustomArea.sumOf { it })
            }

            is RoomGeometry.CustomWalls -> {
                (sizeArea.walls.sumOf { it }) - (listDoor.sumOf { it.height * it.width }) -
                        (listWindow.sumOf { it.height * it.width }) + (listCustomArea.sumOf { it })
            }
        }
    val netFootage: Double
        get() = (listWindow.sumOf { it.height * 2 + it.width }) + listCustomFootage.sumOf { it }
}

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
        when (parts.firstOrNull()) {
            "RECT" -> {
                return RoomGeometry.Rectangular(
                    width = parts[1].toDouble(),
                    length = parts[2].toDouble(),
                    height = parts[3].toDouble()
                )
            }


            "CUSTOM" -> {
                val wallsPart = parts.getOrNull(1).orEmpty()
                if (wallsPart.isEmpty()) return RoomGeometry.CustomWalls(emptyList())
                return RoomGeometry.CustomWalls(
                    walls = wallsPart.split(",").mapNotNull { it.toDoubleOrNull() })
            }

            else -> return RoomGeometry.Rectangular()
        }
    }
}

