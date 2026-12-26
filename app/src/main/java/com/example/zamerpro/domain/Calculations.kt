package com.example.zamerpro.domain

import com.example.zamerpro.Class.House
import com.example.zamerpro.Class.Material
import com.example.zamerpro.Class.Work
import com.example.zamerpro.Price.Multiplicand
import com.example.zamerpro.materials.MaterialType

fun calculateMaterialQuantity(material: Material, house: House): Int {
    return when (material.unit) {
        MaterialType.AREA -> material.intake * house.totalWallArea
        MaterialType.METRE -> material.intake * house.totalWindowMetre
    }
}

fun calculateWorkAmount(work: Work, house: House): Int {
    return when (work.areaMetreCustom) {
        Multiplicand.METRE -> work.priceWork * house.totalWindowMetre
        Multiplicand.SQUARE -> work.priceWork * house.totalWallArea
        Multiplicand.CUSTOM -> work.priceWork * work.customMultiplicand
    }
}

fun workMultiplierLabel(work: Work, house: House): String {
    return when (work.areaMetreCustom) {
        Multiplicand.METRE -> "${house.totalWindowMetre} м"
        Multiplicand.SQUARE -> "${house.totalWallArea} м²"
        Multiplicand.CUSTOM -> work.customMultiplicand.toString()
    }
}

fun materialUnitLabel(unit: MaterialType): String {
    return when (unit) {
        MaterialType.AREA -> "м²"
        MaterialType.METRE -> "м"
    }
}
