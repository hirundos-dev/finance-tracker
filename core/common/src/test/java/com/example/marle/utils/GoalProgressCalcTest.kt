package com.example.marle.utils

import com.example.marle.core.common.goalProgressFraction
import com.example.marle.core.common.isGoalAlmostReached
import com.example.marle.core.common.overallGoalsProgress
import io.kotest.matchers.shouldBe
import org.junit.Test

class GoalProgressCalcTest {

    @Test
    fun `progress is clamped and zero target is safe`() {
        goalProgressFraction(9_500L, 10_000L) shouldBe 0.95f
        goalProgressFraction(20_000L, 10_000L) shouldBe 1f
        goalProgressFraction(100L, 0L) shouldBe 0f
    }

    @Test
    fun `almost reached only for small remaining amount`() {
        isGoalAlmostReached(9_500L, 10_000L) shouldBe true
        isGoalAlmostReached(9_000L, 10_000L) shouldBe true
        isGoalAlmostReached(8_000L, 10_000L) shouldBe false
        isGoalAlmostReached(10_000L, 10_000L) shouldBe false
        isGoalAlmostReached(100L, 0L) shouldBe false
    }

    @Test
    fun `overall progress sums all goals`() {
        overallGoalsProgress(
            listOf(100L to 200L, 300L to 300L, 100L to 500L)
        ) shouldBe 0.5f
        overallGoalsProgress(emptyList()) shouldBe 0f
        overallGoalsProgress(listOf(0L to 0L)) shouldBe 0f
    }
}
