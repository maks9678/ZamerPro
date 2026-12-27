package com.example.zamerpro.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Проём (окно/дверь), привязанный к комнате через FK.
 * Таблица существует для целостности схемы; сами проёмы комнаты хранятся
 * как часть сущности [Room] (поля listWindow/listDoor), см. [ItemDimension].
 */
@Entity(
    tableName = "openings",
    foreignKeys = [ForeignKey(
        entity = Room::class,
        parentColumns = ["id"],
        childColumns = ["roomId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("roomId")]
)
data class Opening(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val roomId: Int,
    val width: Double,
    val height: Double,
)
