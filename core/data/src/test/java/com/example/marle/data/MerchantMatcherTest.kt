package com.example.marle.data

import io.kotest.matchers.shouldBe
import org.junit.Test

class MerchantMatcherTest {

    private fun merchant(id: Long, keywords: String) = Merchant(
        id = id,
        name = "Мерчант $id",
        keywords = keywords
    )

    @Test
    fun blank_note_never_matches() {
        val matcher = MerchantMatcher(listOf(merchant(1, "магнит")))

        matcher.match("") shouldBe null
        matcher.match("   \n ") shouldBe null
    }

    @Test
    fun matches_case_insensitively_in_cyrillic() {
        val magnit = merchant(1, "магнит")
        val matcher = MerchantMatcher(listOf(magnit))

        matcher.match("МАГНИТ у дома") shouldBe magnit
    }

    @Test
    fun supports_comma_semicolon_and_newline_keywords() {
        val coffee = merchant(1, "кофе, кафе; кофейня\nлатте")
        val matcher = MerchantMatcher(listOf(coffee))

        listOf("Кофе", "КАФЕ", "Кофейня", "Латте").forEach { note ->
            matcher.match(note) shouldBe coffee
        }
    }

    @Test
    fun ambiguous_match_returns_null() {
        val matcher = MerchantMatcher(
            listOf(merchant(1, "магнит"), merchant(2, "у дома"))
        )

        matcher.match("Магнит у дома") shouldBe null
    }

    @Test
    fun same_merchant_two_keywords_is_not_ambiguous() {
        val magnit = merchant(1, "магнит, у дома")
        val matcher = MerchantMatcher(listOf(magnit))

        matcher.match("МАГНИТ У ДОМА") shouldBe magnit
    }

    @Test
    fun index_built_once_and_cache_reused() {
        val magnit = merchant(1, "магнит")
        val merchants = SinglePassList(listOf(magnit))
        val matcher = MerchantMatcher(merchants)

        val first = matcher.match("МАГНИТ у дома")
        val second = matcher.match("МАГНИТ у дома")

        first shouldBe magnit
        second shouldBe first
        merchants.passes shouldBe 1
    }

    /**
     * Отслеживает число проходов по входному списку: вторая итерация или
     * повторное чтение того же элемента означает, что индекс строится заново.
     * Индексный доступ к разным элементам считается одним проходом.
     */
    private class SinglePassList(private val items: List<Merchant>) : AbstractList<Merchant>() {
        var iteratorCalls: Int = 0
            private set

        private val visitedIndices = HashSet<Int>()

        val passes: Int get() = maxOf(iteratorCalls, if (visitedIndices.isEmpty()) 0 else 1)

        override val size: Int get() = items.size

        override fun get(index: Int): Merchant {
            check(visitedIndices.add(index)) { "Merchant re-read at index $index: index rebuilt" }
            return items[index]
        }

        override fun iterator(): Iterator<Merchant> {
            iteratorCalls++
            check(iteratorCalls == 1) { "Merchant list iterated $iteratorCalls times: index rebuilt" }
            return items.iterator()
        }
    }
}
