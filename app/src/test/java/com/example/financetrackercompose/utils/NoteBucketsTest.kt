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
    fun `top five buckets plus other in descending order`() {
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
        buckets[0].percent shouldBe 61
        buckets[1].label shouldBe "Пятёрочка"
        buckets[1].percent shouldBe 12
        buckets.last().label shouldBe "Другое"
        buckets.last().amount shouldBe 310.0
        buckets.last().percent shouldBe 13
    }

    @Test
    fun `blank notes go to other and never to top`() {
        val blanks = (1..15).map { tx("", 10.0) }
        val top = listOf(tx("Своё", 500.0), tx("Аренда", 300.0))

        val buckets = aggregateNoteBuckets(blanks + top)

        buckets.size shouldBe 3
        buckets[0].label shouldBe "Своё"
        buckets[1].label shouldBe "Аренда"
        buckets[2].label shouldBe "Другое"
        buckets[2].amount shouldBe 150.0
    }

    @Test
    fun `case-insensitive notes merge into one bucket with original casing label`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Магнит", 400.0), tx("магнит", 600.0))
        )

        buckets.size shouldBe 1
        buckets[0].label shouldBe "Магнит"
        buckets[0].amount shouldBe 1000.0
        buckets[0].percent shouldBe 100
    }

    @Test
    fun `other bucket is omitted when nothing is left`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Магнит", 100.0), tx("Пятёрочка", 300.0))
        )

        buckets.map { it.label } shouldBe listOf("Пятёрочка", "Магнит")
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
    fun `notes with surrounding whitespace merge into the same bucket`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Магнит", 400.0), tx("  магнит ", 600.0))
        )

        buckets.single().apply {
            label shouldBe "Магнит"
            amount shouldBe 1000.0
        }
    }

    @Test
    fun `equal sum ties keep insertion order`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("А", 500.0), tx("Б", 500.0))
        )

        buckets.map { it.label } shouldBe listOf("А", "Б")
    }

    @Test
    fun `percent integer rounding may not sum to 100`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Один", 1.0), tx("Два", 1.0), tx("Три", 1.0))
        )

        buckets.map { it.percent } shouldBe listOf(33, 33, 33)
    }

    @Test
    fun `real note matching other label is not treated as other bucket`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Другое", 1000.0), tx("Кофе", 200.0), tx("", 50.0))
        )

        buckets.map { it.isOther } shouldBe listOf(false, false, true)
        buckets.filter { it.isOther }.single().amount shouldBe 50.0
    }
}
