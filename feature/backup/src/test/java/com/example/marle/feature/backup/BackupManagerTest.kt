package com.example.marle.feature.backup

import com.example.marle.data.Merchant
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.io.ByteArrayInputStream

class BackupManagerTest {

    private fun String.toInputStream(): ByteArrayInputStream =
        ByteArrayInputStream(toByteArray(Charsets.UTF_8))

    private val merchant = Merchant(
        id = 9,
        name = "ТестМаг",
        keywords = "тест, магазин",
        iconName = "Storefront",
        colorIndex = 3,
        imagePath = "11111111-2222-3333-4444-555555555555.jpg",
        presetKey = "",
        isCustom = true,
        sortOrder = 5
    )

    @Test
    fun `json_merchants_round_trip`() {
        val withMerchants = BackupManager.buildJSON(
            categories = emptyList(),
            transactions = emptyList(),
            goals = emptyList(),
            merchants = listOf(merchant)
        )

        val restored = BackupManager.importFromJSON(withMerchants.toInputStream())

        restored.hasMerchants shouldBe true
        restored.merchants.single() shouldBe merchant.copy(id = 0)

        val oldBackup = BackupManager.buildJSON(emptyList(), emptyList(), emptyList())
        val oldRestored = BackupManager.importFromJSON(oldBackup.toInputStream())
        oldRestored.hasMerchants shouldBe false
        oldRestored.merchants shouldBe emptyList()
    }
}
