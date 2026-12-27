package com.example.zamerpro.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.example.zamerpro.data.Converters
import com.example.zamerpro.ui.price.Multiplicand

@TypeConverters(Converters::class)
@Entity(tableName = "workList")
data class Work(
    @PrimaryKey(autoGenerate = true) val idWork: Int = 0,
    val name: String,
    val priceWork: Int = 0,
    val areaMetreCustom: Multiplicand = Multiplicand.SQUARE,
    val customMultiplicand: Int = 0,
)
