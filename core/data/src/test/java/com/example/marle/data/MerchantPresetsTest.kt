package com.example.marle.data

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.util.Locale

class MerchantPresetsTest {

    // Паритет ключей с наборами merchant_*.webp проверяет MerchantLogoCatalogTest
    // в :core:ui — там список логотипов первичен, а не скопирован вручную здесь.

    @Test
    fun every_preset_has_name_and_keywords() {
        merchantPresets.forEach { preset ->
            preset.name.isEmpty() shouldBe false
            preset.keywords.isEmpty() shouldBe false
        }
    }

    @Test
    fun keywords_are_not_shared_between_presets() {
        val owners = HashMap<String, String>()
        merchantPresets.forEach { preset ->
            preset.keywords.split(',')
                .map { it.trim().lowercase(Locale.ROOT) }
                .filter { it.isNotEmpty() }
                .forEach { keyword ->
                    val previous = owners.put(keyword, preset.presetKey)
                    (previous == null || previous == preset.presetKey) shouldBe true
                }
        }
    }
}
