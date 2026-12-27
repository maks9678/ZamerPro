package com.example.zamerpro.domain

import com.example.zamerpro.model.HouseWithRooms
import com.example.zamerpro.model.Material
import com.example.zamerpro.model.Work
import com.example.zamerpro.ui.price.Multiplicand
import com.example.zamerpro.ui.materials.MaterialType
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

fun formatSize(value: Double): String = String.format(Locale.US, "%.1f", value)

// Вычитаем малую величину, чтобы погрешность Double не добавляла лишнюю единицу
private fun roundUp(value: Double): Int = ceil(value - 1e-9).toInt()

fun calculateMaterialQuantity(material: Material, house: HouseWithRooms): Int {
    return when (material.unit) {
        MaterialType.AREA -> roundUp(material.intake * house.totalWallArea)
        MaterialType.METRE -> roundUp(material.intake * house.totalFootage)
    }
}

fun calculateWorkAmount(work: Work, house: HouseWithRooms): Int {
    return when (work.areaMetreCustom) {
        Multiplicand.METRE -> (work.priceWork * house.totalFootage).roundToInt()
        Multiplicand.SQUARE -> (work.priceWork * house.totalWallArea).roundToInt()
        Multiplicand.CUSTOM -> work.priceWork * work.customMultiplicand
    }
}

fun workMultiplierLabel(work: Work, house: HouseWithRooms): String {
    return when (work.areaMetreCustom) {
        Multiplicand.METRE -> "${formatSize(house.totalFootage)} м"
        Multiplicand.SQUARE -> "${formatSize(house.totalWallArea)} м²"
        Multiplicand.CUSTOM -> work.customMultiplicand.toString()
    }
}

fun materialUnitLabel(unit: MaterialType): String {
    return when (unit) {
        MaterialType.AREA -> "м²"
        MaterialType.METRE -> "м"
    }
}
