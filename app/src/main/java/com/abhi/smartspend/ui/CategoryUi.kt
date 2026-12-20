package com.abhi.smartspend.ui

fun categoryEmoji(iconKey: String): String = when (iconKey) {
    "restaurant" -> "🍽️"
    "cart" -> "🛒"
    "car" -> "🚕"
    "home" -> "🏠"
    "bag" -> "🛍️"
    "health" -> "💊"
    "movie" -> "🎬"
    "flight" -> "✈️"
    "school" -> "📚"
    "emi" -> "🏦"
    "more" -> "⋯"
    else -> iconKey.ifBlank { "⋯" } // custom categories keep their emoji as the key
}