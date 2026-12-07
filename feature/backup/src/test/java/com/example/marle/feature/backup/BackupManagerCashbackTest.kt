package com.example.marle.feature.backup

import com.example.marle.core.common.Currency
import com.example.marle.core.common.LanguageMode
import com.example.marle.core.common.ThemeMode
import com.example.marle.data.Bank
import com.example.marle.data.CashbackBackupData
import com.example.marle.data.CashbackBackupEntry
import com.example.marle.data.CashbackCategory
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Test
import java.io.ByteArrayInputStream

class BackupManagerCashbackTest {

    private fun String.toInputStream(): ByteArrayInputStream =
        ByteArrayInputStream(toByteArray(Charsets.UTF_8))

    private val bank = Bank(
        id = 7,
        name = "Мой банк",
        presetKey = "",
        colorIndex = 4,
        logoKey = "custom_bank",
        isCustom = true
    )
    private val category = CashbackCategory(
        id = 9,
        name = "Кофе",
        presetKey = "",
        isCustom = true,
        iconName = "coffee",
        colorIndex = 2
    )
    private val entry = CashbackBackupEntry(
        bankName = bank.name,
        categoryName = category.name,
        percent = 5.5,
        year = 2026,
        month = 11
    )

    private fun cashback(
        banks: List<Bank> = listOf(bank),
        categories: List<CashbackCategory> = listOf(category),
        entries: List<CashbackBackupEntry> = listOf(entry)
    ) = CashbackBackupData(banks, categories, entries)

    private fun roundTrip(
        cashback: CashbackBackupData? = null,
        settings: BackupSettings? = null
    ): BackupData {
        val json = BackupManager.buildJSON(
            categories = emptyList(),
            transactions = emptyList(),
            goals = emptyList(),
            cashback = cashback,
            settings = settings
        )
        return BackupManager.importFromJSON(json.toInputStream())
    }

    @Test
    fun `json v3 round-trip preserves cashback`() {
        val restored = roundTrip(cashback = cashback())

        val restoredCashback = restored.cashback
        restoredCashback shouldNotBe null
        restoredCashback!!.banks.single().name shouldBe bank.name
        restoredCashback.banks.single().colorIndex shouldBe bank.colorIndex
        restoredCashback.banks.single().logoKey shouldBe bank.logoKey
        restoredCashback.banks.single().isCustom shouldBe true
        restoredCashback.categories.single().name shouldBe category.name
        restoredCashback.categories.single().iconName shouldBe category.iconName
        restoredCashback.categories.single().colorIndex shouldBe category.colorIndex
        restoredCashback.entries.single() shouldBe entry
    }

    @Test
    fun `json v3 round-trip preserves settings`() {
        val settings = BackupSettings(
            themeMode = ThemeMode.DARK,
            languageMode = LanguageMode.EN,
            currency = Currency.USD,
            privacyHideEnabled = true,
            idleRemindersEnabled = false,
            backupRemindersEnabled = true,
            idleThresholdDays = 5,
            backupThresholdDays = 21
        )

        roundTrip(settings = settings).settings shouldBe settings
    }

    @Test
    fun `json v1 without cashback yields null blocks`() {
        val json = """{"formatVersion":1,"exportDate":0,"categories":[],"transactions":[]}"""

        val restored = BackupManager.importFromJSON(json.toInputStream())

        restored.cashback shouldBe null
        restored.settings shouldBe null
    }

    @Test
    fun `json v2 without cashback yields null blocks`() {
        val json = """{"formatVersion":2,"exportDate":0,"categories":[],"transactions":[],"goals":[]}"""

        val restored = BackupManager.importFromJSON(json.toInputStream())

        restored.cashback shouldBe null
        restored.settings shouldBe null
    }

    @Test
    fun `cashback only file is accepted`() {
        val json = """
            {
              "formatVersion": 3,
              "cashback": {
                "banks": [{"name": "Мой банк", "isCustom": true}],
                "categories": [{"name": "Кофе", "isCustom": true}],
                "entries": [{"bank": "Мой банк", "category": "Кофе", "percent": 5.5, "year": 2026, "month": 11}]
              }
            }
        """.trimIndent()

        val restored = BackupManager.importFromJSON(json.toInputStream())

        restored.cashback!!.entries shouldHaveSize 1
    }

    @Test
    fun `invalid percent is skipped`() {
        val json = """
            {
              "formatVersion": 3,
              "cashback": {
                "entries": [
                  {"bank": "A", "category": "B", "percent": 150, "year": 2026, "month": 11},
                  {"bank": "A", "category": "B", "percent": -1, "year": 2026, "month": 11}
                ]
              }
            }
        """.trimIndent()

        BackupManager.importFromJSON(json.toInputStream()).cashback!!.entries.shouldBeEmpty()
    }

    @Test
    fun `invalid month and year are skipped`() {
        val json = """
            {
              "formatVersion": 3,
              "cashback": {
                "entries": [
                  {"bank": "A", "category": "B", "percent": 5, "year": 2026, "month": 13},
                  {"bank": "A", "category": "B", "percent": 5, "year": 0, "month": 11}
                ]
              }
            }
        """.trimIndent()

        BackupManager.importFromJSON(json.toInputStream()).cashback!!.entries.shouldBeEmpty()
    }

    @Test
    fun `unknown settings enum values become null`() {
        val json = """
            {
              "formatVersion": 3,
              "settings": {
                "themeMode": "NEON",
                "currency": "USD",
                "idleThresholdDays": 7
              }
            }
        """.trimIndent()

        val settings = BackupManager.importFromJSON(json.toInputStream()).settings

        settings shouldNotBe null
        settings!!.themeMode shouldBe null
        settings.currency shouldBe Currency.USD
        settings.idleThresholdDays shouldBe 7
        settings.languageMode shouldBe null
        settings.privacyHideEnabled shouldBe null
    }

    @Test
    fun `empty cashback object yields empty non-null block`() {
        val json = """{"formatVersion":3,"categories":[],"cashback":{}}"""

        val restored = BackupManager.importFromJSON(json.toInputStream())

        restored.cashback shouldNotBe null
        restored.cashback!!.isEmpty shouldBe true
    }
}
