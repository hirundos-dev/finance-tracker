package com.example.marle.core.ui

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
}
