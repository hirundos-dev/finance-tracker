package com.example.marle.core.common

const val MIN_MONTHLY_CONTRIBUTION_MINOR = 300_000L
const val MAX_MONTHLY_CONTRIBUTION_MINOR = 25_000_000L
const val MONTHLY_CONTRIBUTION_STEP_MINOR = 50_000L
const val SAVINGS_CATEGORY_NAME = "Сбережения"
val DEFAULT_QUICK_AMOUNTS_MINOR = listOf(100_000L, 1_000_000L, 2_500_000L)

private const val TOP_AMOUNTS_COUNT = 3
private const val LARGE_HISTORY_THRESHOLD_MINOR = 10_000_000L
private const val SMALL_HISTORY_FILLER_MINOR = 100_000L
private const val ROUNDING_STEP_MINOR = 500_000L

/** Три уникальные суммы быстрого взноса по возрастанию; все значения — копейки. */
fun quickContributionAmountsMinor(historyAmountsMinor: List<Long>): List<Long> {
    val positive = historyAmountsMinor.filter { it > 0 }
    if (positive.isEmpty()) return DEFAULT_QUICK_AMOUNTS_MINOR

    val top = positive.groupingBy { it }.eachCount()
        .toList()
        .sortedWith(compareByDescending<Pair<Long, Int>> { it.second }.thenBy { it.first })
        .take(TOP_AMOUNTS_COUNT)
        .map { it.first }
        .toMutableList()

    val max = positive.max()
    val firstRounded = (max / ROUNDING_STEP_MINOR + 1) * ROUNDING_STEP_MINOR
    val fillers = buildList {
        if (max >= LARGE_HISTORY_THRESHOLD_MINOR) add(SMALL_HISTORY_FILLER_MINOR)
        add(firstRounded)
        addAll(DEFAULT_QUICK_AMOUNTS_MINOR)
        addAll(
            generateSequence(firstRounded + ROUNDING_STEP_MINOR) { it + ROUNDING_STEP_MINOR }
                .take(TOP_AMOUNTS_COUNT + DEFAULT_QUICK_AMOUNTS_MINOR.size)
        )
    }
    for (amount in fillers) {
        if (top.size >= TOP_AMOUNTS_COUNT) break
        if (amount !in top) top.add(amount)
    }

    return top.distinct().sorted()
}
