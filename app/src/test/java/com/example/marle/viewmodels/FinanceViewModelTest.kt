package com.example.marle.viewmodels

import android.content.Context
import androidx.paging.PagingData
import app.cash.turbine.test
import com.example.marle.data.Category
import com.example.marle.data.CategoryRepository
import com.example.marle.data.CategoryTotalWithCount
import com.example.marle.data.MonthCategoryDto
import com.example.marle.data.MonthTotalDto
import com.example.marle.data.PeriodSummaryDto
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionRepository
import com.example.marle.data.TransactionType
import com.example.marle.utils.EventHelper
import com.example.marle.utils.SnackbarType
import com.example.marle.utils.UiEvent
import com.example.marle.utils.endOfMonth
import com.example.marle.utils.endOfYear
import com.example.marle.utils.getMonthName
import com.example.marle.utils.startOfMonth
import com.example.marle.utils.startOfYear
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FinanceViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: TransactionRepository
    private lateinit var categoryRepository: CategoryRepository
    private lateinit var context: Context
    private lateinit var eventHelper: EventHelper
    private lateinit var viewModel: FinanceViewModel

    private val onErrorFlow = MutableSharedFlow<Unit>()

    private val expenseCategory = Category(
        id = 1, name = "Еда", type = TransactionType.EXPENSE,
        keywords = "кафе", iconName = "Restaurant", colorIndex = 2
    )
    private val incomeCategory = Category(
        id = 2, name = "Зарплата", type = TransactionType.INCOME,
        keywords = "зп", iconName = "TrendingUp", colorIndex = 0
    )
    private val testTransaction = Transaction(
        id = 1, amount = 500.0, category = "Еда",
        type = TransactionType.EXPENSE, date = 1_721_200_000_000L, note = "обед"
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        categoryRepository = mockk(relaxed = true)
        context = mockk(relaxed = true)

        every { context.getString(any()) } returns "stub"
        every { context.getString(any(), any()) } returns "stub"

        every { repository.onError } returns onErrorFlow
        every { categoryRepository.onError } returns MutableSharedFlow()
        every { categoryRepository.getExpenseCategories() } returns flowOf(listOf(expenseCategory))
        every { categoryRepository.getIncomeCategories() } returns flowOf(listOf(incomeCategory))
        every { repository.getRecentTransactions(FinanceViewModel.RECENT_TRANSACTIONS_LIMIT) } returns
            flowOf(listOf(testTransaction))

        eventHelper = EventHelper()
        viewModel = FinanceViewModel(repository, categoryRepository, context, eventHelper, testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ===== Потоки данных =====

    @Test
    fun `allCategories merges expense and income categories`() = runTest {
        viewModel.allCategories.test {
            var categories = awaitItem()
            if (categories.isEmpty()) categories = awaitItem()

            categories shouldHaveSize 2
            categories.map { it.name } shouldBe listOf("Еда", "Зарплата")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `recentTransactions delegates limit to repository`() = runTest {
        viewModel.recentTransactions.test {
            var transactions = awaitItem()
            if (transactions == null) transactions = awaitItem()

            transactions shouldBe listOf(testTransaction)
            cancelAndIgnoreRemainingEvents()
        }
        verify { repository.getRecentTransactions(FinanceViewModel.RECENT_TRANSACTIONS_LIMIT) }
    }

    @Test
    fun `allMonthsData aggregates totals and categories by month`() = runTest {
        // combine(...) захватывает флоу репозитория в момент конструирования VM,
        // поэтому VM создаём после стабов
        every { repository.getMonthTotals() } returns flowOf(
            listOf(
                MonthTotalDto(2026, 1, TransactionType.INCOME, 100.0),
                MonthTotalDto(2026, 1, TransactionType.EXPENSE, 40.0)
            )
        )
        every { repository.getMonthCategoryTotals() } returns flowOf(
            listOf(MonthCategoryDto(2026, 1, TransactionType.EXPENSE, "Еда", 40.0, 2))
        )
        val vm = FinanceViewModel(repository, categoryRepository, context, eventHelper, testDispatcher)

        vm.allMonthsData.test {
            var months = awaitItem()
            if (months == null) months = awaitItem()

            months shouldBe listOf(
                FinanceViewModel.MonthSummary(
                    label = getMonthName(0),
                    year = 2026,
                    month = 0,
                    income = 100.0,
                    expense = 40.0,
                    expenseCategories = listOf(CategoryTotalWithCount("Еда", 40.0, 2)),
                    incomeCategories = emptyList()
                )
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `allYearsData groups months by year and merges categories`() = runTest {
        every { repository.getMonthTotals() } returns flowOf(
            listOf(
                MonthTotalDto(2025, 12, TransactionType.INCOME, 10.0),
                MonthTotalDto(2025, 12, TransactionType.EXPENSE, 5.0),
                MonthTotalDto(2026, 1, TransactionType.INCOME, 100.0),
                MonthTotalDto(2026, 1, TransactionType.EXPENSE, 40.0)
            )
        )
        every { repository.getMonthCategoryTotals() } returns flowOf(
            listOf(MonthCategoryDto(2026, 1, TransactionType.EXPENSE, "Еда", 40.0, 2))
        )
        val vm = FinanceViewModel(repository, categoryRepository, context, eventHelper, testDispatcher)

        vm.allYearsData.test {
            var years = awaitItem()
            if (years == null) years = awaitItem()

            years shouldBe listOf(
                FinanceViewModel.YearSummary(
                    label = "2025",
                    year = 2025,
                    income = 10.0,
                    expense = 5.0,
                    expenseCategories = emptyList(),
                    incomeCategories = emptyList()
                ),
                FinanceViewModel.YearSummary(
                    label = "2026",
                    year = 2026,
                    income = 100.0,
                    expense = 40.0,
                    expenseCategories = listOf(CategoryTotalWithCount("Еда", 40.0, 2)),
                    incomeCategories = emptyList()
                )
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ===== Делегирование в репозиторий =====

    @Test
    fun `getTransactionById delegates to repository`() = runTest {
        coEvery { repository.getTransactionById(1L) } returns testTransaction

        viewModel.getTransactionById(1L) shouldBe testTransaction
    }

    @Test
    fun `getTransactionsByCategory delegates to repository`() = runTest {
        every { repository.getTransactionsByCategory("Еда") } returns flowOf(listOf(testTransaction))

        viewModel.getTransactionsByCategory("Еда").first() shouldBe listOf(testTransaction)
    }

    @Test
    fun `getPeriodSummary delegates income and expense types`() = runTest {
        val summary = PeriodSummaryDto(income = 100.0, expense = 40.0)
        every {
            repository.getPeriodSummary(10L, 20L, TransactionType.INCOME, TransactionType.EXPENSE)
        } returns flowOf(summary)

        viewModel.getPeriodSummary(10L, 20L).first() shouldBe summary
    }

    @Test
    fun `getAverageMonthlyAmount delegates to repository`() = runTest {
        coEvery {
            repository.getAverageMonthlyAmount("Еда", TransactionType.EXPENSE, 1L, 2L)
        } returns 12.5

        viewModel.getAverageMonthlyAmount("Еда", TransactionType.EXPENSE, 1L, 2L) shouldBe 12.5
    }

    @Test
    fun `getCategorySumByTypeAndPeriod delegates to repository`() = runTest {
        coEvery {
            repository.getCategorySumByTypeAndPeriod("Еда", TransactionType.EXPENSE, 1L, 2L)
        } returns 99.0

        viewModel.getCategorySumByTypeAndPeriod("Еда", TransactionType.EXPENSE, 1L, 2L) shouldBe 99.0
    }

    @Test
    fun `getTransactionsByCategoryAndDate uses month bounds for a concrete month`() = runTest {
        every { repository.getTransactionsByCategoryAndDate(any(), any(), any()) } returns flowOf(emptyList())

        viewModel.getTransactionsByCategoryAndDate("Еда", year = 2026, month = 0)

        verify {
            repository.getTransactionsByCategoryAndDate(
                "Еда", startOfMonth(0, 2026), endOfMonth(0, 2026)
            )
        }
    }

    @Test
    fun `getTransactionsByCategoryAndDate uses year bounds when month is minus one`() = runTest {
        every { repository.getTransactionsByCategoryAndDate(any(), any(), any()) } returns flowOf(emptyList())

        viewModel.getTransactionsByCategoryAndDate("Еда", year = 2026, month = -1)

        verify {
            repository.getTransactionsByCategoryAndDate(
                "Еда", startOfYear(2026), endOfYear(2026)
            )
        }
    }

    @Test
    fun `getTransactionsForPeriodPaged delegates filters`() = runTest {
        every { repository.getTransactionsFilteredPaged(any(), any(), any()) } returns flowOf(PagingData.empty())

        viewModel.getTransactionsForPeriodPaged(1L, 2L, TransactionType.EXPENSE)

        verify { repository.getTransactionsFilteredPaged(1L, 2L, TransactionType.EXPENSE) }
    }

    @Test
    fun `getTransactionsSearchPaged delegates query`() = runTest {
        every { repository.getTransactionsSearchPaged(any(), any(), any(), any()) } returns
            flowOf(PagingData.empty())

        viewModel.getTransactionsSearchPaged(1L, 2L, null, "обед")

        verify { repository.getTransactionsSearchPaged(1L, 2L, null, "обед") }
    }

    // ===== События и запись =====

    @Test
    fun `addTransaction calls repository and emits success`() = runTest {
        viewModel.events.test {
            viewModel.addTransaction(testTransaction)

            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            event.type shouldBe SnackbarType.SUCCESS
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { repository.addTransaction(testTransaction) }
    }

    @Test
    fun `addTransaction on failure emits error`() = runTest {
        coEvery { repository.addTransaction(any()) } throws IllegalStateException("disk full")

        viewModel.events.test {
            viewModel.addTransaction(testTransaction)

            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            event.type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `updateTransaction emits info snackbar`() = runTest {
        viewModel.events.test {
            viewModel.updateTransaction(testTransaction)

            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            event.type shouldBe SnackbarType.INFO
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { repository.updateTransaction(testTransaction) }
    }

    @Test
    fun `deleteTransaction emits info`() = runTest {
        viewModel.events.test {
            viewModel.deleteTransaction(testTransaction)

            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            event.type shouldBe SnackbarType.INFO
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { repository.deleteTransaction(testTransaction) }
    }

    @Test
    fun `repository onError emits error snackbar`() = runTest {
        viewModel.events.test {
            onErrorFlow.emit(Unit)

            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            event.type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }
}