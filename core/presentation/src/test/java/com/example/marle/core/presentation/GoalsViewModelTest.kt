package com.example.marle.core.presentation

import android.content.Context
import app.cash.turbine.test
import com.example.marle.core.common.DEFAULT_QUICK_AMOUNTS_MINOR
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SAVINGS_CATEGORY_NAME
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import com.example.marle.data.Category
import com.example.marle.data.CategoryRepository
import com.example.marle.data.Goal
import com.example.marle.data.GoalLastContribution
import com.example.marle.data.GoalProgress
import com.example.marle.data.GoalRepository
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionRepository
import com.example.marle.data.TransactionType
import com.example.marle.data.parseKeywords
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GoalsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var goalRepository: GoalRepository
    private lateinit var transactionRepository: TransactionRepository
    private lateinit var categoryRepository: CategoryRepository
    private lateinit var context: Context
    private lateinit var eventHelper: EventHelper
    private lateinit var viewModel: GoalsViewModel

    private val lastContributionMillis = 1_700_000_000_000L

    private val testGoal = Goal(
        id = 1, name = "Отпуск", keyword = "путешествие",
        targetAmountMinor = 10_000_000L, initialAmountMinor = 0L
    )
    private val testProgress = GoalProgress(id = 1, progressMinor = 2_500_000L)

    private fun expenseCategory(name: String, keywords: String) = Category(
        name = name, keywords = keywords, type = TransactionType.EXPENSE
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        goalRepository = mockk(relaxed = true)
        transactionRepository = mockk(relaxed = true)
        categoryRepository = mockk(relaxed = true)
        context = mockk(relaxed = true)

        every { context.getString(any()) } returns "stub"
        every { context.getString(any(), any()) } returns "stub"
        every { goalRepository.onError } returns MutableSharedFlow<Unit>()
        every { goalRepository.getAllGoals() } returns flowOf(listOf(testGoal))
        every { goalRepository.getAllGoalsProgress(TransactionType.EXPENSE) } returns flowOf(listOf(testProgress))
        every { goalRepository.getGoalsMonthlyProgress(any(), any(), any()) } returns
            flowOf(listOf(GoalProgress(id = 1, progressMinor = 1_000_000L)))
        every { goalRepository.getLastGoalContributions(TransactionType.EXPENSE) } returns
            flowOf(listOf(GoalLastContribution(id = 1, lastContributionDate = lastContributionMillis)))
        coEvery { categoryRepository.getAllOnce() } returns emptyList()

        eventHelper = EventHelper()
        viewModel = GoalsViewModel(goalRepository, transactionRepository, context, eventHelper, categoryRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `goalsWithProgress combines goals and progress`() = runTest {
        viewModel.goalsWithProgress.test {
            val items = awaitItem()!!
            items.size shouldBe 1
            items[0].goal shouldBe testGoal
            items[0].currentAmountMinor shouldBe 2_500_000L
            items[0].monthContributionMinor shouldBe 1_000_000L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `goalsWithProgress includes last contribution date`() = runTest {
        viewModel.goalsWithProgress.test {
            val items = awaitItem()!!
            items[0].lastContributionDate shouldBe lastContributionMillis
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `goalsWithProgress uses zero for missing progress`() = runTest {
        every { goalRepository.getAllGoalsProgress(TransactionType.EXPENSE) } returns flowOf(emptyList())

        val vm = GoalsViewModel(goalRepository, transactionRepository, context, eventHelper, categoryRepository)
        vm.goalsWithProgress.test {
            val items = awaitItem()!!
            items[0].currentAmountMinor shouldBe 0L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `goalsWithProgress has no last contribution date when stream is empty`() = runTest {
        every { goalRepository.getLastGoalContributions(TransactionType.EXPENSE) } returns flowOf(emptyList())

        val vm = GoalsViewModel(goalRepository, transactionRepository, context, eventHelper, categoryRepository)
        vm.goalsWithProgress.test {
            val items = awaitItem()!!
            items[0].lastContributionDate shouldBe null
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `goalsWithProgress adds initial amount to progress`() = runTest {
        every { goalRepository.getAllGoals() } returns flowOf(listOf(testGoal.copy(initialAmountMinor = 4_000_000L)))

        val vm = GoalsViewModel(goalRepository, transactionRepository, context, eventHelper, categoryRepository)
        vm.goalsWithProgress.test {
            val items = awaitItem()!!
            items[0].currentAmountMinor shouldBe 6_500_000L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `getGoalContributions returns empty for blank keyword without repository call`() = runTest {
        viewModel.getGoalContributions("   ").test {
            awaitItem() shouldBe emptyList()
            cancelAndIgnoreRemainingEvents()
        }
        verify(exactly = 0) { transactionRepository.getTransactionsByKeyword(any()) }
    }

    @Test
    fun `getGoalContributions keeps only expenses with exact keyword`() = runTest {
        val matching = Transaction(
            amountMinor = 100_000L, category = "Путешествия",
            type = TransactionType.EXPENSE, date = 10L, note = "ПУТЕШЕСТВИЕ"
        )
        val income = matching.copy(id = 2, type = TransactionType.INCOME)
        val otherNote = matching.copy(id = 3, note = "поездка")
        every { transactionRepository.getTransactionsByKeyword("путешествие") } returns
            flowOf(listOf(matching, income, otherNote))

        viewModel.getGoalContributions("путешествие").test {
            awaitItem() shouldBe listOf(matching)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `quickContributionAmounts for blank keyword returns defaults`() = runTest {
        viewModel.quickContributionAmounts("  ").test {
            awaitItem() shouldBe DEFAULT_QUICK_AMOUNTS_MINOR
            cancelAndIgnoreRemainingEvents()
        }
        verify(exactly = 0) { transactionRepository.getTransactionsByKeyword(any()) }
    }

    @Test
    fun `quickContributionAmounts uses popular amounts from goal history`() = runTest {
        val amounts = listOf(456_700L, 1_254_600L)
        every { transactionRepository.getTransactionsByKeyword("путешествие") } returns
            flowOf(amounts.map { amount ->
                Transaction(
                    amountMinor = amount, category = "Путешествия",
                    type = TransactionType.EXPENSE, date = amount, note = "путешествие"
                )
            })

        viewModel.quickContributionAmounts("путешествие").test {
            awaitItem() shouldBe listOf(456_700L, 1_254_600L, 1_500_000L)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addQuickContribution uses category found by keyword`() = runTest {
        coEvery { categoryRepository.getAllOnce() } returns
            listOf(expenseCategory("Путешествия", "поездка, путешествие"))

        viewModel.addQuickContribution(testGoal, 150_000L)

        coVerify {
            transactionRepository.addTransaction(match {
                it.amountMinor == 150_000L &&
                    it.category == "Путешествия" &&
                    it.type == TransactionType.EXPENSE &&
                    it.note == "путешествие" &&
                    it.date > 0L
            })
        }
        coVerify(exactly = 0) { categoryRepository.addCategory(any()) }
        coVerify(exactly = 0) { categoryRepository.updateCategory(any()) }
    }

    @Test
    fun `addQuickContribution creates savings category when no match exists`() = runTest {
        coEvery { categoryRepository.getAllOnce() } returns emptyList()

        viewModel.addQuickContribution(testGoal, 100_000L)

        coVerify {
            categoryRepository.addCategory(match {
                it.name == SAVINGS_CATEGORY_NAME &&
                    it.type == TransactionType.EXPENSE &&
                    it.keywords == "путешествие"
            })
        }
        coVerify(exactly = 0) { categoryRepository.updateCategory(any()) }
        coVerify {
            transactionRepository.addTransaction(match {
                it.category == SAVINGS_CATEGORY_NAME && it.type == TransactionType.EXPENSE
            })
        }
    }

    @Test
    fun `addQuickContribution updates existing savings keywords without duplicates`() = runTest {
        coEvery { categoryRepository.getAllOnce() } returns
            listOf(expenseCategory(SAVINGS_CATEGORY_NAME, "отпуск"))

        viewModel.addQuickContribution(testGoal, 100_000L)
        viewModel.addQuickContribution(testGoal, 200_000L)

        coVerify(exactly = 2) {
            categoryRepository.updateCategory(match {
                it.name == SAVINGS_CATEGORY_NAME &&
                    parseKeywords(it.keywords) == listOf("отпуск", "путешествие")
            })
        }
        coVerify(exactly = 0) { categoryRepository.addCategory(any()) }
        coVerify(exactly = 2) {
            transactionRepository.addTransaction(match { it.type == TransactionType.EXPENSE })
        }
    }

    @Test
    fun `addQuickContribution with blank keyword keeps note empty and generates no keyword`() = runTest {
        val goal = testGoal.copy(keyword = "")
        coEvery { categoryRepository.getAllOnce() } returns emptyList()

        viewModel.addQuickContribution(goal, 50_000L)

        coVerify {
            transactionRepository.addTransaction(match {
                it.note == "" && it.type == TransactionType.EXPENSE && it.amountMinor == 50_000L
            })
        }
        coVerify { categoryRepository.addCategory(match { it.keywords == "" }) }
    }

    @Test
    fun `addQuickContribution sends success snackbar`() = runTest {
        viewModel.events.test {
            viewModel.addQuickContribution(testGoal, 100_000L)

            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.SUCCESS
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addQuickContribution on error sends error snackbar`() = runTest {
        coEvery { transactionRepository.addTransaction(any()) } throws RuntimeException("db error")

        viewModel.events.test {
            viewModel.addQuickContribution(testGoal, 100_000L)

            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addGoal stamps creation date as epoch day`() = runTest {
        viewModel.addGoal(
            name = "Отпуск", keyword = "путешествие",
            targetAmountMinor = 10_000_000L, initialAmountMinor = 0L,
            deadlineEpochDay = null
        )
        coVerify {
            goalRepository.addGoal(match {
                it.createdAtEpochDay == LocalDate.now().toEpochDay()
            })
        }
    }

    @Test
    fun `addGoal passes deadline to repository`() = runTest {
        viewModel.addGoal(
            name = "Отпуск", keyword = "путешествие",
            targetAmountMinor = 10_000_000L, initialAmountMinor = 0L,
            deadlineEpochDay = 20_000L
        )
        coVerify {
            goalRepository.addGoal(match {
                it.deadlineEpochDay == 20_000L
            })
        }
    }

    @Test
    fun `addGoal passes initial amount`() = runTest {
        viewModel.addGoal(
            name = "Отпуск", keyword = "путешествие",
            targetAmountMinor = 10_000_000L, initialAmountMinor = 4_000_000L,
            deadlineEpochDay = null
        )
        coVerify {
            goalRepository.addGoal(match {
                it.initialAmountMinor == 4_000_000L
            })
        }
    }

    @Test
    fun `addGoal normalizes keyword lowercase and trimmed`() = runTest {
        viewModel.addGoal(
            name = "Отпуск", keyword = "  ПУТЕШЕСТВИЕ  ",
            targetAmountMinor = 10_000_000L, initialAmountMinor = 0L,
            deadlineEpochDay = null
        )
        coVerify {
            goalRepository.addGoal(match {
                it.keyword == "путешествие"
            })
        }
    }

    @Test
    fun `addGoal trims name`() = runTest {
        viewModel.addGoal(
            name = "  Отпуск  ", keyword = "путешествие",
            targetAmountMinor = 10_000_000L, initialAmountMinor = 0L,
            deadlineEpochDay = null
        )
        coVerify {
            goalRepository.addGoal(match {
                it.name == "Отпуск"
            })
        }
    }

    @Test
    fun `addGoal calls repository with constructed goal`() = runTest {
        viewModel.addGoal(
            name = "Отпуск", keyword = "путешествие",
            targetAmountMinor = 10_000_000L, initialAmountMinor = 0L,
            deadlineEpochDay = null
        )
        coVerify {
            goalRepository.addGoal(match {
                it.name == "Отпуск" &&
                        it.keyword == "путешествие" &&
                        it.targetAmountMinor == 10_000_000L &&
                        it.initialAmountMinor == 0L &&
                        it.deadlineEpochDay == null
            })
        }
    }

    @Test
    fun `addGoal sends success snackbar`() = runTest {
        viewModel.events.test {
            viewModel.addGoal(
                name = "Отпуск", keyword = "путешествие",
                targetAmountMinor = 10_000_000L, initialAmountMinor = 0L,
                deadlineEpochDay = null
            )
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.SUCCESS
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addGoal on error sends error snackbar`() = runTest {
        coEvery { goalRepository.addGoal(any()) } throws RuntimeException("db error")

        viewModel.events.test {
            viewModel.addGoal(
                name = "Отпуск", keyword = "путешествие",
                targetAmountMinor = 10_000_000L, initialAmountMinor = 0L,
                deadlineEpochDay = null
            )
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `updateGoal normalizes keyword and name`() = runTest {
        viewModel.updateGoal(
            name = "  Отпуск  ", keyword = "  ПУТЕШЕСТВИЕ  ",
            targetAmountMinor = 15_000_000L, initialAmountMinor = 0L,
            deadlineEpochDay = null, goalId = 1L
        )
        coVerify {
            goalRepository.updateGoal(match {
                it.name == "Отпуск" && it.keyword == "путешествие"
            })
        }
    }

    @Test
    fun `updateGoal passes deadline and goal id`() = runTest {
        viewModel.updateGoal(
            name = "Отпуск", keyword = "путешествие",
            targetAmountMinor = 15_000_000L, initialAmountMinor = 0L,
            deadlineEpochDay = 21_000L, goalId = 1L
        )
        coVerify {
            goalRepository.updateGoal(match {
                it.id == 1L && it.deadlineEpochDay == 21_000L
            })
        }
    }

    @Test
    fun `updateGoal sends success snackbar`() = runTest {
        viewModel.events.test {
            viewModel.updateGoal(
                name = "Отпуск", keyword = "путешествие",
                targetAmountMinor = 15_000_000L, initialAmountMinor = 0L,
                deadlineEpochDay = null, goalId = 1L
            )
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.SUCCESS
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `updateGoal on error sends error snackbar`() = runTest {
        coEvery { goalRepository.updateGoal(any()) } throws RuntimeException("db error")

        viewModel.events.test {
            viewModel.updateGoal(
                name = "Отпуск", keyword = "путешествие",
                targetAmountMinor = 15_000_000L, initialAmountMinor = 0L,
                deadlineEpochDay = null, goalId = 1L
            )
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deleteGoal calls repository with goal id`() = runTest {
        viewModel.deleteGoal(testGoal)
        coVerify { goalRepository.deleteGoal(1L) }
    }

    @Test
    fun `deleteGoal sends success snackbar`() = runTest {
        viewModel.events.test {
            viewModel.deleteGoal(testGoal)
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.SUCCESS
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deleteGoal on error sends error snackbar`() = runTest {
        coEvery { goalRepository.deleteGoal(any()) } throws RuntimeException("db error")

        viewModel.events.test {
            viewModel.deleteGoal(testGoal)
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `getGoalById delegates to repository`() = runTest {
        coEvery { goalRepository.getGoalById(1L) } returns testGoal
        val result = viewModel.getGoalById(1L)
        result shouldBe testGoal
    }
}
