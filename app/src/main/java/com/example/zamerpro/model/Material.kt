package com.example.zamerpro.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.zamerpro.model.MaterialType

@Entity(tableName = "material")
data class Material(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val unit: MaterialType,
    val intake: Int,
)
