package com.example.marle.data

import com.example.marle.data.Transaction
import java.util.Locale
import kotlin.math.abs

data class NoteBucket(
    val label: String,
    /** Сумма в минорных единицах (копейках). */
    val amountMinor: Long,
    val isOther: Boolean = false,
    val transactions: List<Transaction> = emptyList()
)

fun parseKeywords(raw: String): List<String> =
    raw.split(',', ';', '\n').map { it.trim() }.filter { it.isNotEmpty() }

fun aggregateNoteBuckets(
    transactions: List<Transaction>,
    keywords: String,
    top: Int = 5,
    otherLabel: String
): List<NoteBucket> {
    if (transactions.isEmpty()) return emptyList()

    val keywordPairs = parseKeywords(keywords).map { raw -> raw to raw.lowercase(Locale.ROOT) }

    val amounts = linkedMapOf<String, Long>()
    val labels = linkedMapOf<String, String>()
    val groupedTx = linkedMapOf<String, MutableList<Transaction>>()
    val otherTx = mutableListOf<Transaction>()

    for (tx in transactions) {
        val noteLower = tx.note.trim().lowercase(Locale.ROOT)
        val match = keywordPairs.firstOrNull { noteLower.contains(it.second) }
        when {
            match != null -> {
                amounts[match.second] = (amounts[match.second] ?: 0L) + tx.amountMinor
                labels.putIfAbsent(match.second, match.first)
                groupedTx.getOrPut(match.second) { mutableListOf() }.add(tx)
            }
            noteLower.isNotEmpty() -> {
                amounts[noteLower] = (amounts[noteLower] ?: 0L) + tx.amountMinor
                labels.putIfAbsent(noteLower, tx.note.trim())
                groupedTx.getOrPut(noteLower) { mutableListOf() }.add(tx)
            }
            else -> otherTx.add(tx)
        }
    }

    val ordered = amounts.entries.sortedByDescending { abs(it.value) }
    val topEntries = ordered.take(top)
    val buckets = topEntries.map { (key, amount) ->
        NoteBucket(labels.getValue(key), amount, transactions = groupedTx.getValue(key))
    }.toMutableList()

    val tailEntries = ordered.drop(top)
    val tailTx = tailEntries.flatMap { (key, _) -> groupedTx.getValue(key) }
    val tailAmount = tailEntries.sumOf { it.value }
    val otherTotal = otherTx.sumOf { it.amountMinor } + tailAmount
    if (otherTotal != 0L) {
        buckets += NoteBucket(otherLabel, otherTotal, isOther = true, transactions = otherTx + tailTx)
    }
    return buckets
}
