package com.example.financetrackercompose.utils

import com.example.financetrackercompose.data.Transaction
import java.util.Locale
import kotlin.math.abs

data class NoteBucket(
    val label: String,
    val amount: Double,
    val isOther: Boolean = false
)

private val STOP_WORDS = setOf(
    "в", "на", "за", "и", "с", "по", "из", "о", "не",
    "оплата", "оплаты", "покупка", "покупки", "перевод", "переводы",
    "заказ", "заказы", "касса", "чек", "товар", "товары"
)

private val TOKEN_REGEX = Regex("[^\\p{L}\\p{N}]+")

private fun String.tokens(): List<String> =
    split(TOKEN_REGEX).filter { it.isNotEmpty() }.map { it.lowercase(Locale.ROOT) }

fun aggregateNoteBuckets(
    transactions: List<Transaction>,
    top: Int = 5,
    otherLabel: String = "Другое"
): List<NoteBucket> {
    if (transactions.isEmpty()) return emptyList()

    val frequencies = mutableMapOf<String, Int>()
    for (tx in transactions) {
        for (token in tx.note.tokens()) {
            if (token !in STOP_WORDS) frequencies[token] = (frequencies[token] ?: 0) + 1
        }
    }

    fun keyOf(note: String): String? {
        val tokens = note.tokens()
        val candidates = tokens.filter { it !in STOP_WORDS }
        if (candidates.isEmpty()) return null
        return candidates.maxWithOrNull { a, b ->
            val fa = frequencies[a] ?: 0
            val fb = frequencies[b] ?: 0
            if (fa != fb) fa - fb
            else tokens.indexOf(b) - tokens.indexOf(a)
        }
    }

    val groups = linkedMapOf<String, Double>()
    for (tx in transactions) {
        val key = keyOf(tx.note) ?: continue
        groups[key] = (groups[key] ?: 0.0) + tx.amount
    }

    fun labelFor(key: String): String {
        for (tx in transactions) {
            val lowered = tx.note.lowercase(Locale.ROOT)
            val tokensLower = lowered.split(TOKEN_REGEX).filter { it.isNotEmpty() }
            val idx = tokensLower.indexOf(key)
            if (idx != -1) {
                return tx.note.split(TOKEN_REGEX).filter { it.isNotEmpty() }[idx]
            }
        }
        return key
    }

    val ordered = groups.entries.sortedByDescending { abs(it.value) }
    val topEntries = ordered.take(top)
    val otherAmount = ordered.drop(top).sumOf { it.value } +
        transactions.filter { keyOf(it.note) == null }.sumOf { it.amount }

    val buckets = topEntries.map { (key, amount) -> NoteBucket(labelFor(key), amount) }.toMutableList()
    if (otherAmount != 0.0) buckets += NoteBucket(otherLabel, otherAmount, isOther = true)
    return buckets
}
