package com.example.marle.feature.overview.components

import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.File

private const val CASHBACK_CARD_SOURCE =
    "src/main/java/com/example/marle/feature/overview/components/CashbackCard.kt"
private const val METRIC_TILE_SOURCE =
    "src/main/java/com/example/marle/feature/overview/components/MetricTile.kt"

class OverviewCardShadowTest {

    private fun source(path: String) = File(path).readText().replace(Regex("\\s+"), " ")

    @Test
    fun `cashback card uses figma shadow`() {
        val card = source(CASHBACK_CARD_SOURCE)

        card shouldContain "figmaShadow("
        card shouldContain "radius = 32.dp"
        card shouldContain "offsetY = 8.dp"
        card shouldContain "alpha = 0.05f"
    }

    @Test
    fun `metric tile uses figma shadow`() {
        val tile = source(METRIC_TILE_SOURCE)

        tile shouldContain "figmaShadow("
        tile shouldContain "radius = 32.dp"
        tile shouldContain "offsetY = 8.dp"
        tile shouldContain "alpha = 0.05f"
    }
}
