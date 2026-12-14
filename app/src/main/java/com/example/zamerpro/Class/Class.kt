package com.example.zamerpro.Class

import android.os.Parcelable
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
import com.example.zamerpro.materials.MaterialsViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.android.parcel.Parcelize
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.serialization.Serializable
import java.util.UUID

data class Supplies(        //расходники
    @PrimaryKey(autoGenerate = true)
    val id : Int = 0,
    val name:String,
    val price:Int,
)
@Serializable
sealed interface RoomGeometry {
    @Serializable
    data class Rectangular(
        val width: Double,
        val length: Double,
        val height: Double
    ) : RoomGeometry

    @Serializable
    data class CustomWalls(
        val walls: List<WallItem>
    ) : RoomGeometry


}
data class WallItem (
    val area
)

@TypeConverters(Converters::class)
@Entity(
    tableName = "workList"
)
data class Work(
    @PrimaryKey(autoGenerate = true)
    val idWork: Int = 0,
    val name: String,
    val priceWork: Int = 0,
    val areaMetreCustom: Multiplicand = Multiplicand.SQUARE,
    val customMultiplicand: Int = 0,
)

enum class Measurement(val displayName: String, val shortForm: String) {
    METRE("метр", "м"),
    PIECE("штука", "шт"),
    SQUARE_METRE("квадратный метр", "м²"),
    KILOGRAM("килограмм", "кг"),
    LITRE("литр", "л");
    // Можете добавить сюда другие единицы, если нужно
}

@Entity(tableName = "material")
data class Material(
    @PrimaryKey (autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val unit: MaterialType,
    val intake:Int,
)

enum class OpeningType {
    DOOR, WINDOW, OTHER_METRE, OTHER_AREA
}

@Entity(
    tableName = "openings",
    foreignKeys = [
        ForeignKey(
            entity = Room::class,                // С какой таблицей связываем
            parentColumns = ["id"],              // Поле в родительской таблице (Room)
            childColumns = ["roomId"],           // Поле в этой таблице (Opening)
            onDelete = ForeignKey.CASCADE        // Что делать при удалении комнаты
        )
    ],
    indices = [Index("roomId")]
)
data class Opening(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val roomId: Int,
    val type: OpeningType,
    val width: Double,
    val height: Double
)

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
    val totalWallArea: Int = 0,
    val totalWindowMetre: Int = 0,
    val totalQuantityWindows: Int = 0,
    val listMaterial:List<Int> = emptyList(),
    val listWork: List<Int> = emptyList(),
    val listSupplies:List<Supplies> = emptyList(),
)

data class HouseWithRooms(
    @Embedded
    val house: House,

    @Relation(
        parentColumn = "id",      // Поле в House
        entityColumn = "houseId"  // Поле в Room
    )
    val rooms: List<Room>
)

@Entity(tableName = "rooms")
@TypeConverters(Converters::class)
data class Room(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val houseId: String,
    val name: String,
    val size: RoomGeometry,
    val listWindow:List<ItemDimension>,
    val listDoor:List<ItemDimension>,
) {
    fun countWallArea(): Double{
        return 0.0
    }
}

data class RoomWithObjects(
    @Embedded
    val room: Room,
    @Relation(
        entity = Opening::class, // Указываем, что связываем с Opening
        parentColumn = "id",
        entityColumn = "roomId"
    )
    val openings: List<Opening> // Список всех дверей и окон
)

class Converters {
    private val gson = Gson()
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

}
