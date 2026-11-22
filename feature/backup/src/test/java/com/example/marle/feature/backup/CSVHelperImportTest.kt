package com.example.marle.feature.backup

import com.example.marle.data.Goal
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.StringWriter

class CSVHelperImportTest {

    private fun String.toInputStream(): ByteArrayInputStream =
        ByteArrayInputStream(toByteArray(Charsets.UTF_8))

    @Test
    fun `import valid CSV with categories and transactions`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            Еда;EXPENSE;кафе,ресторан;Restaurant;2
            Зарплата;INCOME;зп,оклад;TrendingUp;0
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 14:30;EXPENSE;Еда;500.00;обед
            01.07.2026 10:00;INCOME;Зарплата;150000.00;зп за июль
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories shouldHaveSize 2
        result.categories[0].name shouldBe "Еда"
        result.categories[0].type shouldBe TransactionType.EXPENSE
        result.categories[0].keywords shouldBe "кафе,ресторан"
        result.categories[0].iconName shouldBe "Restaurant"
        result.categories[0].colorIndex shouldBe 2

        result.categories[1].name shouldBe "Зарплата"
        result.categories[1].type shouldBe TransactionType.INCOME

        result.transactions shouldHaveSize 2
        result.transactions[0].category shouldBe "Еда"
        result.transactions[0].amountMinor shouldBe 50_000L
        result.transactions[0].type shouldBe TransactionType.EXPENSE
        result.transactions[0].note shouldBe "обед"

        result.transactions[1].amountMinor shouldBe 15_000_000L
        result.transactions[1].type shouldBe TransactionType.INCOME
    }

    @Test
    fun `import CSV with transactions section only is accepted`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 09:00;EXPENSE;Еда;60.00;проезд
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions shouldHaveSize 1
    }

    @Test(expected = Exception::class)
    fun `import CSV without section markers throws`() {
        val csv = "sep=;\nДата;Тип;Категория;Сумма;Заметка\n05.01.2024;EXPENSE;Еда;100,00;обед\n"
            .toInputStream()

        CSVHelper.importFromCSV(csv)
    }

    @Test
    fun `import CSV with BOM and sep header`() {
        val csv = "\uFEFFsep=;\n#FINANCETRACKER BACKUP v1\n#CATEGORIES\nname;type;keywords;iconName;colorIndex\nТранспорт;EXPENSE;metro,авто;Bus;1\n#TRANSACTIONS\ndate;type;category;amount;note\n17.07.2026 09:00;EXPENSE;Транспорт;60.00;проезд\n"
            .toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories shouldHaveSize 1
        result.categories[0].name shouldBe "Транспорт"
        result.transactions shouldHaveSize 1
    }

    @Test
    fun `import CSV with empty sections`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            #TRANSACTIONS
            date;type;category;amount;note
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories shouldHaveSize 0
        result.transactions shouldHaveSize 0
    }

    @Test
    fun `import CSV with quoted fields containing semicolons`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            "Кафе; рестораны";EXPENSE;еда;Restaurant;3
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 12:00;EXPENSE;"Кафе; рестораны";750.00;business lunch
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories shouldHaveSize 1
        result.categories[0].name shouldBe "Кафе; рестораны"
        result.transactions[0].category shouldBe "Кафе; рестораны"
    }

    @Test
    fun `import CSV with INCOME category`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            Доход;INCOME;;TrendingUp;0
            #TRANSACTIONS
            date;type;category;amount;note
            01.07.2026 08:00;INCOME;Доход;50000.00;аванс
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories[0].type shouldBe TransactionType.INCOME
        result.transactions[0].type shouldBe TransactionType.INCOME
    }

    @Test
    fun `import CSV with malformed rows skips them`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            too few columns
            Еда;EXPENSE;кафе;Restaurant;2
            #TRANSACTIONS
            date;type;category;amount;note
            also bad
            17.07.2026 12:00;EXPENSE;Еда;100.00;кофе
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories shouldHaveSize 1
        result.transactions shouldHaveSize 1
    }

    @Test
    fun `import empty CSV returns empty lists`() {
        val csv = "".toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories shouldHaveSize 0
        result.transactions shouldHaveSize 0
    }

    @Test
    fun `import CSV with amount using comma decimal`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            Еда;EXPENSE;;;0
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 12:00;EXPENSE;Еда;1234,56;обед
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions[0].amountMinor shouldBe 123_456L
    }

    @Test
    fun `import CSV with invalid date records error and skips row`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            #TRANSACTIONS
            date;type;category;amount;note
            invalid-date;EXPENSE;Еда;100.00;кофе
            17.07.2026 12:00;EXPENSE;Еда;200.00;обед
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions shouldHaveSize 1
        result.transactions[0].amountMinor shouldBe 20_000L
        result.errors shouldHaveSize 1
    }

    @Test
    fun `import CSV with invalid amount records error and skips row`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 12:00;EXPENSE;Еда;abc;кофе
            17.07.2026 12:00;EXPENSE;Еда;300.00;обед
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions shouldHaveSize 1
        result.transactions[0].amountMinor shouldBe 30_000L
        result.errors shouldHaveSize 1
    }

    @Test
    fun `import CSV with seconds precision keeps full timestamp`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 14:30:45;EXPENSE;Еда;100.00;кофе
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions shouldHaveSize 1
        result.transactions[0].date shouldBe java.time.LocalDateTime
            .parse("17.07.2026 14:30:45", java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"))
            .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    @Test
    fun `import CSV with milliseconds keeps full timestamp`() {
        // Так пишет экспорт начиная с этой версии: без миллисекунд round-trip менял дату,
        // а с ней и ключ уникального индекса (date, amount, category, note).
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 14:30:45.123;EXPENSE;Еда;100.00;кофе
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions shouldHaveSize 1
        result.transactions[0].date shouldBe java.time.LocalDateTime
            .parse("17.07.2026 14:30:45.123", java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss.SSS"))
            .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    @Test
    fun `import CSV with doubled quotes restores the original text`() {
        // Экспорт экранирует кавычку удвоением; парсер обязан вернуть одну кавычку,
        // а не выбросить обе. Строка собрана конкатенацией: три кавычки подряд
        // внутри raw-строки Kotlin оборвали бы литерал.
        val csv = (
            "#FINANCETRACKER BACKUP v1\n" +
                "#TRANSACTIONS\n" +
                "date;type;category;amount;note\n" +
                "17.07.2026 12:00;EXPENSE;Еда;100.00;\"Он сказал \"\"привет\"\"\"\n"
            ).toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions shouldHaveSize 1
        result.transactions[0].note shouldBe "Он сказал \"привет\""
    }

    @Test
    fun `import CSV keeps spaces inside quoted field`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 12:00;EXPENSE;Еда;100.00;"  чай  "
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions[0].note shouldBe "  чай  "
    }

    @Test
    fun `import CSV without quotes still trims surrounding spaces`() {
        // Обратная совместимость: файл, отредактированный руками («Еда ; EXPENSE»),
        // читается как раньше — пробелы у неквотированных полей отбрасываются.
        val csv = """
            #FINANCETRACKER BACKUP v1
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 12:00; EXPENSE ; Еда ;100.00; кофе
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions shouldHaveSize 1
        result.transactions[0].category shouldBe "Еда"
        result.transactions[0].note shouldBe "кофе"
    }

    @Test
    fun `import CSV goals with initial amount`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #GOALS
            name;keyword;targetAmount;iconName;colorIndex;initialAmount
            Отпуск;отпуск;200000.0;Flight;1;85000.0
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.goals shouldHaveSize 1
        result.goals[0].targetAmountMinor shouldBe 20_000_000L
        result.goals[0].initialAmountMinor shouldBe 8_500_000L
    }

    @Test
    fun `import legacy CSV goals without initial amount defaults to zero`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #GOALS
            name;keyword;targetAmount;iconName;colorIndex
            Отпуск;отпуск;200000.0;Flight;1
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.goals shouldHaveSize 1
        result.goals[0].initialAmountMinor shouldBe 0L
        result.goals[0].deadlineEpochDay shouldBe null
    }

    @Test
    fun `csv round-trip preserves goal deadline and creation date`() {
        val goal = Goal(
            name = "Отпуск", keyword = "отпуск",
            targetAmountMinor = 20_000_000L, initialAmountMinor = 8_500_000L,
            deadlineEpochDay = 20_135L, createdAtEpochDay = 20_000L
        )
        val writer = StringWriter()

        CSVHelper.writeContent(writer, emptyList(), emptyList(), listOf(goal))
        val result = CSVHelper.importFromCSV(writer.toString().toInputStream())

        result.goals shouldBe listOf(goal)
        writer.toString() shouldContain "name;keyword;targetAmount;iconName;colorIndex;initialAmount;deadlineEpochDay;createdAtEpochDay"
    }

    @Test
    fun `csv export writes empty visual columns deadline and creation epoch day`() {
        val goal = Goal(
            name = "Отпуск", keyword = "отпуск",
            targetAmountMinor = 20_000_000L, initialAmountMinor = 8_500_000L,
            deadlineEpochDay = 20_135L, createdAtEpochDay = 20_000L
        )
        val writer = StringWriter()

        CSVHelper.writeContent(writer, emptyList(), emptyList(), listOf(goal))

        writer.toString() shouldContain "Отпуск;отпуск;200000,00;;0;85000,00;20135;20000"
    }

    @Test
    fun `csv export writes empty deadline for goal without date`() {
        val goal = Goal(
            name = "Отпуск", keyword = "отпуск",
            targetAmountMinor = 20_000_000L, initialAmountMinor = 8_500_000L
        )
        val writer = StringWriter()

        CSVHelper.writeContent(writer, emptyList(), emptyList(), listOf(goal))

        writer.toString() shouldContain "Отпуск;отпуск;200000,00;;0;85000,00;;\n"
    }

    @Test
    fun `export neutralizes formula leading characters`() {
        CSVHelper.csvEscape("=1+1") shouldBe "'=1+1"
        CSVHelper.csvEscape("+1") shouldBe "'+1"
        CSVHelper.csvEscape("-1") shouldBe "'-1"
        CSVHelper.csvEscape("@x") shouldBe "'@x"
    }

    @Test
    fun `export leaves normal text untouched`() {
        CSVHelper.csvEscape("обычный текст") shouldBe "обычный текст"
        CSVHelper.csvEscape("a;b") shouldBe "\"a;b\""
    }

    @Test
    fun `import strips formula neutralization`() {
        CSVHelper.unescapeFormula("'=x") shouldBe "=x"
        CSVHelper.unescapeFormula("'@x") shouldBe "@x"
        CSVHelper.unescapeFormula("'привет") shouldBe "'привет"
        CSVHelper.unescapeFormula("x") shouldBe "x"
    }

    @Test
    fun `csv round-trips formula-like note`() {
        val transaction = Transaction(
            id = 0, amountMinor = 10_000L, category = "Еда", type = TransactionType.EXPENSE,
            date = 1_700_000_000_000L, note = "=SUM(A1)"
        )
        val writer = StringWriter()
        CSVHelper.writeContent(writer, emptyList(), listOf(transaction), emptyList())

        val result = CSVHelper.importFromCSV(writer.toString().toInputStream())

        result.transactions shouldHaveSize 1
        result.transactions[0].note shouldBe "=SUM(A1)"
    }

    @Test
    fun `import CSV with newline inside quoted field`() {
        val csv = (
            "#FINANCETRACKER BACKUP v1\n" +
                "#TRANSACTIONS\n" +
                "date;type;category;amount;note\n" +
                "17.07.2026 12:00;EXPENSE;Еда;100.00;\"первая\nвторая\"\n"
            ).toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions shouldHaveSize 1
        result.transactions[0].note shouldBe "первая\nвторая"
    }

    @Test
    fun `import CSV with CRLF inside quoted field`() {
        val csv = (
            "#FINANCETRACKER BACKUP v1\r\n" +
                "#TRANSACTIONS\r\n" +
                "date;type;category;amount;note\r\n" +
                "17.07.2026 12:00;EXPENSE;Еда;100.00;\"первая\r\nвторая\"\r\n"
            ).toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions shouldHaveSize 1
        result.transactions[0].note shouldBe "первая\r\nвторая"
    }

    @Test
    fun `export neutralizes formula before quoting`() {
        CSVHelper.csvEscape("=a;b") shouldBe "\"'=a;b\""
        CSVHelper.csvEscape("+a\"b") shouldBe "\"'+a\"\"b\""
    }

    @Test
    fun `csv round-trips formula note containing delimiter`() {
        val transaction = Transaction(
            id = 0, amountMinor = 10_000L, category = "Еда", type = TransactionType.EXPENSE,
            date = 1_700_000_000_000L, note = "=SUM(A1);x"
        )
        val writer = StringWriter()
        CSVHelper.writeContent(writer, emptyList(), listOf(transaction), emptyList())

        val result = CSVHelper.importFromCSV(writer.toString().toInputStream())

        result.transactions shouldHaveSize 1
        result.transactions[0].note shouldBe "=SUM(A1);x"
    }

    @Test
    fun `import tolerates unbalanced quote without merging rest of file`() {
        val csv = (
            "#FINANCETRACKER BACKUP v1\n" +
                "#TRANSACTIONS\n" +
                "date;type;category;amount;note\n" +
                "17.07.2026 12:00;EXPENSE;Еда;100.00;note \"broken\n" +
                "18.07.2026 12:00;EXPENSE;Еда;200.00;вторая\n"
            ).toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions shouldHaveSize 2
        result.transactions[1].note shouldBe "вторая"
    }

    @Test
    fun `import rejects non-finite amount as skipped row`() {
        val csv = (
            "#FINANCETRACKER BACKUP v1\n" +
                "#TRANSACTIONS\n" +
                "date;type;category;amount;note\n" +
                "17.07.2026 12:00;EXPENSE;Еда;Infinity;плохо\n"
            ).toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions shouldHaveSize 0
        result.errors shouldHaveSize 1
    }

    @Test
    fun `csv export writes two decimals from minor units`() {
        val row = CSVHelper.formatTransactionRow(
            Transaction(
                id = 0,
                amountMinor = 3333L,
                category = "Еда",
                type = TransactionType.EXPENSE,
                date = 0L,
                note = "обед"
            )
        )

        row shouldContain ";33,33;"
    }

    @Test
    fun `csv import of three decimals rounds half up`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 12:00;EXPENSE;Еда;2,675;обед
        """.trimIndent().toInputStream()

        CSVHelper.importFromCSV(csv).transactions.single().amountMinor shouldBe 268L
    }

    @Test
    fun `csv round trip of expression amount keeps one minor value`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 12:00;EXPENSE;Еда;33,33;обед
        """.trimIndent().toInputStream()

        CSVHelper.importFromCSV(csv).transactions.single().amountMinor shouldBe 3333L
    }
}
