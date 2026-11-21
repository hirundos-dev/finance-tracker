package com.example.marle.feature.backup

import com.example.marle.data.Merchant
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.StringWriter

class CSVHelperTest {

    private fun String.toInputStream(): ByteArrayInputStream =
        ByteArrayInputStream(toByteArray(Charsets.UTF_8))

    private val merchant = Merchant(
        id = 9,
        name = "Кафе; \"у дома\"",
        keywords = "кофе, кафе",
        iconName = "LocalCafe",
        colorIndex = 4,
        imagePath = "11111111-2222-3333-4444-555555555555.jpg",
        presetKey = "",
        isCustom = true,
        sortOrder = 7
    )

    @Test
    fun `merchants_section_round_trip`() {
        val writer = StringWriter()
        CSVHelper.writeContent(
            writer = writer,
            categories = emptyList(),
            transactions = emptyList(),
            goals = emptyList(),
            merchants = listOf(merchant)
        )
        val content = writer.toString()

        content shouldContain "#MERCHANTS"
        content shouldContain "name;presetKey;keywords;iconName;colorIndex;imagePath;isCustom;sortOrder"

        val restored = CSVHelper.importFromCSV(content.toInputStream())
        restored.hasMerchants shouldBe true
        restored.merchants.single() shouldBe merchant.copy(id = 0)

        val oldBackup = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            Еда;EXPENSE;;Restaurant;2
        """.trimIndent()
        val oldRestored = CSVHelper.importFromCSV(oldBackup.toInputStream())
        oldRestored.hasMerchants shouldBe false
        oldRestored.merchants shouldBe emptyList()
    }
}
