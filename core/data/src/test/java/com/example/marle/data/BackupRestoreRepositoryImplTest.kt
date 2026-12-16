package com.example.marle.data

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.YearMonth

class BackupRestoreRepositoryImplTest {

    private val transactionRepository = mockk<TransactionRepository>(relaxed = true)
    private val categoryRepository = mockk<CategoryRepository>(relaxed = true)
    private val goalRepository = mockk<GoalRepository>(relaxed = true)
    private val cashbackDao = mockk<CashbackDao>(relaxed = true)
    private val merchantRepository = mockk<MerchantRepository>(relaxed = true)
    private val taskRepository = mockk<TaskRepository>(relaxed = true)
private val carRepository = mockk<CarRepository>(relaxed = true)
    private val runner = RecordingTransactionRunner()

    private val repository = BackupRestoreRepositoryImpl(
        transactionRunner = runner,
        transactionRepository = transactionRepository,
        categoryRepository = categoryRepository,
        goalRepository = goalRepository,
        cashbackDao = cashbackDao,
        merchantRepository = merchantRepository,
        taskRepository = taskRepository,
        carRepository = carRepository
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
    private val task = Task(
        title = "Позвонить",
        status = TaskStatus.IN_PROGRESS,
        createdAtMillis = 1_000L,
        statusChangedAtMillis = 2_000L,
        tag = "Работа"
    )

    private val cashbackBank = Bank(name = "Мой банк", isCustom = true)
    private val cashbackCategory = CashbackCategory(name = "Кофе", isCustom = true)

    private fun cashbackData(
        entryYear: Int = 2026,
        entryMonth: Int = 11
    ) = CashbackBackupData(
        banks = listOf(cashbackBank),
        categories = listOf(cashbackCategory),
        entries = listOf(
            CashbackBackupEntry(
                bankName = cashbackBank.name,
                categoryName = cashbackCategory.name,
                percent = 5.0,
                year = entryYear,
                month = entryMonth
            )
        )
    )

    private fun record(name: String) {
        callsInsideTransaction += name to runner.inTransaction
    }

    private fun stubSuccessfulWrites(insertedIds: List<Long> = listOf(1L)) {
        coEvery { transactionRepository.clearAll() } answers { record("clearTransactions") }
        coEvery { categoryRepository.clearAll() } answers { record("clearCategories") }
        coEvery { goalRepository.clearAll() } answers { record("clearGoals") }
        coEvery { taskRepository.clearAll() } answers { record("clearTasks") }
        coEvery { categoryRepository.addCategory(any()) } answers { record("addCategory") }
        coEvery { goalRepository.addGoal(any()) } answers { record("addGoal") }
        coEvery { transactionRepository.insertAllOrIgnore(any()) } answers {
            record("insertTransactions")
            insertedIds
        }
        coEvery { taskRepository.insertAll(any()) } answers {
            record("insertTasks")
            1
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
    fun `replaceAll replaces tasks inside the same transaction`() = runTest {
        stubSuccessfulWrites()

        val report = repository.replaceAll(
            categories = listOf(category),
            transactions = listOf(transaction),
            goals = listOf(goal),
            tasks = listOf(task)
        )

        coVerify { taskRepository.clearAll() }
        coVerify { taskRepository.insertAll(listOf(task)) }
        report.tasksCount shouldBe 1
        callsInsideTransaction
            .filter { it.first == "clearTasks" || it.first == "insertTasks" }
            .all { it.second } shouldBe true
    }

    @Test
    fun `replaceAll leaves tasks untouched when backup has no tasks block`() = runTest {
        stubSuccessfulWrites()

        repository.replaceAll(
            categories = listOf(category),
            transactions = listOf(transaction),
            goals = listOf(goal)
        )

        coVerify(exactly = 0) { taskRepository.clearAll() }
        coVerify(exactly = 0) { taskRepository.insertAll(any()) }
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

    // ===== Кешбэк =====

    @Test
    fun `replaceAll without cashback does not touch cashback`() = runTest {
        stubSuccessfulWrites()

        repository.replaceAll(listOf(category), listOf(transaction), listOf(goal))

        coVerify(exactly = 0) { cashbackDao.deleteEntriesFrom(any(), any()) }
        coVerify(exactly = 0) { cashbackDao.upsertEntry(any()) }
        coVerify(exactly = 0) { cashbackDao.insertBank(any()) }
        coVerify(exactly = 0) { cashbackDao.insertCategory(any()) }
    }

    @Test
    fun `replaceAll deletes only current and future cashback`() = runTest {
        stubSuccessfulWrites()

        repository.replaceAll(
            categories = listOf(category),
            transactions = listOf(transaction),
            goals = listOf(goal),
            cashback = CashbackBackupData(),
            cashbackFrom = YearMonth.of(2026, 11)
        )

        coVerify { cashbackDao.deleteEntriesFrom(2026, 11) }
    }

    @Test
    fun `replaceAll skips cashback entries from past months`() = runTest {
        stubSuccessfulWrites()
        coEvery { cashbackDao.findBankByName(any()) } returns cashbackBank.copy(id = 5)
        coEvery { cashbackDao.findCategoryByName(any()) } returns cashbackCategory.copy(id = 6)

        val report = repository.replaceAll(
            categories = listOf(category),
            transactions = listOf(transaction),
            goals = listOf(goal),
            cashback = CashbackBackupData(
                banks = listOf(cashbackBank),
                categories = listOf(cashbackCategory),
                entries = listOf(
                    CashbackBackupEntry(cashbackBank.name, cashbackCategory.name, 5.0, 2026, 10),
                    CashbackBackupEntry(cashbackBank.name, cashbackCategory.name, 7.0, 2026, 11)
                )
            ),
            cashbackFrom = YearMonth.of(2026, 11)
        )

        coVerify(exactly = 1) { cashbackDao.upsertEntry(any()) }
        report.cashbackCount shouldBe 1
    }

    @Test
    fun `replaceAll creates missing cashback bank and category`() = runTest {
        stubSuccessfulWrites()
        coEvery { cashbackDao.findBankByName(any()) } returns null
        coEvery { cashbackDao.findCategoryByName(any()) } returns null
        coEvery { cashbackDao.insertBank(any()) } returns 10L
        coEvery { cashbackDao.insertCategory(any()) } returns 20L

        repository.replaceAll(
            categories = listOf(category),
            transactions = listOf(transaction),
            goals = listOf(goal),
            cashback = cashbackData(),
            cashbackFrom = YearMonth.of(2026, 11)
        )

        coVerify {
            cashbackDao.upsertEntry(
                CashbackEntry(
                    bankId = 10L,
                    categoryId = 20L,
                    percent = 5.0,
                    year = 2026,
                    month = 11
                )
            )
        }
        coVerify {
            cashbackDao.insertBank(match { it.name == cashbackBank.name && it.isCustom })
        }
        coVerify {
            cashbackDao.insertCategory(match { it.name == cashbackCategory.name && it.isCustom })
        }
    }

    @Test
    fun `replaceAll keeps existing cashback entities untouched`() = runTest {
        stubSuccessfulWrites()
        coEvery { cashbackDao.findBankByName(any()) } returns cashbackBank.copy(id = 5)
        coEvery { cashbackDao.findCategoryByName(any()) } returns cashbackCategory.copy(id = 6)

        repository.replaceAll(
            categories = listOf(category),
            transactions = listOf(transaction),
            goals = listOf(goal),
            cashback = cashbackData(),
            cashbackFrom = YearMonth.of(2026, 11)
        )

        coVerify(exactly = 0) { cashbackDao.insertBank(any()) }
        coVerify(exactly = 0) { cashbackDao.insertCategory(any()) }
        coVerify {
            cashbackDao.upsertEntry(
                CashbackEntry(
                    bankId = 5L,
                    categoryId = 6L,
                    percent = 5.0,
                    year = 2026,
                    month = 11
                )
            )
        }
    }

    @Test
    fun `importCashback does not delete entries`() = runTest {
        coEvery { cashbackDao.findBankByName(any()) } returns cashbackBank.copy(id = 5)
        coEvery { cashbackDao.findCategoryByName(any()) } returns cashbackCategory.copy(id = 6)

        val count = repository.importCashback(cashbackData(), YearMonth.of(2026, 11))

        coVerify(exactly = 0) { cashbackDao.deleteEntriesFrom(any(), any()) }
        coVerify(exactly = 1) { cashbackDao.upsertEntry(any()) }
        count shouldBe 1
    }

    @Test
    fun `cashback writes run inside the transaction`() = runTest {
        stubSuccessfulWrites()
        coEvery { cashbackDao.deleteEntriesFrom(any(), any()) } answers { record("cbDelete") }
        coEvery { cashbackDao.findBankByName(any()) } answers {
            record("cbFindBank")
            cashbackBank.copy(id = 5)
        }
        coEvery { cashbackDao.findCategoryByName(any()) } answers {
            record("cbFindCategory")
            cashbackCategory.copy(id = 6)
        }
        coEvery { cashbackDao.upsertEntry(any()) } answers { record("cbUpsert") }

        repository.replaceAll(
            categories = listOf(category),
            transactions = listOf(transaction),
            goals = listOf(goal),
            cashback = cashbackData(),
            cashbackFrom = YearMonth.of(2026, 11)
        )

        val cashbackCalls = callsInsideTransaction.filter { it.first.startsWith("cb") }
        cashbackCalls.shouldNotBeEmpty()
        cashbackCalls.filterNot { it.second } shouldBe emptyList()
        runner.inTransaction shouldBe false
    }

    // ===== Мерчанты =====

    @Test
    fun `restore_without_merchants_reseeds_only_presets`() = runTest {
        stubSuccessfulWrites()
        val merchants = RecordingMerchantRepository { runner.inTransaction }
        val repo = BackupRestoreRepositoryImpl(
            transactionRunner = runner,
            transactionRepository = transactionRepository,
            categoryRepository = categoryRepository,
            goalRepository = goalRepository,
            cashbackDao = cashbackDao,
            merchantRepository = merchants,
            taskRepository = taskRepository,
            carRepository = carRepository
        )
        merchants.rows += Merchant(name = "Устаревший")

        val report = repo.replaceAll(listOf(category), listOf(transaction), listOf(goal))

        merchants.rows.map { it.name } shouldBe merchantPresets.map { it.name }
        report.merchantsCount shouldBe merchantPresets.size
        merchants.inTransactionCalls.shouldNotBeEmpty()
        merchants.inTransactionCalls.filterNot { it } shouldBe emptyList()

        // Старый бэкап может содержать удалённые пресеты (isCustom = 0): они не
        // должны вернуться. Пользовательские мерчанты сохраняются поверх засева.
        val custom = Merchant(name = "Мой мерчант", keywords = "тест", isCustom = true)
        val customReport = repo.replaceAll(
            listOf(category), listOf(transaction), listOf(goal),
            merchants = listOf(Merchant(name = "Устаревший", isCustom = false), custom)
        )

        merchants.rows.map { it.name } shouldBe merchantPresets.map { it.name } + custom.name
        customReport.merchantsCount shouldBe merchantPresets.size + 1
    }

    private class RecordingMerchantRepository(
        private val inTransaction: () -> Boolean
    ) : MerchantRepository {
        val rows = mutableListOf<Merchant>()
        val inTransactionCalls = mutableListOf<Boolean>()

        override fun observeAll(): Flow<List<Merchant>> = flowOf(rows.toList())
        override suspend fun getAllOnce(): List<Merchant> = rows.toList()
        override suspend fun getById(id: Long): Merchant? = rows.find { it.id == id }
        override suspend fun findByName(name: String): Merchant? = rows.find { it.name == name }
        override suspend fun add(merchant: Merchant): Long = insert(merchant)
        override suspend fun addIgnore(merchant: Merchant): Long {
            inTransactionCalls += inTransaction()
            return insert(merchant)
        }
        override suspend fun update(merchant: Merchant) {
            val index = rows.indexOfFirst { it.id == merchant.id }
            if (index >= 0) rows[index] = merchant
        }
        override suspend fun delete(merchant: Merchant) { rows.remove(merchant) }
        override suspend fun deleteAll() {
            inTransactionCalls += inTransaction()
            rows.clear()
        }
        override suspend fun seedPresets() {
            inTransactionCalls += inTransaction()
            merchantPresets.forEachIndexed { index, preset ->
                addIgnore(
                    Merchant(
                        name = preset.name,
                        keywords = preset.keywords,
                        iconName = preset.iconName,
                        colorIndex = preset.colorIndex,
                        presetKey = preset.presetKey,
                        isCustom = false,
                        sortOrder = index
                    )
                )
            }
        }

        private fun insert(merchant: Merchant): Long {
            if (rows.any { it.name == merchant.name }) return -1L
            val id = (rows.maxOfOrNull { it.id } ?: 0L) + 1L
            rows += merchant.copy(id = id)
            return id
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
