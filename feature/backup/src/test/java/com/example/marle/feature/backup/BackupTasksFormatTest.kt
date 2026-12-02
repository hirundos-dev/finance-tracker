package com.example.marle.feature.backup

import com.example.marle.data.Task
import com.example.marle.data.TaskStatus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.StringWriter

class BackupTasksFormatTest {

    private fun String.toInputStream(): ByteArrayInputStream =
        ByteArrayInputStream(toByteArray(Charsets.UTF_8))

    private val task = Task(
        id = 12,
        title = "Позвонить; срочно",
        status = TaskStatus.IN_PROGRESS,
        isDone = false,
        createdAtMillis = 1_700_000_000_000L,
        statusChangedAtMillis = 1_700_000_100_000L,
        description = "Описание\nв две строки",
        tag = "Работа",
        deadlineEpochDay = 20_000L,
        informerTitle = "Напоминание",
        informerDescription = "Детали напоминания"
    )

    @Test
    fun `json round trip preserves tasks`() {
        val json = BackupManager.buildJSON(
            categories = emptyList(),
            transactions = emptyList(),
            goals = emptyList(),
            tasks = listOf(task)
        )

        val restored = BackupManager.importFromJSON(json.toInputStream())

        restored.hasTasks shouldBe true
        restored.tasks shouldBe listOf(task.copy(id = 0))
    }

    @Test
    fun `json without tasks block reports no tasks`() {
        val json = """{"formatVersion":3,"exportDate":0,"categories":[],"transactions":[],"goals":[]}"""

        val restored = BackupManager.importFromJSON(json.toInputStream())

        restored.hasTasks shouldBe false
        restored.tasks shouldBe emptyList()
    }

    @Test
    fun `csv round trip preserves tasks`() {
        val writer = StringWriter()
        CSVHelper.writeContent(
            writer = writer,
            categories = emptyList(),
            transactions = emptyList(),
            tasks = listOf(task)
        )
        val content = writer.toString()

        content shouldContain "#TASKS"
        val restored = CSVHelper.importFromCSV(content.toInputStream())
        restored.hasTasks shouldBe true
        restored.tasks shouldBe listOf(task.copy(id = 0))
    }

    @Test
    fun `old csv without tasks section reports no tasks`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            Еда;EXPENSE;;Restaurant;2
        """.trimIndent()

        val restored = CSVHelper.importFromCSV(csv.toInputStream())

        restored.hasTasks shouldBe false
        restored.tasks shouldBe emptyList()
    }

    @Test
    fun `xlsx round trip preserves tasks`() {
        val bytes = XlsxWriter.write(
            categories = emptyList(),
            transactions = emptyList(),
            goals = emptyList(),
            tasks = listOf(task)
        )

        XlsxTestFixtures.text(bytes, "xl/workbook.xml") shouldContain "Tasks"
        val restored = XlsxReader.read(bytes)
        restored.hasTasks shouldBe true
        restored.tasks shouldBe listOf(task.copy(id = 0))
    }

    @Test
    fun `xlsx without tasks sheet reports no tasks`() {
        val restored = XlsxReader.read(packageWithoutTasks())

        restored.hasTasks shouldBe false
        restored.tasks shouldBe emptyList()
    }

    private fun packageWithoutTasks(): ByteArray {
        val ns = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
        val rel = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
        val pkg = "http://schemas.openxmlformats.org/package/2006/relationships"
        val names = listOf("Categories", "Transactions", "Goals")
        val parts = linkedMapOf<String, String>()
        parts["xl/workbook.xml"] =
            """<?xml version="1.0"?><workbook xmlns="$ns" xmlns:r="$rel"><sheets>""" +
                names.mapIndexed { index, name ->
                    "<sheet name=\"$name\" sheetId=\"${index + 1}\" r:id=\"rId${index + 1}\"/>"
                }.joinToString("") + "</sheets></workbook>"
        parts["xl/_rels/workbook.xml.rels"] =
            """<?xml version="1.0"?><Relationships xmlns="$pkg">""" +
                (1..3).joinToString("") {
                    "<Relationship Id=\"rId$it\" Type=\"$rel/worksheet\" Target=\"worksheets/sheet$it.xml\"/>"
                } +
                "<Relationship Id=\"rId4\" Type=\"$rel/styles\" Target=\"styles.xml\"/></Relationships>"
        for (i in 1..3) {
            parts["xl/worksheets/sheet$i.xml"] =
                """<?xml version="1.0"?><worksheet xmlns="$ns"><sheetData/></worksheet>"""
        }
        return XlsxTestFixtures.zip(parts)
    }
}
