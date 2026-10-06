package com.example.marle.utils

import com.example.marle.data.TransactionType
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.io.ByteArrayInputStream

class BackupManagerImportTest {

    private fun String.toInputStream(): ByteArrayInputStream =
        ByteArrayInputStream(toByteArray(Charsets.UTF_8))

    private fun buildJson(
        categories: List<Map<String, Any>> = emptyList(),
        transactions: List<Map<String, Any>> = emptyList()
    ): String {
        val catsArray = categories.joinToString(",") { cat ->
            """{"name":"${cat["name"]}","type":"${cat["type"]}","keywords":"${cat["keywords"] ?: ""}","iconName":"${cat["iconName"] ?: ""}","colorIndex":${cat["colorIndex"] ?: 0},"isDefault":${cat["isDefault"] ?: false}}"""
        }
        val txsArray = transactions.joinToString(",") { tx ->
            """{"amount":${tx["amount"]},"category":"${tx["category"]}","type":"${tx["type"]}","date":${tx["date"]},"note":"${tx["note"] ?: ""}"}"""
        }
        return """{"formatVersion":1,"exportDate":1721200000000,"categories":[$catsArray],"transactions":[$txsArray]}"""
    }

    @Test
    fun `import valid JSON with categories and transactions`() {
        val json = buildJson(
            categories = listOf(
                mapOf("name" to "Еда", "type" to "EXPENSE", "keywords" to "кафе", "iconName" to "Restaurant", "colorIndex" to 2)
            ),
            transactions = listOf(
                mapOf("amount" to 500.0, "category" to "Еда", "type" to "EXPENSE", "date" to 1721200000000L, "note" to "обед")
            )
        ).toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.categories shouldHaveSize 1
        result.categories[0].name shouldBe "Еда"
        result.categories[0].type shouldBe TransactionType.EXPENSE
        result.categories[0].iconName shouldBe "Restaurant"

        result.transactions shouldHaveSize 1
        result.transactions[0].amount shouldBe 500.0
        result.transactions[0].category shouldBe "Еда"
    }

    @Test
    fun `import JSON with INCOME type`() {
        val json = buildJson(
            categories = listOf(
                mapOf("name" to "Зарплата", "type" to "INCOME")
            ),
            transactions = listOf(
                mapOf("amount" to 150000.0, "category" to "Зарплата", "type" to "INCOME", "date" to 1721200000000L)
            )
        ).toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.categories[0].type shouldBe TransactionType.INCOME
        result.transactions[0].type shouldBe TransactionType.INCOME
    }

    @Test
    fun `import JSON with empty arrays`() {
        val json = """{"formatVersion":1,"exportDate":0,"categories":[],"transactions":[]}""".toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.categories shouldHaveSize 0
        result.transactions shouldHaveSize 0
    }

    @Test
    fun `import JSON with missing optional fields uses defaults`() {
        val json = """{"formatVersion":1,"exportDate":0,"categories":[{"name":"Test","type":"EXPENSE"}],"transactions":[{"amount":10.0,"category":"Test","type":"EXPENSE","date":0}]}""".toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.categories[0].keywords shouldBe ""
        result.categories[0].iconName shouldBe ""
        result.categories[0].colorIndex shouldBe 0
        result.categories[0].isDefault shouldBe false
        result.transactions[0].note shouldBe ""
    }

    @Test(expected = Exception::class)
    fun `import JSON with unsupported format version throws`() {
        val json = """{"formatVersion":99,"exportDate":0,"categories":[],"transactions":[]}""".toInputStream()

        BackupManager.importFromJSON(json)
    }

    @Test(expected = Exception::class)
    fun `import malformed JSON throws`() {
        val json = "not valid json".toInputStream()

        BackupManager.importFromJSON(json)
    }

    @Test
    fun `import JSON with multiple categories and transactions`() {
        val json = buildJson(
            categories = listOf(
                mapOf("name" to "Еда", "type" to "EXPENSE"),
                mapOf("name" to "Транспорт", "type" to "EXPENSE"),
                mapOf("name" to "Зарплата", "type" to "INCOME")
            ),
            transactions = listOf(
                mapOf("amount" to 500.0, "category" to "Еда", "type" to "EXPENSE", "date" to 1000L),
                mapOf("amount" to 200.0, "category" to "Транспорт", "type" to "EXPENSE", "date" to 2000L),
                mapOf("amount" to 100000.0, "category" to "Зарплата", "type" to "INCOME", "date" to 3000L)
            )
        ).toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.categories shouldHaveSize 3
        result.transactions shouldHaveSize 3
    }

    @Test
    fun `import JSON with isDefault true`() {
        val json = """{"formatVersion":1,"exportDate":0,"categories":[{"name":"Доход","type":"INCOME","isDefault":true}],"transactions":[]}""".toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.categories[0].isDefault shouldBe true
    }

    @Test(expected = Exception::class)
    fun `import JSON without expected keys throws`() {
        val json = """{"some":"config","value":1}""".toInputStream()

        BackupManager.importFromJSON(json)
    }

    @Test(expected = Exception::class)
    fun `import JSON object without arrays throws`() {
        val json = "{}".toInputStream()

        BackupManager.importFromJSON(json)
    }

    @Test
    fun `import JSON reads goal initial amount`() {
        val json = """{"formatVersion":2,"exportDate":0,"categories":[],"transactions":[],"goals":[{"name":"Отпуск","keyword":"отпуск","targetAmount":100000.0,"initialAmount":40000.0,"iconName":"Flight","colorIndex":1}]}""".toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.goals shouldHaveSize 1
        result.goals[0].initialAmount shouldBe 40000.0
    }

    @Test
    fun `import JSON without goal initial amount defaults to zero`() {
        val json = """{"formatVersion":2,"exportDate":0,"categories":[],"transactions":[],"goals":[{"name":"Отпуск","keyword":"отпуск","targetAmount":100000.0,"iconName":"","colorIndex":0}]}""".toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.goals shouldHaveSize 1
        result.goals[0].initialAmount shouldBe 0.0
    }
}
