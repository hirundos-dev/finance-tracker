package com.example.marle.feature.goals

import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.File

private const val DEADLINE_CARD =
    "src/main/java/com/example/marle/feature/goals/GoalDeadlineCard.kt"

class GoalDeadlineCardTest {

    private val card = File(DEADLINE_CARD).readText().replace(Regex("\\s+"), " ")

    @Test
    fun `deadline plate body is elevated like other cards`() {
        card shouldContain ".background(FinanceTheme.colors.backgroundElevated01, DeadlineShape)"
    }

    @Test
    fun `deadline plate keeps figma shadow`() {
        card shouldContain "shape = DeadlineShape, style = FigmaShadowStyle.SHADOW_1"
    }
}
