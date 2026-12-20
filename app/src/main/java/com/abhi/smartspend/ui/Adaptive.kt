package com.abhi.smartspend.ui

enum class WidthClass { COMPACT, MEDIUM, EXPANDED }

/** Same breakpoints as Material window size classes. */
fun widthClass(widthDp: Int): WidthClass = when {
    widthDp < 600 -> WidthClass.COMPACT
    widthDp < 840 -> WidthClass.MEDIUM
    else -> WidthClass.EXPANDED
}

/** Max content width in dp, or null for "use the full width". Home gets more room because it can go two-column. */
fun contentMaxWidth(c: WidthClass, home: Boolean): Int? = when (c) {
    WidthClass.COMPACT -> null
    WidthClass.MEDIUM -> 640
    WidthClass.EXPANDED -> if (home) 1100 else 720
}