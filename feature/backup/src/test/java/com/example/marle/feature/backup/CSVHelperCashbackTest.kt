package com.example.marle.feature.backup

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
import java.io.StringWriter

class CSVHelperCashbackTest {

    private fun String.toInputStream(): ByteArrayInputStream =
        ByteArrayInputStream(toByteArray(Charsets.UTF_8))

    private fun csv(
        banks: List<Bank> = emptyList(),
        categories: List<CashbackCategory> = emptyList(),
        entries: List<CashbackBackupEntry> = emptyList()
    ): String {
        val writer = StringWriter()
        CSVHelper.writeContent(
            writer = writer,
            categories = emptyList(),
            transactions = emptyList(),
            goals = emptyList(),
            cashback = CashbackBackupData(banks, categories, entries)
        )
        return writer.toString()
    }

    private val bank = Bank(
        id = 1,
        name = "Мой банк",
        presetKey = "",
        colorIndex = 4,
        logoKey = "custom_bank",
        isCustom = true
    )
    private val category = CashbackCategory(
        id = 2,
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

    @Test
    fun `writeContent writes cashback sections before categories`() {
        val content = csv(listOf(bank), listOf(category), listOf(entry))

        val banksIndex = content.indexOf("#CASHBACK_BANKS")
        val categoriesIndex = content.indexOf("#CASHBACK_CATEGORIES")
        val entriesIndex = content.indexOf("#CASHBACK_ENTRIES")
        val spendCategoriesIndex = content.indexOf("#CATEGORIES")

        (banksIndex >= 0) shouldBe true
        (categoriesIndex >= 0) shouldBe true
        (entriesIndex >= 0) shouldBe true
        (banksIndex < spendCategoriesIndex) shouldBe true
        (categoriesIndex < spendCategoriesIndex) shouldBe true
        (entriesIndex < spendCategoriesIndex) shouldBe true
    }

    @Test
    fun `csv round-trip preserves cashback`() {
        val restored = CSVHelper.importFromCSV(
            csv(listOf(bank), listOf(category), listOf(entry)).toInputStream()
        )

        val cashback = restored.cashback
        cashback shouldNotBe null
        cashback!!.banks.single().name shouldBe bank.name
        cashback.banks.single().colorIndex shouldBe bank.colorIndex
        cashback.banks.single().logoKey shouldBe bank.logoKey
        cashback.banks.single().isCustom shouldBe true
        cashback.categories.single().name shouldBe category.name
        cashback.categories.single().iconName shouldBe category.iconName
        cashback.categories.single().colorIndex shouldBe category.colorIndex
        cashback.categories.single().isCustom shouldBe true
        cashback.entries.single() shouldBe entry
    }

    @Test
    fun `old csv without cashback sections yields null`() {
        val old = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            Еда;EXPENSE;;Restaurant;2
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 14:30;EXPENSE;Еда;500.00;обед
        """.trimIndent()

        CSVHelper.importFromCSV(old.toInputStream()).cashback shouldBe null
    }

    @Test
    fun `empty cashback sections yield non-null empty block`() {
        val empty = """
            #FINANCETRACKER BACKUP v1
            #CASHBACK_BANKS
            name;presetKey;colorIndex;logoKey;isCustom
            #CASHBACK_CATEGORIES
            name;presetKey;isCustom;iconName;colorIndex
            #CASHBACK_ENTRIES
            bank;category;percent;year;month
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
        """.trimIndent()

        val cashback = CSVHelper.importFromCSV(empty.toInputStream()).cashback

        cashback shouldNotBe null
        cashback!!.isEmpty shouldBe true
    }

    @Test
    fun `names with delimiters quotes and newline survive`() {
        val trickyBank = bank.copy(name = "Кафе; \"у дома\"\n2 этаж")
        val trickyCategory = category.copy(name = "Еда \"вне дома\"")

        val restored = CSVHelper.importFromCSV(
            csv(
                banks = listOf(trickyBank),
                categories = listOf(trickyCategory),
                entries = listOf(
                    entry.copy(
                        bankName = trickyBank.name,
                        categoryName = trickyCategory.name
                    )
                )
            ).toInputStream()
        )

        restored.cashback!!.banks.single().name shouldBe trickyBank.name
        restored.cashback!!.categories.single().name shouldBe trickyCategory.name
        restored.cashback!!.entries.single().bankName shouldBe trickyBank.name
        restored.cashback!!.entries.single().categoryName shouldBe trickyCategory.name
    }

    @Test
    fun `percent accepts comma and dot`() {
        val raw = """
            #FINANCETRACKER BACKUP v1
            #CASHBACK_ENTRIES
            bank;category;percent;year;month
            Банк;Категория;5,5;2026;11
            Банк;Другая;5.5;2026;11
        """.trimIndent()

        val entries = CSVHelper.importFromCSV(raw.toInputStream()).cashback!!.entries

        entries shouldHaveSize 2
        entries.map { it.percent } shouldBe listOf(5.5, 5.5)
    }

    @Test
    fun `invalid cashback rows are skipped`() {
        val raw = """
            #FINANCETRACKER BACKUP v1
            #CASHBACK_ENTRIES
            bank;category;percent;year;month
            Банк;Категория;150;2026;11
            Банк;Категория;5;2026;13
            ;Категория;5;2026;11
            Банк;;5;2026;11
            Банк;Категория;5;0;11
            Банк;Категория;5;2026;11
        """.trimIndent()

        val entries = CSVHelper.importFromCSV(raw.toInputStream()).cashback!!.entries

        entries shouldHaveSize 1
        entries.single().percent shouldBe 5.0
    }

    @Test
    fun `formula-like cashback name is neutralized and restored`() {
        val formulaBank = bank.copy(name = "=bank")
        val formulaCategory = category.copy(name = "+category")

        val content = csv(
            banks = listOf(formulaBank),
            categories = listOf(formulaCategory),
            entries = listOf(entry.copy(bankName = formulaBank.name, categoryName = formulaCategory.name))
        )

        content.contains("'=bank") shouldBe true
        val restored = CSVHelper.importFromCSV(content.toInputStream())
        restored.cashback!!.banks.single().name shouldBe "=bank"
        restored.cashback!!.categories.single().name shouldBe "+category"
        restored.cashback!!.entries.single().bankName shouldBe "=bank"
    }
}
