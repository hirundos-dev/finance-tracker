package com.example.marle.feature.car

/** Группирует тысячи неразрывным пробелом: 17600 → «17 600». */
internal fun formatKm(km: Int): String {
    val digits = km.toString()
    val sb = StringBuilder()
    digits.forEachIndexed { index, char ->
        if (index > 0 && (digits.length - index) % 3 == 0) sb.append('\u00A0')
        sb.append(char)
    }
    return sb.toString()
}

