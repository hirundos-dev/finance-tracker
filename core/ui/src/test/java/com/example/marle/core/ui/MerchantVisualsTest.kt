package com.example.marle.core.ui

import com.example.marle.core.ui.components.merchantLogoResOrNull
import com.example.marle.data.Merchant
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Test

class MerchantVisualsTest {

    @Test
    fun preset_merchant_carries_its_logo() {
        val avito = Merchant(
            id = 1,
            name = "Avito",
            keywords = "авито",
            presetKey = "avito",
            isCustom = false
        )

        val visual = MerchantVisuals(listOf(avito)).visualFor("Покупка на Авито")

        visual shouldNotBe null
        visual!!.logoRes shouldNotBe null
        visual.logoRes shouldBe merchantLogoResOrNull("avito")
    }

    @Test
    fun custom_merchant_has_no_logo() {
        val custom = Merchant(id = 2, name = "Мой мерчант", keywords = "моё", isCustom = true)

        val visual = MerchantVisuals(listOf(custom)).visualFor("Покупка моё")

        visual shouldNotBe null
        visual!!.logoRes shouldBe null
    }
}
