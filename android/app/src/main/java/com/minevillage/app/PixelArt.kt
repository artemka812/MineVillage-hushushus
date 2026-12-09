package com.minevillage.app

import androidx.compose.ui.graphics.Color

enum class ResourceKind(val title: String, val tint: Color) {
    WOOD("Древесина", Color(0xFFD1AA70)), STONE("Камень", Color(0xFFB4C1C0)),
    FOOD("Еда", Color(0xFFE0C575)), EMERALD("Изумруды", Color(0xFF8CD8AB));
    fun amount(stock: Resources) = when (this) {
        WOOD -> stock.wood
        STONE -> stock.stone
        FOOD -> stock.food
        EMERALD -> stock.emeralds
    }
}
