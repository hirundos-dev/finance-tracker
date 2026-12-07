package com.example.marle.feature.backup

import com.example.marle.data.Category
import com.example.marle.data.Goal
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.junit.Test
import java.time.Instant

class XlsxWriterTest {

    private val category = Category(
        id = 0, name = "Еда", type = TransactionType.EXPENSE,
        keywords = "кафе,ресторан", iconName = "Restaurant", colorIndex = 2
    )
    private val transaction = Transaction(
        id = 0, amountMinor = 50_000L, category = "Еда", type = TransactionType.EXPENSE,
        date = Instant.parse("2026-07-17T11:30:45.123Z").toEpochMilli(), note = "обед"
    )
    private val goal = Goal(
        id = 0, name = "Отпуск", keyword = "отпуск", targetAmountMinor = 20_000_000L,
        initialAmountMinor = 8_500_000L, deadlineEpochDay = 20_135L,
        createdAtEpochDay = 20_000L
    )

    @Test
    fun `write produces a zip with all expected parts`() {
        val bytes = XlsxWriter.write(listOf(category), listOf(transaction), listOf(goal))

        byteArrayOf(0x50, 0x4B, 0x03, 0x04).forEachIndexed { i, b -> bytes[i] shouldBe b }

        XlsxTestFixtures.unzip(bytes).keys shouldContainAll listOf(
            "[Content_Types].xml", "_rels/.rels", "docProps/core.xml", "docProps/app.xml",
            "xl/workbook.xml", "xl/_rels/workbook.xml.rels", "xl/styles.xml",
            "xl/worksheets/sheet1.xml", "xl/worksheets/sheet2.xml", "xl/worksheets/sheet3.xml"
        )
    }

    @Test
    fun `transaction sheet has inline text, numeric amount and date serial`() {
        val sheet = XlsxTestFixtures.text(
            XlsxWriter.write(emptyList(), listOf(transaction), emptyList()),
            "xl/worksheets/sheet2.xml"
        )

        sheet shouldContain "<t xml:space=\"preserve\">обед</t>"
        sheet shouldContain "<v>500</v>"
        sheet shouldContain java.math.BigDecimal.valueOf(ExcelDate.toSerial(transaction.date)).toPlainString()
    }

    @Test
    fun `xml special chars are escaped`() {
        val evil = transaction.copy(note = "a<b&c\"d")
        val sheet = XlsxTestFixtures.text(
            XlsxWriter.write(emptyList(), listOf(evil), emptyList()),
            "xl/worksheets/sheet2.xml"
        )

        sheet shouldContain "a&lt;b&amp;c&quot;d"
    }

    @Test
    fun `formula-looking text stays an inline string`() {
        val evil = transaction.copy(note = "=1+1")
        val sheet = XlsxTestFixtures.text(
            XlsxWriter.write(emptyList(), listOf(evil), emptyList()),
            "xl/worksheets/sheet2.xml"
        )

        sheet shouldContain "<t xml:space=\"preserve\">=1+1</t>"
    }

    @Test
    fun `amount is written in rubles from minor units`() {
        val odd = transaction.copy(amountMinor = 3333L)
        val sheet = XlsxTestFixtures.text(
            XlsxWriter.write(emptyList(), listOf(odd), emptyList()),
            "xl/worksheets/sheet2.xml"
        )

        sheet shouldContain "<v>33.33</v>"
    }

    @Test
    fun `goal sheet keeps initial amount`() {
        val sheet = XlsxTestFixtures.text(
            XlsxWriter.write(emptyList(), emptyList(), listOf(goal)),
            "xl/worksheets/sheet3.xml"
        )

        sheet shouldContain "<v>200000</v>"
        sheet shouldContain "<v>85000</v>"
        sheet shouldContain "<t xml:space=\"preserve\">Отпуск</t>"
    }

    @Test
    fun `goal sheet writes deadline and creation date as numbers without visual columns`() {
        val sheet = XlsxTestFixtures.text(
            XlsxWriter.write(emptyList(), emptyList(), listOf(goal)),
            "xl/worksheets/sheet3.xml"
        )

        sheet shouldContain "<t xml:space=\"preserve\">deadlineEpochDay</t>"
        sheet shouldContain "<t xml:space=\"preserve\">createdAtEpochDay</t>"
        sheet shouldContain "<c r=\"D2\"><v>20135</v></c>"
        sheet shouldContain "<c r=\"F2\"><v>20000</v></c>"
        sheet shouldNotContain "iconName"
        sheet shouldNotContain "colorIndex"
    }

    @Test
    fun `goal sheet writes empty deadline cell when goal has no date`() {
        val sheet = XlsxTestFixtures.text(
            XlsxWriter.write(emptyList(), emptyList(), listOf(goal.copy(deadlineEpochDay = null))),
            "xl/worksheets/sheet3.xml"
        )

        sheet shouldContain "<t xml:space=\"preserve\">deadlineEpochDay</t>"
        sheet shouldContain "<c r=\"D2\"/>"
    }
}