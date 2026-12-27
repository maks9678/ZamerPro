package com.example.zamerpro.model

import java.util.UUID

/**
 * Ширина и высота одного окна/двери/проёма внутри комнаты.
 */
data class ItemDimension(
    val id: String = UUID.randomUUID().toString(),
    val width: Double = 0.0,
    val height: Double = 0.0,
)
