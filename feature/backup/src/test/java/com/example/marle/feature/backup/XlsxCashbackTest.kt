package com.example.marle.feature.backup

import com.example.marle.data.Bank
import com.example.marle.data.CashbackBackupData
import com.example.marle.data.CashbackBackupEntry
import com.example.marle.data.CashbackCategory
import com.example.marle.data.Merchant
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.ByteArrayInputStream

class XlsxCashbackTest {

    private val ns = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private val rel = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private val pkg = "http://schemas.openxmlformats.org/package/2006/relationships"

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

    private fun cashback(
        banks: List<Bank> = listOf(bank),
        categories: List<CashbackCategory> = listOf(category),
        entries: List<CashbackBackupEntry> = listOf(entry)
    ) = CashbackBackupData(banks, categories, entries)

    @Test
    fun `write includes three cashback sheets`() {
        val bytes = XlsxWriter.write(emptyList(), emptyList(), emptyList(), cashback())

        val parts = XlsxTestFixtures.unzip(bytes)
        parts.containsKey("xl/worksheets/sheet4.xml") shouldBe true
        parts.containsKey("xl/worksheets/sheet5.xml") shouldBe true
        parts.containsKey("xl/worksheets/sheet6.xml") shouldBe true

        val workbook = XlsxTestFixtures.text(bytes, "xl/workbook.xml")
        workbook shouldContain "CashbackBanks"
        workbook shouldContain "CashbackCategories"
        workbook shouldContain "CashbackEntries"
    }

    @Test
    fun `xlsx round-trip preserves cashback`() {
        val restored = XlsxReader.read(XlsxWriter.write(emptyList(), emptyList(), emptyList(), cashback()))

        val restoredCashback = restored.cashback
        restoredCashback shouldNotBe null
        restoredCashback!!.banks.single().name shouldBe bank.name
        restoredCashback.banks.single().colorIndex shouldBe bank.colorIndex
        restoredCashback.banks.single().logoKey shouldBe bank.logoKey
        restoredCashback.banks.single().isCustom shouldBe true
        restoredCashback.categories.single().name shouldBe category.name
        restoredCashback.categories.single().iconName shouldBe category.iconName
        restoredCashback.categories.single().colorIndex shouldBe category.colorIndex
        restoredCashback.categories.single().isCustom shouldBe true
        restoredCashback.entries.single() shouldBe entry
    }

    @Test
    fun `empty cashback sheets yield non-null empty block`() {
        val restored = XlsxReader.read(
            XlsxWriter.write(emptyList(), emptyList(), emptyList(), CashbackBackupData())
        )

        restored.cashback shouldNotBe null
        restored.cashback!!.isEmpty shouldBe true
    }

    @Test
    fun `workbook with only three original sheets yields null cashback`() {
        val restored = XlsxReader.read(threeSheetPackage())

        restored.cashback shouldBe null
    }

    @Test
    fun `invalid percent month or year is skipped`() {
        val sheet = sheet(
            "bank;category;percent;year;month",
            listOf(
                listOf(text("A2", "Банк"), text("B2", "Категория"), num("C2", "150"), num("D2", "2026"), num("E2", "11")),
                listOf(text("A3", "Банк"), text("B3", "Категория"), num("C3", "5"), num("D3", "2026"), num("E3", "13")),
                listOf(text("A4", "Банк"), text("B4", "Категория"), num("C4", "5"), num("D4", "0"), num("E4", "11")),
                listOf(text("A5", "Банк"), text("B5", "Категория"), num("C5", "5"), num("D5", "2026"), num("E5", "11"))
            )
        )

        val restored = XlsxReader.read(packageWith(mapOf("sheet6" to sheet)))

        restored.cashback!!.entries shouldHaveSize 1
        restored.cashback!!.entries.single().percent shouldBe 5.0
    }

    @Test
    fun `names with xml special chars survive round-trip`() {
        val trickyBank = bank.copy(name = "A&B <C> \"D\"")
        val trickyCategory = category.copy(name = "R&D <special>")
        val trickyEntry = entry.copy(bankName = trickyBank.name, categoryName = trickyCategory.name)

        val restored = XlsxReader.read(
            XlsxWriter.write(
                emptyList(),
                emptyList(),
                emptyList(),
                cashback(listOf(trickyBank), listOf(trickyCategory), listOf(trickyEntry))
            )
        )

        restored.cashback!!.banks.single().name shouldBe trickyBank.name
        restored.cashback!!.categories.single().name shouldBe trickyCategory.name
        restored.cashback!!.entries.single().bankName shouldBe trickyBank.name
        restored.cashback!!.entries.single().categoryName shouldBe trickyCategory.name
    }

    @Test
    fun `merchants_sheet_round_trip`() {
        val merchant = Merchant(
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

        val bytes = XlsxWriter.write(emptyList(), emptyList(), emptyList(), merchants = listOf(merchant))

        XlsxTestFixtures.text(bytes, "xl/workbook.xml") shouldContain "Merchants"
        val restored = XlsxReader.read(bytes)
        restored.hasMerchants shouldBe true
        restored.merchants.single() shouldBe merchant.copy(id = 0)

        val oldRestored = XlsxReader.read(XlsxWriter.write(emptyList(), emptyList(), emptyList()))
        oldRestored.hasMerchants shouldBe false
        oldRestored.merchants shouldBe emptyList()
    }

    // ===== сборка xlsx вручную =====

    private fun text(ref: String, value: String): String =
        "<c r=\"$ref\" t=\"inlineStr\"><is><t xml:space=\"preserve\">$value</t></is></c>"

    private fun num(ref: String, value: String): String = "<c r=\"$ref\"><v>$value</v></c>"

    private fun sheet(header: String, rows: List<List<String>>): String {
        val headerCells = header.split(';').mapIndexed { index, name ->
            text("${('A' + index)}$1", name)
        }.joinToString("")
        val body = rows.mapIndexed { index, cells ->
            "<row r=\"${index + 2}\">${cells.joinToString("")}</row>"
        }.joinToString("")
        return """<?xml version="1.0"?><worksheet xmlns="$ns"><sheetData>""" +
            "<row r=\"1\">$headerCells</row>$body</sheetData></worksheet>"
    }

    private fun packageWith(overrides: Map<String, String>): ByteArray {
        val names = listOf(
            "Categories", "Transactions", "Goals", "CashbackBanks", "CashbackCategories", "CashbackEntries"
        )
        val parts = linkedMapOf<String, String>()
        parts["xl/workbook.xml"] = """<?xml version="1.0"?><workbook xmlns="$ns" xmlns:r="$rel"><sheets>""" +
            names.mapIndexed { index, name -> "<sheet name=\"$name\" sheetId=\"${index + 1}\" r:id=\"rId${index + 1}\"/>" }
                .joinToString("") + "</sheets></workbook>"
        parts["xl/_rels/workbook.xml.rels"] = """<?xml version="1.0"?><Relationships xmlns="$pkg">""" +
            (1..6).joinToString("") { "<Relationship Id=\"rId$it\" Type=\"$rel/worksheet\" Target=\"worksheets/sheet$it.xml\"/>" } +
            "<Relationship Id=\"rId7\" Type=\"$rel/styles\" Target=\"styles.xml\"/></Relationships>"
        for (i in 1..6) {
            parts["xl/worksheets/sheet$i.xml"] = overrides["sheet$i"] ?: emptySheet()
        }
        return XlsxTestFixtures.zip(parts)
    }

    private fun threeSheetPackage(): ByteArray {
        val names = listOf("Categories", "Transactions", "Goals")
        val parts = linkedMapOf<String, String>()
        parts["xl/workbook.xml"] = """<?xml version="1.0"?><workbook xmlns="$ns" xmlns:r="$rel"><sheets>""" +
            names.mapIndexed { index, name -> "<sheet name=\"$name\" sheetId=\"${index + 1}\" r:id=\"rId${index + 1}\"/>" }
                .joinToString("") + "</sheets></workbook>"
        parts["xl/_rels/workbook.xml.rels"] = """<?xml version="1.0"?><Relationships xmlns="$pkg">""" +
            (1..3).joinToString("") { "<Relationship Id=\"rId$it\" Type=\"$rel/worksheet\" Target=\"worksheets/sheet$it.xml\"/>" } +
            "<Relationship Id=\"rId4\" Type=\"$rel/styles\" Target=\"styles.xml\"/></Relationships>"
        for (i in 1..3) {
            parts["xl/worksheets/sheet$i.xml"] = emptySheet()
        }
        return XlsxTestFixtures.zip(parts)
    }

    private fun emptySheet(): String =
        """<?xml version="1.0"?><worksheet xmlns="$ns"><sheetData/></worksheet>"""
}
