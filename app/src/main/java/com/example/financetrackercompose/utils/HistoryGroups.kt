package com.example.financetrackercompose.utils

import com.example.financetrackercompose.data.Transaction
import java.time.LocalDate

data class DayGroup(
    val firstIndex: Int,
    val lastIndex: Int,
    val label: String,
    val transactions: List<Transaction>
)

fun buildDayGroups(
    transactions: List<Transaction>,
    now: LocalDate
): List<DayGroup> {
    if (transactions.isEmpty()) return emptyList()
    val groups = mutableListOf<DayGroup>()
    var currentTransactions = mutableListOf<Transaction>()
    var currentLabel = toHistoryDateLabel(transactions.first().date, now)
    var currentStart = 0
    for (i in transactions.indices) {
        val transaction = transactions[i]
        val label = toHistoryDateLabel(transaction.date, now)
        if (label != currentLabel) {
            groups += DayGroup(
                firstIndex = currentStart,
                lastIndex = i - 1,
                label = currentLabel,
                transactions = currentTransactions.toList()
            )
            currentTransactions = mutableListOf()
            currentLabel = label
            currentStart = i
        }
        currentTransactions += transaction
    }
    groups += DayGroup(
        firstIndex = currentStart,
        lastIndex = transactions.lastIndex,
        label = currentLabel,
        transactions = currentTransactions.toList()
    )
    return groups
}

fun appendDayGroups(
    prev: List<DayGroup>,
    newTransactions: List<Transaction>,
    now: LocalDate
): List<DayGroup> {
    if (newTransactions.isEmpty()) return prev
    if (prev.isEmpty()) return buildDayGroups(newTransactions, now)

    val baseIndex = prev.last().lastIndex + 1
    val rebuilt = buildDayGroups(newTransactions, now).map { group ->
        group.copy(
            firstIndex = group.firstIndex + baseIndex,
            lastIndex = group.lastIndex + baseIndex
        )
    }

    val prevLast = prev.last()
    val firstNew = newTransactions.first()
    val mergedFirst = if (toHistoryDateLabel(firstNew.date, now) == prevLast.label) {
        val rebuiltFirst = rebuilt.first()
        val mergedTx = prevLast.transactions + rebuiltFirst.transactions
        prev.dropLast(1) + prevLast.copy(
            lastIndex = rebuiltFirst.lastIndex,
            transactions = mergedTx
        ) + rebuilt.drop(1)
    } else {
        prev + rebuilt
    }
    return mergedFirst
}