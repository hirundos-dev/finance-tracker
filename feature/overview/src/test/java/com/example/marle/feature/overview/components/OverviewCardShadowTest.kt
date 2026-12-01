package com.example.marle.feature.overview.components

import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.File

private const val COMPONENTS =
    "src/main/java/com/example/marle/feature/overview/components"

class OverviewCardShadowTest {

    private fun source(name: String) =
        File("$COMPONENTS/$name").readText().replace(Regex("\\s+"), " ")

    @Test
    fun `cashback card uses figma shadow`() {
        val card = source("CashbackCard.kt")

        card shouldContain "figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)"
    }

    @Test
    fun `metric tile uses figma shadow`() {
        val tile = source("MetricTile.kt")

        tile shouldContain "figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)"
    }

    @Test
    fun `recent transactions card uses figma shadow`() {
        val card = source("RecentTransactionsCard.kt")

        card shouldContain "figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)"
    }

    @Test
    fun `action card uses figma shadow`() {
        val card = source("ActionCard.kt")

        card shouldContain "figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)"
    }
}
