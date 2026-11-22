package com.example.marle.feature.backup

import com.example.marle.data.Category
import com.example.marle.data.Goal
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.Instant

class XlsxReaderTest {

    private val ns = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private val rel = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private val pkg = "http://schemas.openxmlformats.org/package/2006/relationships"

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
    fun `round-trip through writer preserves all fields`() {
        val tricky = transaction.copy(note = "a;b\"c\nd=SUM(A1)")
        val data = XlsxReader.read(
            XlsxWriter.write(listOf(category), listOf(tricky), listOf(goal))
        )

        data.categories shouldBe listOf(category)
        data.transactions shouldBe listOf(tricky)
        data.goals shouldBe listOf(goal)
    }

    @Test
    fun `reads legacy goals sheet with visual columns and no deadline`() {
        val goalsSheet = """<?xml version="1.0"?><worksheet xmlns="$ns"><sheetData>""" +
            "<row r=\"1\">" +
            inline("A1", "name") + inline("B1", "keyword") + inline("C1", "targetAmount") +
            inline("D1", "iconName") + inline("E1", "colorIndex") + inline("F1", "initialAmount") +
            "</row><row r=\"2\">" +
            inline("A2", "Отпуск") + inline("B2", "отпуск") + "<c r=\"C2\"><v>200000</v></c>" +
            inline("D2", "Flight") + "<c r=\"E2\"><v>1</v></c>" + "<c r=\"F2\"><v>85000</v></c>" +
            "</row></sheetData></worksheet>"
        val emptySheet = """<?xml version="1.0"?><worksheet xmlns="$ns"><sheetData/></worksheet>"""

        val data = XlsxReader.read(packageXml(emptySheet, goalsSheet = goalsSheet))

        data.goals shouldBe listOf(
            Goal(
                name = "Отпуск", keyword = "отпуск",
                targetAmountMinor = 20_000_000L, initialAmountMinor = 8_500_000L,
                deadlineEpochDay = null
            )
        )
    }

    @Test
    fun `round-trip preserves note starting with equals`() {
        val tricky = transaction.copy(note = "=1+1")
        val data = XlsxReader.read(
            XlsxWriter.write(emptyList(), listOf(tricky), emptyList())
        )

        data.transactions shouldHaveSize 1
        data.transactions[0].note shouldBe "=1+1"
    }

    @Test
    fun `empty workbook parses to empty lists`() {
        val data = XlsxReader.read(XlsxWriter.write(emptyList(), emptyList(), emptyList()))

        data.categories shouldBe emptyList()
        data.transactions shouldBe emptyList()
        data.goals shouldBe emptyList()
    }

    @Test
    fun `reads shared strings like real Excel`() {
        val shared = """<?xml version="1.0"?><sst xmlns="$ns" count="8" uniqueCount="8">""" +
            "<si><t>date</t></si><si><t>type</t></si><si><t>category</t></si><si><t>amount</t></si>" +
            "<si><t>note</t></si><si><t>EXPENSE</t></si><si><t>Еда</t></si><si><t>обед</t></si></sst>"
        val sheet = """<?xml version="1.0"?><worksheet xmlns="$ns"><sheetData>""" +
            "<row r=\"1\">" +
            "<c r=\"A1\" t=\"s\"><v>0</v></c><c r=\"B1\" t=\"s\"><v>1</v></c>" +
            "<c r=\"C1\" t=\"s\"><v>2</v></c><c r=\"D1\" t=\"s\"><v>3</v></c>" +
            "<c r=\"E1\" t=\"s\"><v>4</v></c></row>" +
            "<row r=\"2\"><c r=\"A2\"><v>25569</v></c><c r=\"B2\" t=\"s\"><v>5</v></c>" +
            "<c r=\"C2\" t=\"s\"><v>6</v></c><c r=\"D2\"><v>500</v></c><c r=\"E2\" t=\"s\"><v>7</v></c></row>" +
            "</sheetData></worksheet>"

        val data = XlsxReader.read(packageXml(sheet, shared))

        data.transactions shouldHaveSize 1
        data.transactions[0].category shouldBe "Еда"
        data.transactions[0].note shouldBe "обед"
        data.transactions[0].amountMinor shouldBe 50_000L
        data.transactions[0].type shouldBe TransactionType.EXPENSE
        data.transactions[0].date shouldBe ExcelDate.fromSerial(25569.0)
    }

    @Test
    fun `maps columns by header not position`() {
        val sheet = """<?xml version="1.0"?><worksheet xmlns="$ns"><sheetData>""" +
            "<row r=\"1\">" +
            inline("A1", "note") + inline("B1", "category") + inline("C1", "amount") +
            inline("D1", "date") + inline("E1", "type") +
            "</row><row r=\"2\">" +
            inline("A2", "обед") + inline("B2", "Еда") + "<c r=\"C2\"><v>500</v></c>" +
            "<c r=\"D2\"><v>25569</v></c>" + inline("E2", "EXPENSE") +
            "</row></sheetData></worksheet>"

        val data = XlsxReader.read(packageXml(sheet))

        data.transactions shouldHaveSize 1
        data.transactions[0].note shouldBe "обед"
        data.transactions[0].category shouldBe "Еда"
        data.transactions[0].amountMinor shouldBe 50_000L
    }

    @Test
    fun `parses amount entered as text with comma`() {
        val sheet = """<?xml version="1.0"?><worksheet xmlns="$ns"><sheetData>""" +
            "<row r=\"1\">" +
            inline("A1", "date") + inline("B1", "type") + inline("C1", "category") +
            inline("D1", "amount") + inline("E1", "note") +
            "</row><row r=\"2\">" +
            "<c r=\"A2\"><v>25569</v></c>" + inline("B2", "EXPENSE") + inline("C2", "Еда") +
            inline("D2", "1234,56") + inline("E2", "обед") +
            "</row></sheetData></worksheet>"

        val data = XlsxReader.read(packageXml(sheet))

        data.transactions[0].amountMinor shouldBe 123_456L
    }

    @Test
    fun `invalid date row is skipped and logged`() {
        val sheet = """<?xml version="1.0"?><worksheet xmlns="$ns"><sheetData>""" +
            "<row r=\"1\">" +
            inline("A1", "date") + inline("B1", "type") + inline("C1", "category") +
            inline("D1", "amount") + inline("E1", "note") +
            "</row><row r=\"2\">" +
            inline("A2", "не-дата") + inline("B2", "EXPENSE") + inline("C2", "Еда") +
            "<c r=\"D2\"><v>100</v></c>" + inline("E2", "кофе") +
            "</row><row r=\"3\">" +
            "<c r=\"A3\"><v>25569</v></c>" + inline("B3", "EXPENSE") + inline("C3", "Еда") +
            "<c r=\"D3\"><v>200</v></c>" + inline("E3", "обед") +
            "</row></sheetData></worksheet>"

        val data = XlsxReader.read(packageXml(sheet))

        data.transactions shouldHaveSize 1
        data.transactions[0].amountMinor shouldBe 20_000L
        data.errors shouldHaveSize 1
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects workbook without known sheets`() {
        val parts = linkedMapOf(
            "xl/workbook.xml" to
                """<?xml version="1.0"?><workbook xmlns="$ns" xmlns:r="$rel"><sheets>""" +
                "<sheet name=\"Sheet1\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>",
            "xl/_rels/workbook.xml.rels" to
                """<?xml version="1.0"?><Relationships xmlns="$pkg">""" +
                "<Relationship Id=\"rId1\" Type=\"$rel/worksheet\" " +
                "Target=\"worksheets/sheet1.xml\"/></Relationships>",
            "xl/worksheets/sheet1.xml" to
                """<?xml version="1.0"?><worksheet xmlns="$ns"><sheetData/></worksheet>"""
        )

        XlsxReader.read(XlsxTestFixtures.zip(parts))
    }

    @Test(expected = Exception::class)
    fun `rejects DOCTYPE to block XXE`() {
        val shared = """<?xml version="1.0"?>""" +
            "<!DOCTYPE sst [<!ENTITY xxe SYSTEM \"file:///etc/passwd\">]>" +
            """<sst xmlns="$ns"><si><t>&xxe;</t></si></sst>"""
        val sheet = """<?xml version="1.0"?><worksheet xmlns="$ns"><sheetData>""" +
            "<row r=\"1\">" + inline("A1", "date") + "</row>" +
            "</sheetData></worksheet>"

        XlsxReader.read(packageXml(sheet, shared))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `unzip rejects payload over max bytes`() {
        XlsxReader.unzip(XlsxWriter.write(emptyList(), emptyList(), emptyList()), maxBytes = 16)
    }

    private fun inline(ref: String, text: String): String =
        "<c r=\"$ref\" t=\"inlineStr\"><is><t xml:space=\"preserve\">$text</t></is></c>"

    private fun packageXml(
        transactionsSheet: String,
        shared: String? = null,
        goalsSheet: String? = null
    ): ByteArray {
        val parts = linkedMapOf(
            "xl/workbook.xml" to
                """<?xml version="1.0"?><workbook xmlns="$ns" xmlns:r="$rel"><sheets>""" +
                "<sheet name=\"Categories\" sheetId=\"1\" r:id=\"rId1\"/>" +
                "<sheet name=\"Transactions\" sheetId=\"2\" r:id=\"rId2\"/>" +
                "<sheet name=\"Goals\" sheetId=\"3\" r:id=\"rId3\"/></sheets></workbook>",
            "xl/_rels/workbook.xml.rels" to
                """<?xml version="1.0"?><Relationships xmlns="$pkg">""" +
                "<Relationship Id=\"rId1\" Type=\"$rel/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
                "<Relationship Id=\"rId2\" Type=\"$rel/worksheet\" Target=\"worksheets/sheet2.xml\"/>" +
                "<Relationship Id=\"rId3\" Type=\"$rel/worksheet\" Target=\"worksheets/sheet3.xml\"/>" +
                "</Relationships>",
            "xl/worksheets/sheet2.xml" to transactionsSheet
        )
        if (shared != null) parts["xl/sharedStrings.xml"] = shared
        if (goalsSheet != null) parts["xl/worksheets/sheet3.xml"] = goalsSheet
        return XlsxTestFixtures.zip(parts)
    }
}