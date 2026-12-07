package com.example.marle.feature.backup

import com.example.marle.data.Category
import com.example.marle.data.Goal
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.json.JSONObject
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
        result.transactions[0].amountMinor shouldBe 50_000L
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
        result.goals[0].initialAmountMinor shouldBe 4_000_000L
    }

    @Test
    fun `import JSON without goal initial amount defaults to zero`() {
        val json = """{"formatVersion":2,"exportDate":0,"categories":[],"transactions":[],"goals":[{"name":"Отпуск","keyword":"отпуск","targetAmount":100000.0,"iconName":"","colorIndex":0}]}""".toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.goals shouldHaveSize 1
        result.goals[0].initialAmountMinor shouldBe 0L
    }

    @Test
    fun `import old JSON goal without deadline gives null`() {
        val json = """{"formatVersion":2,"exportDate":0,"categories":[],"transactions":[],"goals":[{"name":"Отпуск","keyword":"отпуск","targetAmount":100000.0,"initialAmount":40000.0,"iconName":"Flight","colorIndex":1}]}""".toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.goals.single().deadlineEpochDay shouldBe null
        result.goals.single().createdAtEpochDay shouldBe null
    }

    @Test
    fun `import JSON goal with null deadline gives null`() {
        val json = """{"formatVersion":2,"exportDate":0,"categories":[],"transactions":[],"goals":[{"name":"Отпуск","keyword":"отпуск","targetAmount":100000.0,"initialAmount":40000.0,"deadlineEpochDay":null}]}""".toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.goals.single().deadlineEpochDay shouldBe null
    }

    @Test
    fun `json round-trip preserves goal deadline and creation date without legacy visual keys`() {
        val deadline = 20_135L
        val created = 20_000L
        val goal = Goal(
            name = "Отпуск", keyword = "отпуск",
            targetAmountMinor = 10_000_000L, initialAmountMinor = 4_000_000L,
            deadlineEpochDay = deadline, createdAtEpochDay = created
        )

        val json = BackupManager.buildJSON(emptyList(), emptyList(), listOf(goal))
        val goalObject = JSONObject(json).getJSONArray("goals").getJSONObject(0)
        val restored = BackupManager.importFromJSON(json.toInputStream())

        goalObject.getLong("deadlineEpochDay") shouldBe deadline
        goalObject.getLong("createdAtEpochDay") shouldBe created
        goalObject.has("iconName") shouldBe false
        goalObject.has("colorIndex") shouldBe false
        restored.goals.single().deadlineEpochDay shouldBe deadline
        restored.goals.single().createdAtEpochDay shouldBe created
    }

    @Test
    fun `imports old json without amountMinor`() {
        val json = """{"formatVersion":2,"categories":[],"goals":[],"transactions":[
            {"amount":33.33,"category":"Еда","type":"EXPENSE","date":1000,"note":"обед"}]}"""
        val data = BackupManager.importFromJSON(json.toInputStream())

        data.transactions.single().amountMinor shouldBe 3333L
    }

    @Test
    fun `import prefers amountMinor over legacy amount`() {
        val json = """{"formatVersion":2,"categories":[],"goals":[],"transactions":[
            {"amount":1.0,"amountMinor":9999,"category":"Еда","type":"EXPENSE","date":1000,"note":"обед"}]}"""
        val data = BackupManager.importFromJSON(json.toInputStream())

        data.transactions.single().amountMinor shouldBe 9999L
    }

    @Test
    fun `exports both amount and amountMinor`() {
        val json = BackupManager.buildJSON(
            emptyList(),
            listOf(
                Transaction(
                    amountMinor = 3333L, category = "Еда",
                    type = TransactionType.EXPENSE, date = 1000, note = "обед"
                )
            ),
            emptyList()
        )

        json.contains("\"amountMinor\": 3333") shouldBe true
        json.contains("\"formatVersion\": 3") shouldBe true
    }

    // ==== Round-trip: buildJSON (ядро экспорта) → importFromJSON ====
    @Test
    fun `export-import round-trip preserves categories transactions and goals`() {
        val categories = listOf(
            Category(
                id = 7, name = "Еда", type = TransactionType.EXPENSE,
                keywords = "кафе, обед", iconName = "Restaurant", colorIndex = 2
            ),
            Category(
                id = 8, name = "Доход", type = TransactionType.INCOME,
                iconName = "TrendingUp", colorIndex = 0, isDefault = true
            )
        )
        val transactions = listOf(
            Transaction(
                id = 11, amountMinor = 50_000L, category = "Еда",
                type = TransactionType.EXPENSE, date = 1_721_200_000_000L, note = "обед"
            ),
            Transaction(
                id = 12, amountMinor = 15_000_000L, category = "Доход",
                type = TransactionType.INCOME, date = 1_721_300_000_000L, note = ""
            )
        )
        val goals = listOf(
            Goal(
                id = 5, name = "Отпуск", keyword = "отпуск",
                targetAmountMinor = 10_000_000L, initialAmountMinor = 4_000_000L,
                deadlineEpochDay = 20_135L
            )
        )

        val json = BackupManager.buildJSON(categories, transactions, goals)
        val restored = BackupManager.importFromJSON(json.toInputStream())

        restored.categories shouldHaveSize 2
        // id не сохраняются намеренно: восстановленные записи получают новые автоинкременты.
        restored.categories[0].id shouldBe 0
        restored.categories[0].name shouldBe "Еда"
        restored.categories[0].type shouldBe TransactionType.EXPENSE
        restored.categories[0].keywords shouldBe "кафе, обед"
        restored.categories[0].iconName shouldBe "Restaurant"
        restored.categories[0].colorIndex shouldBe 2
        restored.categories[0].isDefault shouldBe false
        restored.categories[1].type shouldBe TransactionType.INCOME
        restored.categories[1].isDefault shouldBe true

        restored.transactions shouldHaveSize 2
        restored.transactions[0].id shouldBe 0
        restored.transactions[0].amountMinor shouldBe 50_000L
        restored.transactions[0].category shouldBe "Еда"
        restored.transactions[0].type shouldBe TransactionType.EXPENSE
        restored.transactions[0].date shouldBe 1_721_200_000_000L
        restored.transactions[0].note shouldBe "обед"
        restored.transactions[1].amountMinor shouldBe 15_000_000L
        restored.transactions[1].type shouldBe TransactionType.INCOME
        restored.transactions[1].date shouldBe 1_721_300_000_000L

        restored.goals shouldHaveSize 1
        restored.goals[0].id shouldBe 0
        restored.goals[0].name shouldBe "Отпуск"
        restored.goals[0].keyword shouldBe "отпуск"
        restored.goals[0].targetAmountMinor shouldBe 10_000_000L
        restored.goals[0].initialAmountMinor shouldBe 4_000_000L
        restored.goals[0].deadlineEpochDay shouldBe 20_135L
    }

    @Test
    fun `export-import round-trip of empty backup yields empty data`() {
        val json = BackupManager.buildJSON(emptyList(), emptyList(), emptyList())
        val restored = BackupManager.importFromJSON(json.toInputStream())

        restored.categories shouldHaveSize 0
        restored.transactions shouldHaveSize 0
        restored.goals shouldHaveSize 0
    }

    @Test
    fun `buildJSON writes every section so import does not reject the file`() {
        val json = BackupManager.buildJSON(emptyList(), emptyList(), emptyList()).toInputStream()

        // Не бросает «Not a marle backup file» и читает актуальную версию формата.
        BackupManager.importFromJSON(json)
    }
}
