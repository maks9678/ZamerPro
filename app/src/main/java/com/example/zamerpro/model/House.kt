package com.example.zamerpro.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.example.zamerpro.data.Converters
import java.util.UUID

@TypeConverters(Converters::class)
@Entity(tableName = "houses")
data class House(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val lastModified: Long = System.currentTimeMillis(),
    val listMaterial: List<Int> = emptyList(),
    val listWork: List<Int> = emptyList(),
    val listSupplies: List<Supplies> = emptyList(),
    /** Произвольное описание объекта, заполняется пользователем необязательно. */
    val description: String? = null,
    /** Координаты объекта, выбранные на карте. Обе заполняются вместе либо обе пусты. */
    val latitude: Double? = null,
    val longitude: Double? = null,
) {
    val hasLocation: Boolean get() = latitude != null && longitude != null
}
