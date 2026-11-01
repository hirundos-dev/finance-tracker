package com.example.marle.data

import io.kotest.matchers.shouldBe
import org.junit.Test

class NoteBucketsTest {

    private fun tx(note: String, amountMinor: Long) = Transaction(
        amountMinor = amountMinor,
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
            listOf(tx("рынок суббота", 100_000L), tx("рынок", 50_000L)),
            keywords = "рынок",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("рынок")
        buckets.single().amountMinor shouldBe 150_000L
    }

    @Test
    fun `multiword keyword is used as label whole`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("вкусно и точка", 70_000L), tx("вкусно и точка с доставкой", 30_000L)),
            keywords = "вкусно и точка",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("вкусно и точка")
        buckets.single().amountMinor shouldBe 100_000L
    }

    @Test
    fun `non-matching note becomes its own group with full text label`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("вкусно и точка", 10_000L)),
            keywords = "кафе",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("вкусно и точка")
        buckets.single().amountMinor shouldBe 10_000L
        buckets.single().isOther shouldBe false
    }

    @Test
    fun `identical texts merge ignoring case and edge whitespace`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Вкусно и точка ", 40_000L), tx("вкусно и точка", 60_000L), tx("Вкусно и точка!", 10_000L)),
            keywords = "",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("Вкусно и точка", "Вкусно и точка!")
        buckets[0].amountMinor shouldBe 100_000L
        buckets[1].amountMinor shouldBe 10_000L
    }

    @Test
    fun `first configured keyword wins when several match`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("рынок вкусно", 70_000L), tx("рынок", 50_000L)),
            keywords = "вкусно, рынок",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("вкусно", "рынок")
        buckets[0].amountMinor shouldBe 70_000L
        buckets[1].amountMinor shouldBe 50_000L
    }

    @Test
    fun `blank and stop-only notes go to other`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("рынок", 70_000L), tx("", 20_000L), tx("   ", 10_000L)),
            keywords = "рынок",
            otherLabel = "Другое"
        )

        buckets.size shouldBe 2
        buckets[0].label shouldBe "рынок"
        buckets[0].amountMinor shouldBe 70_000L
        buckets[1].label shouldBe "Другое"
        buckets[1].amountMinor shouldBe 30_000L
        buckets[1].isOther shouldBe true
    }

    @Test
    fun `without keywords grouping is by full text only`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("продукты", 50_000L), tx("Продукты", 30_000L), tx("такси", 20_000L)),
            keywords = "",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("продукты", "такси")
        buckets[0].amountMinor shouldBe 80_000L
    }

    @Test
    fun `top five buckets plus other with isOther flags`() {
        val list = listOf(
            tx("Магнит", 100_000L),
            tx("магнит", 50_000L),
            tx("Пятёрочка", 30_000L),
            tx("", 20_000L),
            tx("АЗС", 15_000L),
            tx("Интернет", 10_000L),
            tx("Кино", 9_000L),
            tx("Такси", 8_000L),
            tx("Кофе", 3_000L)
        )
        val buckets = aggregateNoteBuckets(list, keywords = "", otherLabel = "Другое")

        buckets.size shouldBe 6
        buckets[0].label shouldBe "Магнит"
        buckets[0].amountMinor shouldBe 150_000L
        buckets[0].isOther shouldBe false
        buckets[1].label shouldBe "Пятёрочка"
        buckets.last().label shouldBe "Другое"
        buckets.last().amountMinor shouldBe 31_000L
        buckets.last().isOther shouldBe true
    }

    @Test
    fun `other bucket is omitted when nothing is left`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Магнит", 10_000L), tx("Пятёрочка", 30_000L)),
            keywords = "магнит, пятёрочка",
            otherLabel = "Другое"
        )

        buckets.map { it.label } shouldBe listOf("пятёрочка", "магнит")
        buckets.none { it.isOther } shouldBe true
    }

    @Test
    fun `custom other label is used`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Магнит", 10_000L), tx("", 30_000L)),
            keywords = "магнит",
            otherLabel = "Без примечаний"
        )

        buckets.last().label shouldBe "Без примечаний"
        buckets.last().amountMinor shouldBe 30_000L
    }

    @Test
    fun `equal sum ties keep insertion order`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("А", 50_000L), tx("Б", 50_000L)),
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
        val t1 = tx("рынок суббота", 100_000L)
        val t2 = tx("рынок", 50_000L)
        val t3 = tx("такси", 30_000L)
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
            tx("Магнит", 100_000L),
            tx("Пятёрочка", 30_000L),
            tx("АЗС", 15_000L),
            tx("Интернет", 10_000L),
            tx("Кино", 9_000L),
            tx("Такси", 8_000L),
            tx("Кофе", 3_000L),
            tx("", 20_000L)
        )
        val buckets = aggregateNoteBuckets(list, keywords = "", otherLabel = "Другое")

        buckets.last().isOther shouldBe true
        buckets.last().transactions shouldBe listOf(tx("", 20_000L), tx("Такси", 8_000L), tx("Кофе", 3_000L))
    }

    @Test
    fun `note bucket transactions default to empty list`() {
        NoteBucket("x", 1L).transactions shouldBe emptyList<Transaction>()
    }
}
