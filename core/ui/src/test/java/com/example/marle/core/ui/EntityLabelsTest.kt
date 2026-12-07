package com.example.marle.core.ui

import com.example.marle.data.merchantPresets
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Test

class EntityLabelsTest {

    @Test
    fun `custom name wins over localized preset`() {
        resolvedEntityName(true, "Новое", "Старое") shouldBe "Новое"
    }

    @Test
    fun `untouched preset is localized`() {
        resolvedEntityName(false, "Старое", "Локализация") shouldBe "Локализация"
    }

    @Test
    fun `unknown preset falls back to database name`() {
        resolvedEntityName(false, "Своё", null) shouldBe "Своё"
    }

    @Test
    fun `preset resource maps exist`() {
        localizedMerchantLabelRes("avito") shouldBe R.string.merchant_preset_avito
        localizedCashbackCategoryLabelRes("all") shouldBe R.string.cashback_category_all
        localizedMerchantLabelRes("unknown") shouldBe null
    }

    @Test
    fun `every merchant preset has a localized label`() {
        merchantPresets.forEach { preset ->
            localizedMerchantLabelRes(preset.presetKey) shouldNotBe null
        }
    }
}
