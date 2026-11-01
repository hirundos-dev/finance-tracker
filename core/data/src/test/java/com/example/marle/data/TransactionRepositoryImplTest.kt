package com.example.marle.data

import android.database.sqlite.SQLiteException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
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
    fun buildFtsQuery_splits_colon_instead_of_gluing_digits_together() {
        // Токенизатор проиндексировал «10» и «30» по отдельности, поэтому и в MATCH
        // должны уйти два токена: склейка в «1030» не нашла бы ничего.
        repository.buildFtsQuery("встреча 10:30") shouldBe "встреча* 10* 30*"
    }

    @Test
    fun buildFtsQuery_neutralizes_column_filter_syntax() {
        // «note:обед» без замены двоеточия FTS4 понял бы как фильтр по колонке
        repository.buildFtsQuery("note:обед") shouldBe "note* обед*"
    }

    @Test
    fun buildFtsQuery_drops_leading_minus_so_never_reaches_match_as_unary_not() {
        // дефис в начале FTS4 читал как унарное «не» и падал с malformed MATCH expression
        repository.buildFtsQuery("-кофе") shouldBe "кофе*"
    }

    @Test
    fun buildFtsQuery_splits_hyphenated_word_into_two_prefixed_tokens() {
        // токенизатор FTS4 сам разбивает «well-known» на well + known и дефис отбрасывает,
        // поэтому в MATCH должен уйти ровно такой же запрос — иначе слово не найдётся
        repository.buildFtsQuery("well-known") shouldBe "well* known*"
        repository.buildFtsQuery("e-mail") shouldBe "e* mail*"
    }

    @Test
    fun buildFtsQuery_returns_null_when_query_is_only_minus() {
        // дефис не оставляет ни одного токена — искать нечего
        repository.buildFtsQuery("---") shouldBe null
    }

    // ===== getTransactionsSearchPaged: выбор ветки запроса =====

    // ===== getRecentTransactions =====

    @Test
    fun getRecentTransactions_passes_limit_to_dao() = runTest {
        val expected = listOf(Transaction(id = 3, amountMinor = 1_000L, category = "Продукты", type = TransactionType.EXPENSE, date = 3))
        every { dao.getRecentTransactions(any()) } returns flowOf(expected)

        repository.getRecentTransactions(3).first() shouldBe expected
        coVerify(exactly = 1) { dao.getRecentTransactions(3) }
    }

    @Test
    fun getRecentTransactions_emits_empty_list_on_db_error() = runTest {
        every { dao.getRecentTransactions(any()) } throws SQLiteException("boom")

        repository.getRecentTransactions(3).first() shouldBe emptyList()
    }

    @Test
    fun getRecentTransactions_recovers_after_transient_error() = runTest {
        // Первый запрос падает (блокировка БД), повторная подписка отдаёт данные.
        // Раньше `catch` завершал поток на первой ошибке, и экран оставался пустым
        // до перезапуска процесса.
        val expected = listOf(
            Transaction(id = 7, amountMinor = 1_000L, category = "Продукты", type = TransactionType.EXPENSE, date = 7)
        )
        var failed = false
        every { dao.getRecentTransactions(any()) } answers {
            if (!failed) {
                failed = true
                throw SQLiteException("database is locked")
            }
            flowOf(expected)
        }

        repository.getRecentTransactions(3).first() shouldBe expected
    }

    @Test
    fun getRecentTransactions_emits_default_once_and_completes_when_retries_are_exhausted() = runTest {
        every { dao.getRecentTransactions(any()) } throws SQLiteException("boom")

        repository.getRecentTransactions(3).toList() shouldBe listOf(emptyList<Transaction>())
        // одна исходная попытка плюс три повторные
        verify(exactly = 4) { dao.getRecentTransactions(3) }
    }

    @Test
    fun getLastTransactionDate_propagates_db_error_instead_of_reporting_empty_db() = runTest {
        // null означает «операций нет» — осмысленное значение, на которое действует
        // ReminderWorker. Сбой чтения нельзя выдавать за пустую базу.
        coEvery { dao.getLastTransactionDate() } throws SQLiteException("boom")

        shouldThrow<SQLiteException> { repository.getLastTransactionDate() }
    }

    @Test
    fun getRecentTransactions_reports_the_error_once_after_retries() = runTest {
        // Три повтора не должны превращаться в три сообщения пользователю.
        every { dao.getRecentTransactions(any()) } throws SQLiteException("boom")
        val received = mutableListOf<Unit>()
        val collector = launch { repository.onError.collect { received += it } }
        runCurrent()

        repository.getRecentTransactions(3).toList()
        runCurrent()

        received shouldHaveSize 1
        collector.cancel()
    }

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

    // ===== insertAllOrIgnore: сбой вставки не должен выглядеть как «всё дубликаты» =====

    @Test
    fun insertAllOrIgnore_propagates_db_error() = runTest {
        val transactions = listOf(
            Transaction(id = 0, amountMinor = 1_000L, category = "Продукты", type = TransactionType.EXPENSE, date = 1)
        )
        coEvery { dao.insertAllOrIgnore(any()) } throws SQLiteException("disk full")

        shouldThrow<SQLiteException> { repository.insertAllOrIgnore(transactions) }
    }
}
