package com.example.marle.core.presentation

import android.content.Context
import app.cash.turbine.test
import com.example.marle.data.Bank
import com.example.marle.data.CashbackCategory
import com.example.marle.data.CashbackEntryRow
import com.example.marle.data.CashbackRepository
import com.example.marle.utils.CashbackPeriod
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import com.example.marle.utils.buildCashbackGroups
import com.example.marle.utils.cashbackPeriod
import io.kotest.matchers.shouldBe
import io.mockk.CapturingSlot
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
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
import com.example.marle.core.ui.navigation.Screen

@OptIn(ExperimentalCoroutinesApi::class)
class CashbackViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val currentPeriod: CashbackPeriod = cashbackPeriod(offset = 0)
    private val nextPeriod: CashbackPeriod = cashbackPeriod(offset = 1)

    private val groceries = CashbackCategory(id = 1, name = "Продукты", presetKey = "groceries")
    private val beauty = CashbackCategory(id = 2, name = "Красота", presetKey = "beauty")
    private val vtb = Bank(id = 10, name = "ВТБ", presetKey = "vtb", logoKey = "logo_vtb")
    private val alfa = Bank(id = 11, name = "Альфа-Банк", presetKey = "alfa", logoKey = "logo_alfa")

    private val currentRows = listOf(
        CashbackEntryRow(bank = vtb, category = groceries, percent = 5.0),
        CashbackEntryRow(bank = alfa, category = groceries, percent = 3.0)
    )
    private val nextRows = listOf(
        CashbackEntryRow(bank = alfa, category = beauty, percent = 7.0)
    )

    private lateinit var repository: CashbackRepository
    private lateinit var context: Context
    private lateinit var eventHelper: EventHelper
    private lateinit var errorFlow: MutableSharedFlow<Unit>
    private lateinit var viewModel: CashbackViewModel

    private val requestedPeriods = mutableListOf<Pair<Int, Int>>()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        context = mockk(relaxed = true)
        every { context.getString(any()) } returns "stub"
        every { context.getString(any(), any()) } returns "stub"
        errorFlow = MutableSharedFlow()
        every { repository.onError } returns errorFlow
        every { repository.observeBanks() } returns flowOf(listOf(vtb, alfa))
        every { repository.observeCategories() } returns flowOf(listOf(groceries, beauty))
        every { repository.observeEntries(any(), any()) } answers {
            val year = firstArg<Int>()
            val month = secondArg<Int>()
            requestedPeriods += year to month
            flowOf(rowsFor(CashbackPeriod(year, month)))
        }
        eventHelper = EventHelper()
        viewModel = CashbackViewModel(repository, context, eventHelper)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun rowsFor(period: CashbackPeriod): List<CashbackEntryRow> = when (period) {
        currentPeriod -> currentRows
        nextPeriod -> nextRows
        else -> emptyList()
    }

    @Test
    fun `selectedGroups builds groups of the current month on start`() = runTest {
        viewModel.selectedGroups.test {
            awaitItem() shouldBe buildCashbackGroups(currentRows)
            cancelAndIgnoreRemainingEvents()
        }
        requestedPeriods.distinct() shouldBe listOf(currentPeriod.year to currentPeriod.month)
    }

    @Test
    fun `selectMonth one switches the screen to the next month`() = runTest {
        viewModel.selectedGroups.test {
            awaitItem() shouldBe buildCashbackGroups(currentRows)
            viewModel.selectMonth(1)
            awaitItem() shouldBe buildCashbackGroups(nextRows)
            cancelAndIgnoreRemainingEvents()
        }
        requestedPeriods.last() shouldBe (nextPeriod.year to nextPeriod.month)
    }

    @Test
    fun `currentGroups stays on the current month when the next month is selected`() = runTest {
        viewModel.currentGroups.test {
            awaitItem() shouldBe buildCashbackGroups(currentRows)
            viewModel.selectMonth(1)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        requestedPeriods.filter { it == (nextPeriod.year to nextPeriod.month) } shouldBe emptyList()
    }

    @Test
    fun `saveEntries writes entries of the selected month`() = runTest {
        viewModel.selectMonth(1)
        viewModel.saveEntries(bankId = 11L, entries = listOf(CategoryPercent(categoryId = 2L, percent = 7.0)))
        coVerify {
            repository.saveBankMonth(
                bankId = 11L,
                year = nextPeriod.year,
                month = nextPeriod.month,
                entries = match { entries ->
                    entries.size == 1 &&
                            entries[0].bankId == 11L &&
                            entries[0].categoryId == 2L &&
                            entries[0].percent == 7.0 &&
                            entries[0].year == nextPeriod.year &&
                            entries[0].month == nextPeriod.month
                }
            )
        }
    }

    @Test
    fun `saveEntries with an empty list clears the bank month`() = runTest {
        viewModel.saveEntries(bankId = 10L, entries = emptyList())
        val slot: CapturingSlot<List<com.example.marle.data.CashbackEntry>> = io.mockk.slot()
        coVerify {
            repository.saveBankMonth(
                bankId = 10L,
                year = currentPeriod.year,
                month = currentPeriod.month,
                entries = capture(slot)
            )
        }
        slot.captured shouldBe emptyList()
    }

    @Test
    fun `addCustomCategory ignores a blank name`() = runTest {
        viewModel.addCustomCategory("   ", iconName = "ShoppingCart", colorIndex = 2)
        coVerify(exactly = 0) { repository.addCustomCategory(any(), any(), any()) }
    }

    @Test
    fun `addCustomCategory passes the icon and color to the repository`() = runTest {
        viewModel.addCustomCategory("Зоотовары", iconName = "Pets", colorIndex = 5)
        coVerify { repository.addCustomCategory("Зоотовары", "Pets", 5) }
    }

    @Test
    fun `updateCategoryVisuals ignores a non-positive id`() = runTest {
        viewModel.updateCategoryVisuals(id = 0, iconName = "Pets", colorIndex = 5)
        coVerify(exactly = 0) { repository.updateCategoryVisuals(any(), any(), any()) }
    }

    @Test
    fun `updateCategoryVisuals passes the icon and color to the repository`() = runTest {
        viewModel.updateCategoryVisuals(id = 7, iconName = "Pets", colorIndex = 5)
        coVerify { repository.updateCategoryVisuals(7, "Pets", 5) }
    }

    @Test
    fun `addCustomBank passes the name and the selected color to the repository`() = runTest {
        viewModel.addCustomBank(name = "Тинькофф", colorIndex = 3)
        coVerify { repository.addCustomBank(name = "Тинькофф", colorIndex = 3) }
    }

    @Test
    fun `repository error sends a snackbar event`() = runTest {
        viewModel.events.test {
            errorFlow.emit(Unit)
            val event = awaitItem()
            (event is UiEvent.ShowSnackbar) shouldBe true
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }
}
