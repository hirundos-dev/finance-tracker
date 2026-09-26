package com.example.marle.data

import io.kotest.matchers.shouldBe
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Test

class TransactionRepositoryImplTest {

    private val dao = mockk<TransactionDao>()

    private val repository = TransactionRepositoryImpl(dao)

    // ===== buildFtsQuery: сборка MATCH-выражения FTS4 =====

    @Test
    fun buildFtsQuery_adds_prefix_to_every_word() {
        repository.buildFtsQuery("кофе торт") shouldBe "кофе* торт*"
    }

    @Test
    fun buildFtsQuery_collapses_extra_whitespace() {
        repository.buildFtsQuery("  кофе   торт  ") shouldBe "кофе* торт*"
    }

    @Test
    fun buildFtsQuery_strips_fts_operator_characters() {
        // кавычки, звёздочки, скобки и прочее выбрасываются, а не попадают в MATCH
        repository.buildFtsQuery("ко\"фе") shouldBe "кофе*"
    }

    @Test
    fun buildFtsQuery_returns_null_when_nothing_survives_escaping() {
        // запрос не пустой, но целиком состоит из экранируемых символов
        repository.buildFtsQuery("\"\"\"") shouldBe null
        repository.buildFtsQuery("***") shouldBe null
        repository.buildFtsQuery("()") shouldBe null
    }

    @Test
    fun buildFtsQuery_returns_null_for_blank_input() {
        repository.buildFtsQuery("") shouldBe null
        repository.buildFtsQuery("   ") shouldBe null
    }

    @Test
    fun buildFtsQuery_keeps_word_that_survives_partially() {
        // символы экранируются, но слово остаётся
        repository.buildFtsQuery("^кофе~") shouldBe "кофе*"
    }

    @Test
    fun buildFtsQuery_strips_colon_so_column_filter_never_reaches_match() {
        // без экранирования двоеточия FTS4 прочитал бы это как «фильтр по колонке»
        repository.buildFtsQuery("встреча 10:30") shouldBe "встреча* 1030*"
    }

    // ===== getTransactionsSearchPaged: выбор ветки запроса =====

    @Test
    fun searchPaged_query_of_only_escapable_chars_touches_no_dao_query() = runTest {
        // Запрос не пустой, значит искать надо, а не отдавать весь период.
        // Pager создаётся лениво, поэтому достаточно проверить, что ни один
        // запрос к DAO не был построен.
        repository.getTransactionsSearchPaged(0L, 100L, null, "\"\"\"")

        verify(exactly = 0) { dao.getTransactionsFilteredPaged(any(), any(), any()) }
        verify(exactly = 0) { dao.getTransactionsSearchFtsPaged(any(), any(), any(), any()) }
        verify(exactly = 0) { dao.getTransactionsSearchAmountPaged(any(), any(), any(), any()) }
    }
}
