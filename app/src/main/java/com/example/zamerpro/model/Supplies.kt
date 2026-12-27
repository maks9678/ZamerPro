package com.example.zamerpro.model

import java.util.UUID

/**
 * Расходник (чек) объекта: произвольная покупка со своей ценой.
 */
data class Supplies(
    val id: Int = UUID.randomUUID().hashCode(),
    val name: String,
    val price: Int,
)
