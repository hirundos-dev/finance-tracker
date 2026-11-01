package com.example.marle.data

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test

class BackupRestoreRepositoryImplTest {

    private val transactionRepository = mockk<TransactionRepository>(relaxed = true)
    private val categoryRepository = mockk<CategoryRepository>(relaxed = true)
    private val goalRepository = mockk<GoalRepository>(relaxed = true)
    private val runner = RecordingTransactionRunner()

    private val repository = BackupRestoreRepositoryImpl(
        transactionRunner = runner,
        transactionRepository = transactionRepository,
        categoryRepository = categoryRepository,
        goalRepository = goalRepository
    )

    private val callsInsideTransaction = mutableListOf<Pair<String, Boolean>>()

    private val category = Category(name = "Еда", type = TransactionType.EXPENSE)
    private val duplicateCategory = Category(name = "Дубликат", type = TransactionType.EXPENSE)
    private val transaction = Transaction(
        amountMinor = 50_000L,
        category = "Еда",
        type = TransactionType.EXPENSE,
        date = 1000L
    )
    private val goal = Goal(name = "Отпуск", keyword = "отпуск", targetAmountMinor = 10_000_000L)

    private fun record(name: String) {
        callsInsideTransaction += name to runner.inTransaction
    }

    private fun stubSuccessfulWrites(insertedIds: List<Long> = listOf(1L)) {
        coEvery { transactionRepository.clearAll() } answers { record("clearTransactions") }
        coEvery { categoryRepository.clearAll() } answers { record("clearCategories") }
        coEvery { goalRepository.clearAll() } answers { record("clearGoals") }
        coEvery { categoryRepository.addCategory(any()) } answers { record("addCategory") }
        coEvery { goalRepository.addGoal(any()) } answers { record("addGoal") }
        coEvery { transactionRepository.insertAllOrIgnore(any()) } answers {
            record("insertTransactions")
            insertedIds
        }
    }

    @Test
    fun `replaceAll reports inserted counts and duplicates`() = runTest {
        stubSuccessfulWrites(insertedIds = listOf(1L, -1L, 2L))

        val report = repository.replaceAll(
            categories = listOf(category),
            transactions = listOf(transaction, transaction, transaction),
            goals = listOf(goal)
        )

        report.categoriesCount shouldBe 1
        report.transactionsCount shouldBe 2
        report.goalsCount shouldBe 1
        report.duplicates shouldBe 1
    }

    @Test
    fun `replaceAll clears goals table even when the backup has no goals`() = runTest {
        stubSuccessfulWrites()

        repository.replaceAll(
            categories = listOf(category),
            transactions = listOf(transaction),
            goals = emptyList()
        )

        coVerify { goalRepository.clearAll() }
        coVerify(exactly = 0) { goalRepository.addGoal(any()) }
    }

    @Test
    fun `replaceAll performs every write inside the transaction`() = runTest {
        stubSuccessfulWrites()

        repository.replaceAll(listOf(category), listOf(transaction), listOf(goal))

        callsInsideTransaction shouldHaveSize 6
        val writesOutsideTransaction = callsInsideTransaction.filterNot { it.second }.map { it.first }
        writesOutsideTransaction shouldBe emptyList()
        runner.inTransaction shouldBe false
    }

    @Test
    fun `replaceAll propagates insert failure so the transaction rolls back`() = runTest {
        stubSuccessfulWrites()
        coEvery { transactionRepository.insertAllOrIgnore(any()) } throws
            IllegalStateException("disk full")

        shouldThrow<IllegalStateException> {
            repository.replaceAll(listOf(category), listOf(transaction), listOf(goal))
        }
    }

    @Test
    fun `replaceAll skips a category that fails to insert`() = runTest {
        stubSuccessfulWrites()
        coEvery { categoryRepository.addCategory(any()) } answers {
            if (firstArg<Category>().name == duplicateCategory.name) {
                throw IllegalStateException("duplicate name")
            }
            record("addCategory")
        }

        val report = repository.replaceAll(
            categories = listOf(category, duplicateCategory),
            transactions = listOf(transaction),
            goals = listOf(goal)
        )

        report.categoriesCount shouldBe 1
    }

    @Test
    fun `replaceAll rethrows cancellation instead of swallowing it`() = runTest {
        stubSuccessfulWrites()
        coEvery { categoryRepository.addCategory(any()) } throws CancellationException("cancelled")

        shouldThrow<CancellationException> {
            repository.replaceAll(listOf(category), listOf(transaction), listOf(goal))
        }
    }

    private class RecordingTransactionRunner : TransactionRunner {
        var inTransaction = false

        override suspend fun <R> runInTransaction(block: suspend () -> R): R {
            inTransaction = true
            return try {
                block()
            } finally {
                inTransaction = false
            }
        }
    }
}
