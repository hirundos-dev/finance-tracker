package com.example.marle.utils

import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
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
        aggregateNoteBuckets(emptyList(), keywords = "", otherLabel = "Другое") shouldBe emptyList()
    }

    @Test
    fun `configured keyword merges notes with extra words`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("рынок суббота", 1000.0), tx("рынок", 500.0)),
            keywords = "рынок",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("рынок")
        buckets.single().amount shouldBe 1500.0
    }

    @Test
    fun `multiword keyword is used as label whole`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("вкусно и точка", 700.0), tx("вкусно и точка с доставкой", 300.0)),
            keywords = "вкусно и точка",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("вкусно и точка")
        buckets.single().amount shouldBe 1000.0
    }

    @Test
    fun `non-matching note becomes its own group with full text label`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("вкусно и точка", 100.0)),
            keywords = "кафе",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("вкусно и точка")
        buckets.single().amount shouldBe 100.0
        buckets.single().isOther shouldBe false
    }

    @Test
    fun `identical texts merge ignoring case and edge whitespace`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Вкусно и точка ", 400.0), tx("вкусно и точка", 600.0), tx("Вкусно и точка!", 100.0)),
            keywords = "",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("Вкусно и точка", "Вкусно и точка!")
        buckets[0].amount shouldBe 1000.0
        buckets[1].amount shouldBe 100.0
    }

    @Test
    fun `first configured keyword wins when several match`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("рынок вкусно", 700.0), tx("рынок", 500.0)),
            keywords = "вкусно, рынок",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("вкусно", "рынок")
        buckets[0].amount shouldBe 700.0
        buckets[1].amount shouldBe 500.0
    }

    @Test
    fun `blank and stop-only notes go to other`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("рынок", 700.0), tx("", 200.0), tx("   ", 100.0)),
            keywords = "рынок",
            otherLabel = "Другое"
        )

        buckets.size shouldBe 2
        buckets[0].label shouldBe "рынок"
        buckets[0].amount shouldBe 700.0
        buckets[1].label shouldBe "Другое"
        buckets[1].amount shouldBe 300.0
        buckets[1].isOther shouldBe true
    }

    @Test
    fun `without keywords grouping is by full text only`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("продукты", 500.0), tx("Продукты", 300.0), tx("такси", 200.0)),
            keywords = "",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("продукты", "такси")
        buckets[0].amount shouldBe 800.0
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
        val buckets = aggregateNoteBuckets(list, keywords = "", otherLabel = "Другое")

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
            listOf(tx("Магнит", 100.0), tx("Пятёрочка", 300.0)),
            keywords = "магнит, пятёрочка",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("пятёрочка", "магнит")
        buckets.none { it.isOther } shouldBe true
    }

    @Test
    fun `custom other label is used`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Магнит", 100.0), tx("", 300.0)),
            keywords = "магнит",
            otherLabel = "Без примечаний"
        )

        buckets.last().label shouldBe "Без примечаний"
        buckets.last().amount shouldBe 300.0
    }

    @Test
    fun `equal sum ties keep insertion order`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("А", 500.0), tx("Б", 500.0)),
            keywords = "",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("А", "Б")
    }

    @Test
    fun `parseKeywords splits on comma semicolon newline and trims`() {
        parseKeywords("вкусно, рынок;  касса \n такси") shouldBe listOf("вкусно", "рынок", "касса", "такси")
    }

    @Test
    fun `parseKeywords drops empties`() {
        parseKeywords(",,\n ;   ") shouldBe emptyList()
    }

    @Test
    fun `groups carry their own transactions in original order`() {
        val t1 = tx("рынок суббота", 1000.0)
        val t2 = tx("рынок", 500.0)
        val t3 = tx("такси", 300.0)
        val buckets = aggregateNoteBuckets(
            listOf(t1, t2, t3),
            keywords = "рынок",
            otherLabel = "Другое"
        )

        buckets.size shouldBe 2
        buckets[0].label shouldBe "рынок"
        buckets[0].transactions shouldBe listOf(t1, t2)
        buckets[1].label shouldBe "такси"
        buckets[1].transactions shouldBe listOf(t3)
    }

    @Test
    fun `other bucket carries blank notes and top five tail transactions`() {
        val list = listOf(
            tx("Магнит", 1000.0),
            tx("Пятёрочка", 300.0),
            tx("АЗС", 150.0),
            tx("Интернет", 100.0),
            tx("Кино", 90.0),
            tx("Такси", 80.0),
            tx("Кофе", 30.0),
            tx("", 200.0)
        )
        val buckets = aggregateNoteBuckets(list, keywords = "", otherLabel = "Другое")

        buckets.last().isOther shouldBe true
        buckets.last().transactions shouldBe listOf(tx("", 200.0), tx("Такси", 80.0), tx("Кофе", 30.0))
    }

    @Test
    fun `note bucket transactions default to empty list`() {
        NoteBucket("x", 1.0).transactions shouldBe emptyList<Transaction>()
    }
}
