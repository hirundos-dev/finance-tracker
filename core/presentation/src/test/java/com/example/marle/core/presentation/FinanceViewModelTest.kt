package com.example.marle.core.presentation

import android.content.Context
import androidx.paging.PagingData
import app.cash.turbine.test
import com.example.marle.data.Category
import com.example.marle.data.CategoryRepository
import com.example.marle.data.CategoryTotalWithCount
import com.example.marle.data.Merchant
import com.example.marle.data.MerchantRepository
import com.example.marle.data.MonthCategoryDto
import com.example.marle.data.MonthTotalDto
import com.example.marle.data.PeriodSummaryDto
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionRepository
import com.example.marle.data.TransactionType
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import com.example.marle.utils.endOfMonth
import com.example.marle.utils.endOfYear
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
import kotlinx.coroutines.flow.filterNotNull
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
    private lateinit var merchantRepository: MerchantRepository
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
        id = 1, amountMinor = 50_000L, category = "Еда",
        type = TransactionType.EXPENSE, date = 1_721_200_000_000L, note = "обед"
    )
    private val magnitMerchant = Merchant(
        id = 7L, name = "Магнит", keywords = "МАГНИТ",
        imagePath = "merchants/magnit.png"
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        categoryRepository = mockk(relaxed = true)
        merchantRepository = mockk(relaxed = true)
        context = mockk(relaxed = true)

        every { context.getString(any()) } returns "stub"
        every { context.getString(any(), any()) } returns "stub"

        every { repository.onError } returns onErrorFlow
        every { categoryRepository.onError } returns MutableSharedFlow()
        every { categoryRepository.getExpenseCategories() } returns flowOf(listOf(expenseCategory))
        every { categoryRepository.getIncomeCategories() } returns flowOf(listOf(incomeCategory))
        every { repository.getRecentTransactions(FinanceViewModel.RECENT_TRANSACTIONS_LIMIT) } returns
            flowOf(listOf(testTransaction))
        every { merchantRepository.observeAll() } returns flowOf(emptyList())

        eventHelper = EventHelper()
        viewModel = FinanceViewModel(repository, categoryRepository, merchantRepository, context, eventHelper, testDispatcher)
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
    fun `merchantVisuals resolves merchant by note keyword`() = runTest {
        every { merchantRepository.observeAll() } returns flowOf(listOf(magnitMerchant))
        val vm = FinanceViewModel(repository, categoryRepository, merchantRepository, context, eventHelper, testDispatcher)

        val visual = vm.merchantVisuals.filterNotNull().first().visualFor("МАГНИТ")

        visual?.imagePath shouldBe magnitMerchant.imagePath
    }

    @Test
    fun `merchantVisuals has no match for empty merchant list`() = runTest {
        every { merchantRepository.observeAll() } returns flowOf(emptyList())
        val vm = FinanceViewModel(repository, categoryRepository, merchantRepository, context, eventHelper, testDispatcher)

        vm.merchantVisuals.filterNotNull().first().visualFor("МАГНИТ") shouldBe null
    }

    @Test
    fun `allMonthsData aggregates totals and categories by month`() = runTest {
        // combine(...) захватывает флоу репозитория в момент конструирования VM,
        // поэтому VM создаём после стабов
        every { repository.getMonthTotals() } returns flowOf(
            listOf(
                MonthTotalDto(2026, 1, TransactionType.INCOME, 10_000L),
                MonthTotalDto(2026, 1, TransactionType.EXPENSE, 4_000L)
            )
        )
        every { repository.getMonthCategoryTotals() } returns flowOf(
            listOf(MonthCategoryDto(2026, 1, TransactionType.EXPENSE, "Еда", 4_000L, 2))
        )
        val vm = FinanceViewModel(repository, categoryRepository, merchantRepository, context, eventHelper, testDispatcher)

        vm.allMonthsData.test {
            var months = awaitItem()
            if (months == null) months = awaitItem()

            months shouldBe listOf(
                FinanceViewModel.MonthSummary(
                    year = 2026,
                    month = 0,
                    incomeMinor = 10_000L,
                    expenseMinor = 4_000L,
                    expenseCategories = listOf(CategoryTotalWithCount("Еда", 4_000L, 2)),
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
                MonthTotalDto(2025, 12, TransactionType.INCOME, 1_000L),
                MonthTotalDto(2025, 12, TransactionType.EXPENSE, 500L),
                MonthTotalDto(2026, 1, TransactionType.INCOME, 10_000L),
                MonthTotalDto(2026, 1, TransactionType.EXPENSE, 4_000L)
            )
        )
        every { repository.getMonthCategoryTotals() } returns flowOf(
            listOf(MonthCategoryDto(2026, 1, TransactionType.EXPENSE, "Еда", 4_000L, 2))
        )
        val vm = FinanceViewModel(repository, categoryRepository, merchantRepository, context, eventHelper, testDispatcher)

        vm.allYearsData.test {
            var years = awaitItem()
            if (years == null) years = awaitItem()

            years shouldBe listOf(
                FinanceViewModel.YearSummary(
                    year = 2025,
                    incomeMinor = 1_000L,
                    expenseMinor = 500L,
                    expenseCategories = emptyList(),
                    incomeCategories = emptyList()
                ),
                FinanceViewModel.YearSummary(
                    year = 2026,
                    incomeMinor = 10_000L,
                    expenseMinor = 4_000L,
                    expenseCategories = listOf(CategoryTotalWithCount("Еда", 4_000L, 2)),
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
        val summary = PeriodSummaryDto(incomeMinor = 10_000L, expenseMinor = 4_000L)
        every {
            repository.getPeriodSummary(10L, 20L, TransactionType.INCOME, TransactionType.EXPENSE)
        } returns flowOf(summary)

        viewModel.getPeriodSummary(10L, 20L).first() shouldBe summary
    }

    @Test
    fun `getAverageMonthlyAmount delegates to repository`() = runTest {
        coEvery {
            repository.getAverageMonthlyAmount("Еда", TransactionType.EXPENSE, 1L, 2L)
        } returns 1_250L

        viewModel.getAverageMonthlyAmount("Еда", TransactionType.EXPENSE, 1L, 2L) shouldBe 1_250L
    }

    @Test
    fun `getCategorySumByTypeAndPeriod delegates to repository`() = runTest {
        coEvery {
            repository.getCategorySumByTypeAndPeriod("Еда", TransactionType.EXPENSE, 1L, 2L)
        } returns 9_900L

        viewModel.getCategorySumByTypeAndPeriod("Еда", TransactionType.EXPENSE, 1L, 2L) shouldBe 9_900L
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