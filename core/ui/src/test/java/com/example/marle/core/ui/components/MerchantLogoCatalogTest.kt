package com.example.marle.core.ui.components

import com.example.marle.data.merchantPresets
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Test

/**
 * Справочник и ассеты не должны расходиться: генератор делает файлы
 * единственным источником истины, а этот тест не даёт добавить логотип без
 * пресета или пресет без логотипа.
 */
class MerchantLogoCatalogTest {

    @Test
    fun generated_keys_match_preset_keys() {
        merchantLogoKeys shouldBe merchantPresets.map { it.presetKey }.toSet()
    }

    @Test
    fun ozon_logo_is_not_confused_with_bank_logo() {
        merchantLogoResOrNull("ozon") shouldNotBe null
        merchantLogoResOrNull("logo_ozon") shouldBe null
    }
}
