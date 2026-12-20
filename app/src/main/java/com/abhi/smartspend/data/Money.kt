package com.abhi.smartspend.data

import kotlin.math.abs

object Money {
    /** Formats paise as rupees with Indian digit grouping: 12500000 -> ₹1,25,000 */
    fun format(minor: Long, showSign: Boolean = false): String {
        val rupees = abs(minor) / 100
        val paise = abs(minor) % 100
        val body = group(rupees) + if (paise != 0L) ".%02d".format(paise) else ""
        val sign = if (minor < 0) "-" else if (showSign && minor > 0) "+" else ""
        return "$sign₹$body"
    }

    fun group(n: Long): String {
        val s = n.toString()
        if (s.length <= 3) return s
        val head = s.dropLast(3)
        val tail = s.takeLast(3)
        val pairs = head.reversed().chunked(2).joinToString(",").reversed()
        return "$pairs,$tail"
    }

    /** Parses user input like "1,250.50" into paise; null if invalid or not positive. */
    fun parse(input: String): Long? {
        val clean = input.replace(",", "").trim()
        val v = clean.toBigDecimalOrNull() ?: return null
        if (v.signum() <= 0 || v.scale() > 2) return null
        return v.movePointRight(2).toLong()
    }
}