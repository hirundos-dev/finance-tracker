package com.example.marle.data

import androidx.paging.PagingSource
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull

@RunWith(AndroidJUnit4::class)
class TransactionDaoTest {

    private lateinit var db: FinanceDatabase
    private lateinit var dao: TransactionDao

    @Before
    fun createDb() {
        db = TestDatabase.create()
        dao = db.transactionDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    private fun tx(
        amountMinor: Long = 10_000L,
        category: String = "Еда",
        type: TransactionType = TransactionType.EXPENSE,
        date: Long = 1721200000000L,
        note: String = ""
    ) = Transaction(amountMinor = amountMinor, category = category, type = type, date = date, note = note)

    @Test
    fun insert_and_getById() = runTest {
        val transaction = tx(amountMinor = 50_000L, category = "Транспорт")
        dao.insert(transaction)

        val all = dao.getAllTransactionsOnce()
        all shouldHaveSize 1
        all[0].amountMinor shouldBe 50_000L
        all[0].category shouldBe "Транспорт"
    }

    @Test
    fun insertOrIgnore_deduplicates() = runTest {
        val t1 = tx(amountMinor = 10_000L, note = "a")
        val t2 = tx(amountMinor = 10_000L, note = "a")

        dao.insertOrIgnore(t1)
        dao.insertOrIgnore(t2)

        dao.getAllTransactionsOnce() shouldHaveSize 1
    }

    @Test
    fun update_changes_fields() = runTest {
        dao.insert(tx(category = "Еда"))
        val original = dao.getAllTransactionsOnce()[0]

        dao.update(original.copy(category = "Рестораны"))

        val updated = dao.getTransactionById(original.id)
        updated.shouldNotBeNull()
        updated.category shouldBe "Рестораны"
    }

    @Test
    fun delete_removes() = runTest {
        dao.insert(tx())
        val item = dao.getAllTransactionsOnce()[0]

        dao.delete(item)

        dao.getAllTransactionsOnce() shouldHaveSize 0
    }

    @Test
    fun getTransactionById_returns_null_for_unknown() = runTest {
        dao.getTransactionById(999).shouldBeNull()
    }

    @Test
    fun getAllTransactions_ordered_by_date_desc() = runTest {
        dao.insert(tx(date = 1000L, note = "old"))
        dao.insert(tx(date = 3000L, note = "new"))
        dao.insert(tx(date = 2000L, note = "mid"))

        val all = dao.getAllTransactionsOnce()
        all[0].note shouldBe "new"
        all[1].note shouldBe "mid"
        all[2].note shouldBe "old"
    }

    @Test
    fun getTotalByType_sums_correctly() = runTest {
        dao.insert(tx(amountMinor = 10_000L, type = TransactionType.EXPENSE))
        dao.insert(tx(amountMinor = 20_000L, type = TransactionType.EXPENSE))
        dao.insert(tx(amountMinor = 50_000L, type = TransactionType.INCOME))

        dao.getPeriodSummary(0L, Long.MAX_VALUE, TransactionType.INCOME, TransactionType.EXPENSE).test {
            val summary = awaitItem()
            summary.incomeMinor shouldBe 50_000L
            summary.expenseMinor shouldBe 30_000L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getAverageMonthlyAmount_divides_minor_units_by_three() = runTest {
        // три расхода по 10 000 ₽ в периоде -> среднее 10 000 ₽
        dao.insert(tx(amountMinor = 1_000_000L, date = 1000L))
        dao.insert(tx(amountMinor = 1_000_000L, date = 2000L))
        dao.insert(tx(amountMinor = 1_000_000L, date = 3000L))

        dao.getAverageMonthlyAmount("Еда", TransactionType.EXPENSE, 0L, Long.MAX_VALUE) shouldBe 1_000_000L
    }

    @Test
    fun getCategorySumByTypeAndPeriod_sums_minor_units() = runTest {
        dao.insert(tx(amountMinor = 5_000_000L, date = 2000L))
        dao.insert(tx(amountMinor = 2_500_000L, date = 3000L))
        // вне периода и другой тип — не входят
        dao.insert(tx(amountMinor = 7_000_000L, date = 9000L))
        dao.insert(tx(amountMinor = 9_000_000L, date = 2500L, type = TransactionType.INCOME, note = "прочее"))

        dao.getCategorySumByTypeAndPeriod("Еда", TransactionType.EXPENSE, 0L, 5000L) shouldBe 7_500_000L
    }

    @Test
    fun getTransactionsByCategory_filters() = runTest {
        // третья строка отличается датой: уникальный индекс transactions
        // (date, amount, category, note) не включает category
        dao.insert(tx(category = "Еда"))
        dao.insert(tx(category = "Транспорт"))
        dao.insert(tx(category = "Еда", date = 2000L))

        dao.getTransactionsByCategory("Еда").test {
            awaitItem() shouldHaveSize 2
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getTransactionsByKeyword_ignores_case_of_restored_keyword() = runTest {
        dao.insert(tx(note = "отпуск", date = 1_000L))
        dao.insert(tx(note = "другое", date = 2_000L))

        dao.getTransactionsByKeyword("Отпуск").test {
            val found = awaitItem()
            found shouldHaveSize 1
            found[0].note shouldBe "отпуск"
            cancelAndIgnoreRemainingEvents()
        }
    }

    // Поиск по категории и по примечанию через FTS-таблицу transactions_fts
    // (она индексирует оба поля). Проверяется на боевом пути экрана «История».

    @Test
    fun searchFtsPaged_finds_by_category() = runTest {
        dao.insert(tx(category = "Рестораны"))
        dao.insert(tx(category = "Транспорт"))

        val page = loadAll(dao.getTransactionsSearchFtsPaged(0L, Long.MAX_VALUE, null, "Ресторан*"))

        page shouldHaveSize 1
        page[0].category shouldBe "Рестораны"
    }

    @Test
    fun searchFtsPaged_finds_by_note() = runTest {
        dao.insert(tx(note = "обед в кафе"))
        dao.insert(tx(note = "проезд"))

        val page = loadAll(dao.getTransactionsSearchFtsPaged(0L, Long.MAX_VALUE, null, "обед*"))

        page shouldHaveSize 1
    }

    @Test
    fun countByUnique_detects_duplicates() = runTest {
        val date = 1000L
        dao.insert(tx(date = date, amountMinor = 10_000L, category = "Еда", note = "обед"))

        val count = dao.countByUnique(date, 10_000L, "Еда", "обед")
        count shouldBe 1

        val countZero = dao.countByUnique(date, 10_000L, "Еда", "другое")
        countZero shouldBe 0
    }

    @Test
    fun updateCategoryName_renames() = runTest {
        dao.insert(tx(category = "Еда"))
        dao.insert(tx(category = "Транспорт"))

        dao.updateCategoryName("Еда", "Питание")

        val all = dao.getAllTransactionsOnce()
        all.filter { it.category == "Питание" } shouldHaveSize 1
        all.filter { it.category == "Еда" } shouldHaveSize 0
    }

    @Test
    fun clearCategoryName_sets_default() = runTest {
        dao.insert(tx(category = "СтараяКатегория"))

        dao.clearCategoryName("СтараяКатегория")

        val all = dao.getAllTransactionsOnce()
        all[0].category shouldBe "Без категории"
    }

    @Test
    fun deleteAll_clears_table() = runTest {
        // строки различаются датой: уникальный индекс transactions
        // (date, amount, category, note) не даёт вставить одинаковые
        dao.insert(tx(date = 1000L))
        dao.insert(tx(date = 2000L))
        dao.insert(tx(date = 3000L))

        dao.deleteAll()

        dao.getAllTransactionsOnce() shouldHaveSize 0
    }

    @Test
    fun getMonthTotals_groups_by_month_and_type() = runTest {
        val janStart = 1735689600000L
        dao.insert(tx(amountMinor = 100_000L, type = TransactionType.EXPENSE, date = janStart))
        dao.insert(tx(amountMinor = 500_000L, type = TransactionType.INCOME, date = janStart))

        dao.getMonthTotals().test {
            val totals = awaitItem()
            totals shouldHaveSize 2
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ===== ПОИСК ВНУТРИ ПЕРИОДА И ТИПА (экран «История») =====

    @Test
    fun searchFtsPaged_finds_by_note_within_period() = runTest {
        dao.insert(tx(note = "обед в кафе", date = 2000L))
        dao.insert(tx(note = "проезд", date = 2000L))

        val page = loadAll(dao.getTransactionsSearchFtsPaged(0L, Long.MAX_VALUE, null, "обед*"))

        page shouldHaveSize 1
        page[0].note shouldBe "обед в кафе"
    }

    @Test
    fun searchFtsPaged_excludes_matches_outside_period() = runTest {
        dao.insert(tx(note = "обед", date = 1000L))
        dao.insert(tx(note = "обед", date = 5000L))

        val page = loadAll(dao.getTransactionsSearchFtsPaged(2000L, 4000L, null, "обед*"))

        page shouldHaveSize 0
    }

    @Test
    fun searchFtsPaged_respects_type_filter() = runTest {
        // примечания различаются, т.к. уникальный индекс transactions
        // (date, amount, category, note) не включает type — иначе фикстуры слиплись бы
        dao.insert(tx(note = "обед", type = TransactionType.EXPENSE, date = 2000L))
        dao.insert(tx(note = "обед в кафе", type = TransactionType.INCOME, date = 2000L))

        val page = loadAll(
            dao.getTransactionsSearchFtsPaged(0L, Long.MAX_VALUE, TransactionType.EXPENSE, "обед*")
        )

        page shouldHaveSize 1
        page[0].type shouldBe TransactionType.EXPENSE
    }

    @Test
    fun searchAmountPaged_matches_exact_amount_only() = runTest {
        dao.insert(tx(amountMinor = 50_000L, date = 2000L))
        dao.insert(tx(amountMinor = 50_050L, date = 2000L))

        val page = loadAll(dao.getTransactionsSearchAmountPaged(0L, Long.MAX_VALUE, null, 50_000L))

        page shouldHaveSize 1
        page[0].amountMinor shouldBe 50_000L
    }

    @Test
    fun searchAmountPaged_applies_period_and_type() = runTest {
        // примечания различаются, т.к. уникальный индекс transactions
        // (date, amountMinor, category, note) не включает type
        // подходит по сумме, но вне периода
        dao.insert(tx(amountMinor = 50_000L, type = TransactionType.EXPENSE, date = 1000L, note = "а"))
        // подходит по периоду, но не по типу
        dao.insert(tx(amountMinor = 50_000L, type = TransactionType.INCOME, date = 2000L, note = "б"))
        // подходит по всем фильтрам
        dao.insert(tx(amountMinor = 50_000L, type = TransactionType.EXPENSE, date = 2000L, note = "в"))

        val page = loadAll(
            dao.getTransactionsSearchAmountPaged(2000L, 3000L, TransactionType.EXPENSE, 50_000L)
        )

        page shouldHaveSize 1
        page[0].date shouldBe 2000L
    }

    /** Загружает одну страницу PagingSource без добавления зависимости paging-testing. */
    private suspend fun <T : Any> loadAll(source: PagingSource<Int, T>): List<T> {
        val result = source.load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 50, placeholdersEnabled = false)
        )
        return (result as PagingSource.LoadResult.Page).data
    }
}
