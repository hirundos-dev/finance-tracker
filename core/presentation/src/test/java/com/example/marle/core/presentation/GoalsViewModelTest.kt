package com.example.marle.core.presentation

import android.content.Context
import app.cash.turbine.test
import com.example.marle.data.Goal
import com.example.marle.data.GoalProgress
import com.example.marle.data.GoalRepository
import com.example.marle.data.TransactionRepository
import com.example.marle.data.TransactionType
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import com.example.marle.core.common.EventHelper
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
    private lateinit var context: Context
    private lateinit var eventHelper: EventHelper
    private lateinit var viewModel: GoalsViewModel

    private val testGoal = Goal(
        id = 1, name = "Отпуск", keyword = "путешествие",
        targetAmountMinor = 10_000_000L, initialAmountMinor = 0L, iconName = "Flight", colorIndex = 0
    )
    private val testProgress = GoalProgress(id = 1, progressMinor = 2_500_000L)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        goalRepository = mockk(relaxed = true)
        transactionRepository = mockk(relaxed = true)
        context = mockk(relaxed = true)

        every { context.getString(any()) } returns "stub"
        every { context.getString(any(), any()) } returns "stub"
        every { goalRepository.onError } returns MutableSharedFlow<Unit>()
        every { goalRepository.getAllGoals() } returns flowOf(listOf(testGoal))
        every { goalRepository.getAllGoalsProgress(TransactionType.EXPENSE) } returns flowOf(listOf(testProgress))
        every { goalRepository.getGoalsMonthlyProgress(any(), any(), any()) } returns
            flowOf(listOf(GoalProgress(id = 1, progressMinor = 1_000_000L)))

        eventHelper = EventHelper()
        viewModel = GoalsViewModel(goalRepository, transactionRepository, context, eventHelper)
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
    fun `goalsWithProgress uses zero for missing progress`() = runTest {
        every { goalRepository.getAllGoalsProgress(TransactionType.EXPENSE) } returns flowOf(emptyList())

        val vm = GoalsViewModel(goalRepository, transactionRepository, context, eventHelper)
        vm.goalsWithProgress.test {
            val items = awaitItem()!!
            items.size shouldBe 1
            items[0].currentAmountMinor shouldBe 0L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `goalsWithProgress adds initial amount to progress`() = runTest {
        every { goalRepository.getAllGoals() } returns flowOf(listOf(testGoal.copy(initialAmountMinor = 4_000_000L)))

        val vm = GoalsViewModel(goalRepository, transactionRepository, context, eventHelper)
        vm.goalsWithProgress.test {
            val items = awaitItem()!!
            items[0].currentAmountMinor shouldBe 6_500_000L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addGoal passes initial amount`() = runTest {
        viewModel.addGoal(
            name = "Отпуск", keyword = "путешествие",
            targetAmountMinor = 10_000_000L, initialAmountMinor = 4_000_000L, iconName = "Flight", colorIndex = 0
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
            targetAmountMinor = 10_000_000L, initialAmountMinor = 0L, iconName = "Flight", colorIndex = 0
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
            targetAmountMinor = 10_000_000L, initialAmountMinor = 0L, iconName = "Flight", colorIndex = 0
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
            targetAmountMinor = 10_000_000L, initialAmountMinor = 0L, iconName = "Flight", colorIndex = 0
        )
        coVerify {
            goalRepository.addGoal(match {
                it.name == "Отпуск" &&
                        it.keyword == "путешествие" &&
                        it.targetAmountMinor == 10_000_000L &&
                        it.iconName == "Flight" &&
                        it.colorIndex == 0
            })
        }
    }

    @Test
    fun `addGoal sends success snackbar`() = runTest {
        viewModel.events.test {
            viewModel.addGoal(
                name = "Отпуск", keyword = "путешествие",
                targetAmountMinor = 10_000_000L, initialAmountMinor = 0L, iconName = "Flight", colorIndex = 0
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
                targetAmountMinor = 10_000_000L, initialAmountMinor = 0L, iconName = "Flight", colorIndex = 0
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
            targetAmountMinor = 15_000_000L, initialAmountMinor = 0L, iconName = "Flight", colorIndex = 1, goalId = 1L
        )
        coVerify {
            goalRepository.updateGoal(match {
                it.name == "Отпуск" && it.keyword == "путешествие"
            })
        }
    }

    @Test
    fun `updateGoal sends success snackbar`() = runTest {
        viewModel.events.test {
            viewModel.updateGoal(
                name = "Отпуск", keyword = "путешествие",
                targetAmountMinor = 15_000_000L, initialAmountMinor = 0L, iconName = "Flight", colorIndex = 1, goalId = 1L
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
                targetAmountMinor = 15_000_000L, initialAmountMinor = 0L, iconName = "Flight", colorIndex = 1, goalId = 1L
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
