package com.example.marle.core.common

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Деньги хранятся и считаются в целых минорных единицах: 1 ₽ = 100 копеек.
 * Шкала общая для всех валют — валюта в приложении только символ отображения.
 *
 * `BigDecimal` нужен только на границах (ввод, бэкапы): он конвертирует через
 * десятичную строку, поэтому `2.675` становится `2.68`, а не `2.67` и не
 * `267.99999999999997`.
 */
const val MINOR_UNITS_PER_UNIT: Long = 100L

/** Копейки → десятичное значение в рублях для форматирования. */
fun minorToDecimal(minor: Long): BigDecimal = BigDecimal.valueOf(minor, 2)

/** Десятичное значение → копейки с округлением HALF_UP. */
fun BigDecimal.toMinorUnits(): Long =
    movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact()

/** Дробное значение → копейки. Переполнение даёт исключение, см. `runCatching`. */
fun Double.toMinorUnits(): Long = BigDecimal.valueOf(this).toMinorUnits()

/** Деление копеек на целое с округлением HALF_UP: 10000 / 3 = 3333. */
fun Long.divideRounding(divisor: Int): Long =
    BigDecimal.valueOf(this)
        .divide(BigDecimal.valueOf(divisor.toLong()), 0, RoundingMode.HALF_UP)
        .longValueExact()
