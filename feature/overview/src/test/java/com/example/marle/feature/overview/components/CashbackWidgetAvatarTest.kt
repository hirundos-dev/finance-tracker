package com.example.marle.feature.overview.components

import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.junit.Test
import java.io.File

private const val CASHBACK_CARD =
    "src/main/java/com/example/marle/feature/overview/components/CashbackCard.kt"

/**
 * Аватары категорий в виджете должны идти через `CategoryAvatar`: только он
 * подставляет фото категории и логотип мерчанта по названию.
 */
class CashbackWidgetAvatarTest {

    private fun cardSource() =
        File(CASHBACK_CARD).readText().replace(Regex("\\s+"), " ")

    @Test
    fun `cashback widget avatars go through CategoryAvatar`() {
        cardSource() shouldContain "CategoryAvatar(category = group.category, size = 40.dp)"
    }

    @Test
    fun `cashback widget does not draw avatars with a bare category icon`() {
        cardSource() shouldNotContain "imageVector = cashbackCategoryIcon"
    }
}
