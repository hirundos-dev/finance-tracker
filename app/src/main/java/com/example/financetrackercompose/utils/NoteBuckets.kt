package com.example.financetrackercompose.utils

import com.example.financetrackercompose.data.Transaction
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

data class NoteBucket(
    val label: String,
    val amount: Double,
    val percent: Int,
    val isOther: Boolean = false
)

fun aggregateNoteBuckets(
    transactions: List<Transaction>,
    top: Int = 5,
    otherLabel: String = "Другое"
): List<NoteBucket> {
    if (transactions.isEmpty()) return emptyList()

    val groups = linkedMapOf<String, MutableList<Transaction>>()
    var otherAmount = 0.0
    for (tx in transactions) {
        val trimmed = tx.note.trim()
        if (trimmed.isNotEmpty()) {
            groups.getOrPut(trimmed.lowercase(Locale.ROOT)) { mutableListOf() }.add(tx)
        } else {
            otherAmount += tx.amount
        }
    }

    val ordered = groups.entries.sortedByDescending { abs(it.value.sumOf { t -> t.amount }) }
    val topEntries = ordered.take(top)
    val restAmount = ordered.drop(top).sumOf { (_, txs) -> txs.sumOf { it.amount } } + otherAmount

    val buckets = topEntries.map { (_, txs) ->
        val label = txs.maxByOrNull { it.note.trim().length }!!.note.trim()
        NoteBucket(label, txs.sumOf { it.amount }, 0)
    }.toMutableList()

    if (restAmount != 0.0) {
        buckets += NoteBucket(otherLabel, restAmount, 0, isOther = true)
    }

    val denominator = buckets.sumOf { abs(it.amount) }
    if (denominator == 0.0) return emptyList()

    return buckets.map { it.copy(percent = round(abs(it.amount) / denominator * 100).toInt()) }
}
