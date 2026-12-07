package com.example.marle.core.ui

import com.example.marle.core.ui.components.resolveCategoryImageRes
import io.kotest.matchers.shouldBe
import org.junit.Test

class CashbackCategoryLogoTest {

    @Test
    fun `label matches preset ignoring case`() {
        merchantPresetKeyByLabel("OZON", listOf("ozon" to "Ozon")) shouldBe "ozon"
    }

    @Test
    fun `russian localized label matches preset`() {
        merchantPresetKeyByLabel("Авито", listOf("avito" to "Авито")) shouldBe "avito"
    }

    @Test
    fun `unknown label has no logo`() {
        merchantPresetKeyByLabel("Нет такого", listOf("ozon" to "Ozon")) shouldBe null
    }

    @Test
    fun `category photo wins over explicit and matched logos`() {
        resolveCategoryImageRes("visuals/cat.jpg", null, 42) shouldBe null
        resolveCategoryImageRes("", null, 42) shouldBe 42
        resolveCategoryImageRes("visuals/cat.jpg", 7, 42) shouldBe null
        resolveCategoryImageRes(" ", 7, 42) shouldBe null
    }
}
