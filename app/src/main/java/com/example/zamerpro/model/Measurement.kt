package com.example.zamerpro.model

/**
 * Единицы измерения. Пока не используется в расчётах, оставлена для будущих справочников.
 */
enum class Measurement(val displayName: String, val shortForm: String) {
    METRE("метр", "м"),
    PIECE("штука", "шт"),
    SQUARE_METRE("квадратный метр", "м²"),
    KILOGRAM("килограмм", "кг"),
    LITRE("литр", "л");
}
