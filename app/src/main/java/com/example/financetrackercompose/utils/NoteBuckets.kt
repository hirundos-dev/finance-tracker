package com.example.financetrackercompose.utils

import com.example.financetrackercompose.data.Transaction
import java.util.Locale
import kotlin.math.abs

data class NoteBucket(
    val label: String,
    val amount: Double,
    val isOther: Boolean = false
)

fun parseKeywords(raw: String): List<String> =
    raw.split(',', ';', '\n').map { it.trim() }.filter { it.isNotEmpty() }

fun aggregateNoteBuckets(
    transactions: List<Transaction>,
    keywords: String,
    top: Int = 5,
    otherLabel: String = "Другое"
): List<NoteBucket> {
    if (transactions.isEmpty()) return emptyList()

    val keywordPairs = parseKeywords(keywords).map { raw -> raw to raw.lowercase(Locale.ROOT) }

    val amounts = linkedMapOf<String, Double>()
    val labels = linkedMapOf<String, String>()
    var otherAmount = 0.0

    for (tx in transactions) {
        val noteLower = tx.note.trim().lowercase(Locale.ROOT)
        val match = keywordPairs.firstOrNull { noteLower.contains(it.second) }
        when {
            match != null -> {
                amounts[match.second] = (amounts[match.second] ?: 0.0) + tx.amount
                labels.putIfAbsent(match.second, match.first)
            }
            noteLower.isNotEmpty() -> {
                amounts[noteLower] = (amounts[noteLower] ?: 0.0) + tx.amount
                labels.putIfAbsent(noteLower, tx.note.trim())
            }
            else -> otherAmount += tx.amount
        }
    }

    val ordered = amounts.entries.sortedByDescending { abs(it.value) }
    val topEntries = ordered.take(top)
    val buckets = topEntries.map { (key, amount) -> NoteBucket(labels.getValue(key), amount) }.toMutableList()

    val tailAmount = ordered.drop(top).sumOf { it.value }
    val otherTotal = otherAmount + tailAmount
    if (otherTotal != 0.0) buckets += NoteBucket(otherLabel, otherTotal, isOther = true)
    return buckets
}
