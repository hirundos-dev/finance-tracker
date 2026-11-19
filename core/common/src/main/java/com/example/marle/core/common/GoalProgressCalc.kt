package com.example.marle.core.common

/** Доля остатка, при которой цель считается «почти достигнутой»: 10% от целевой суммы. */
const val NEAR_GOAL_REMAINING_RATIO = 0.1

fun goalProgressFraction(currentMinor: Long, targetMinor: Long): Float =
    if (targetMinor > 0) {
        (currentMinor.toDouble() / targetMinor).coerceIn(0.0, 1.0).toFloat()
    } else {
        0f
    }

/** Меняем счётчик на плашку «Вы почти у цели», когда осталось не больше 10% суммы. */
fun isGoalAlmostReached(currentMinor: Long, targetMinor: Long): Boolean =
    targetMinor > 0 &&
        currentMinor < targetMinor &&
        targetMinor - currentMinor <= targetMinor * NEAR_GOAL_REMAINING_RATIO

/** Пара — текущая и целевая суммы в минорных единицах. */
fun overallGoalsProgress(goals: List<Pair<Long, Long>>): Float {
    val target = goals.sumOf { it.second }
    return if (target > 0) {
        (goals.sumOf { it.first }.toDouble() / target).coerceIn(0.0, 1.0).toFloat()
    } else {
        0f
    }
}
