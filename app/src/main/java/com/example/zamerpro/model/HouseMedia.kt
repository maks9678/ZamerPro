package com.example.zamerpro.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Фото или видео, снятое для объекта.
 * [uri] — content:// URI файла в приватном хранилище приложения (FileProvider).
 */
@Entity(
    tableName = "house_media",
    foreignKeys = [ForeignKey(
        entity = House::class,
        parentColumns = ["id"],
        childColumns = ["houseId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("houseId")]
)
data class HouseMedia(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val houseId: String,
    val type: MediaType,
    val uri: String,
    val createdAt: Long = System.currentTimeMillis(),
)
