package com.example.financetrackercompose.utils

import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionType
import io.kotest.matchers.shouldBe
import org.junit.Test

class NoteBucketsTest {

    private fun tx(note: String, amount: Double) = Transaction(
        amount = amount,
        category = "Cat",
        type = TransactionType.EXPENSE,
        date = 0L,
        note = note
    )

    @Test
    fun `empty input returns empty list`() {
        aggregateNoteBuckets(emptyList()) shouldBe emptyList()
    }

    @Test
    fun `frequent word groups repeated merchant with extra words`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("рынок суббота", 1000.0), tx("рынок", 500.0))
        )

        buckets.map { it.label } shouldBe listOf("рынок")
        buckets.single().amount shouldBe 1500.0
    }

    @Test
    fun `word order does not affect grouping`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("суббота рынок", 400.0), tx("рынок", 600.0))
        )

        buckets.map { it.label } shouldBe listOf("рынок")
        buckets.single().amount shouldBe 1000.0
    }

    @Test
    fun `stop word is not used as bucket key`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("оплата рынок", 300.0), tx("рынок", 700.0))
        )

        buckets.map { it.label } shouldBe listOf("рынок")
        buckets.single().amount shouldBe 1000.0
    }

    @Test
    fun `stop-only and blank notes go to other`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("оплата", 200.0), tx("", 100.0), tx("рынок", 700.0))
        )

        buckets.size shouldBe 2
        buckets[0].label shouldBe "рынок"
        buckets[0].amount shouldBe 700.0
        buckets[1].label shouldBe "Другое"
        buckets[1].amount shouldBe 300.0
        buckets[1].isOther shouldBe true
    }

    @Test
    fun `higher corpus frequency wins the key`() {
        val buckets = aggregateNoteBuckets(
            listOf(
                tx("магнит кофе", 100.0),
                tx("кофе", 200.0),
                tx("кофе", 300.0),
                tx("магнит", 50.0)
            )
        )

        // "кофе" встречается 3 раза, "магнит" — 2: «магнит кофе» группируется по "кофе".
        buckets.map { it.label } shouldBe listOf("кофе", "магнит")
        buckets[0].amount shouldBe 600.0
        buckets[1].amount shouldBe 50.0
    }

    @Test
    fun `tie break picks token that appears first in the note`() {
        val buckets = aggregateNoteBuckets(
            listOf(
                tx("магнит пятёрочка", 100.0),
                tx("пятёрочка", 200.0),
                tx("магнит", 50.0)
            )
        )

        // Частоты равны (по 2). «магнит пятёрочка» присоединяется к группе "магнит" (первый в примечании).
        buckets.map { it.label } shouldBe listOf("пятёрочка", "магнит")
        buckets[0].amount shouldBe 200.0
        buckets[1].amount shouldBe 150.0
    }

    @Test
    fun `label uses original casing of first occurrence`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("МАГНИТ", 400.0), tx("магнит", 600.0))
        )

        buckets.map { it.label } shouldBe listOf("МАГНИТ")
        buckets.single().amount shouldBe 1000.0
    }

    @Test
    fun `top five buckets plus other with isOther flags`() {
        val list = listOf(
            tx("Магнит", 1000.0),
            tx("магнит", 500.0),
            tx("Пятёрочка", 300.0),
            tx("", 200.0),
            tx("АЗС", 150.0),
            tx("Интернет", 100.0),
            tx("Кино", 90.0),
            tx("Такси", 80.0),
            tx("Кофе", 30.0)
        )
        val buckets = aggregateNoteBuckets(list)

        buckets.size shouldBe 6
        buckets[0].label shouldBe "Магнит"
        buckets[0].amount shouldBe 1500.0
        buckets[0].isOther shouldBe false
        buckets[1].label shouldBe "Пятёрочка"
        buckets.last().label shouldBe "Другое"
        buckets.last().amount shouldBe 310.0
        buckets.last().isOther shouldBe true
    }

    @Test
    fun `other bucket is omitted when nothing is left`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Магнит", 100.0), tx("Пятёрочка", 300.0))
        )

        buckets.map { it.label } shouldBe listOf("Пятёрочка", "Магнит")
        buckets.none { it.isOther } shouldBe true
    }

    @Test
    fun `custom other label is used`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Магнит", 100.0), tx("", 300.0)),
            otherLabel = "Без примечаний"
        )

        buckets.last().label shouldBe "Без примечаний"
        buckets.last().amount shouldBe 300.0
    }

    @Test
    fun `equal sum ties keep insertion order`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("А", 500.0), tx("Б", 500.0))
        )

        buckets.map { it.label } shouldBe listOf("А", "Б")
    }

    @Test
    fun `notes surrounded by whitespace and punctuation tokenize correctly`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("  рынок, мама ", 400.0), tx("рынок", 600.0))
        )

        buckets.map { it.label } shouldBe listOf("рынок")
        buckets.single().amount shouldBe 1000.0
    }
}
