package com.example.marle.core.presentation

import android.content.Context
import android.net.Uri
import app.cash.turbine.test
import com.example.marle.data.Bank
import com.example.marle.data.CashbackCategory
import com.example.marle.data.CashbackEntryRow
import com.example.marle.data.CashbackRepository
import com.example.marle.data.VisualStore
import com.example.marle.utils.CashbackPeriod
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import com.example.marle.utils.buildCashbackGroups
import com.example.marle.utils.cashbackPeriod
import io.kotest.matchers.shouldBe
import io.mockk.CapturingSlot
import io.mockk.coEvery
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
    private val allSpending = CashbackCategory(id = 3, name = "Все траты", presetKey = "all")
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
    private lateinit var visualStore: VisualStore
    private lateinit var context: Context
    private lateinit var eventHelper: EventHelper
    private lateinit var errorFlow: MutableSharedFlow<Unit>
    private lateinit var viewModel: CashbackViewModel

    private val requestedPeriods = mutableListOf<Pair<Int, Int>>()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        visualStore = mockk(relaxed = true)
        context = mockk(relaxed = true)
        every { context.getString(any()) } returns "stub"
        every { context.getString(any(), any()) } returns "stub"
        errorFlow = MutableSharedFlow()
        every { repository.onError } returns errorFlow
        every { repository.observeBanks() } returns flowOf(listOf(vtb, alfa))
        every { repository.observeCategories() } returns flowOf(listOf(groceries, allSpending, beauty))
        every { repository.observeEntries(any(), any()) } answers {
            val year = firstArg<Int>()
            val month = secondArg<Int>()
            requestedPeriods += year to month
            flowOf(rowsFor(CashbackPeriod(year, month)))
        }
        eventHelper = EventHelper()
        viewModel = CashbackViewModel(repository, context, eventHelper, visualStore)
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
    fun `getCategory reads the category from repository`() = runTest {
        coEvery { repository.getCategory(1L) } returns groceries

        viewModel.getCategory(1L) shouldBe groceries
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
    fun `categories keeps all spending first`() = runTest {
        viewModel.categories.test {
            awaitItem()!!.first().presetKey shouldBe "all"
            cancelAndIgnoreRemainingEvents()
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
        coVerify(exactly = 0) { repository.addCustomCategory(any(), any(), any(), any()) }
    }

    @Test
    fun `addCustomCategory passes the icon and color to the repository`() = runTest {
        viewModel.addCustomCategory("Зоотовары", iconName = "Pets", colorIndex = 5)
        coVerify { repository.addCustomCategory("Зоотовары", "Pets", 5, "") }
    }

    @Test
    fun `addCustomCategory saves the picked photo and passes its path`() = runTest {
        val uri = mockk<Uri>()
        coEvery { visualStore.save(uri) } returns "visuals/new.jpg"

        viewModel.addCustomCategory("Зоотовары", iconName = "Pets", colorIndex = 5, imageUri = uri)

        coVerify { repository.addCustomCategory("Зоотовары", "Pets", 5, "visuals/new.jpg") }
    }

    @Test
    fun `addCustomCategory removes the saved photo when the category was not created`() = runTest {
        val uri = mockk<Uri>()
        coEvery { visualStore.save(uri) } returns "visuals/new.jpg"
        coEvery { repository.addCustomCategory(any(), any(), any(), any()) } returns -1L

        viewModel.addCustomCategory("Зоотовары", iconName = "Pets", colorIndex = 5, imageUri = uri)

        coVerify { visualStore.delete("visuals/new.jpg") }
    }

    @Test
    fun `updateCategoryVisuals ignores a non-positive id`() = runTest {
        viewModel.updateCategoryVisuals(id = 0, iconName = "Pets", colorIndex = 5)
        coVerify(exactly = 0) { repository.updateCategoryVisuals(any(), any(), any(), any()) }
    }

    @Test
    fun `updateCategoryVisuals passes the icon and color to the repository`() = runTest {
        viewModel.updateCategoryVisuals(id = 7, iconName = "Pets", colorIndex = 5)
        coVerify { repository.updateCategoryVisuals(7, "Pets", 5, "") }
    }

    @Test
    fun `updateCategoryVisuals deletes the previous photo when a new one is saved`() = runTest {
        val uri = mockk<Uri>()
        coEvery { repository.getCategory(7) } returns
            groceries.copy(id = 7, imagePath = "visuals/old.jpg")
        coEvery { visualStore.save(uri) } returns "visuals/new.jpg"

        viewModel.updateCategoryVisuals(7, "Pets", 5, imagePath = "", imageUri = uri)

        coVerify { visualStore.delete("visuals/old.jpg") }
        coVerify { repository.updateCategoryVisuals(7, "Pets", 5, "visuals/new.jpg") }
    }

    @Test
    fun `updateCategoryVisuals with an icon clears the photo`() = runTest {
        coEvery { repository.getCategory(7) } returns
            groceries.copy(id = 7, imagePath = "visuals/old.jpg")

        viewModel.updateCategoryVisuals(7, "Pets", 5, imagePath = "")

        coVerify { visualStore.delete("visuals/old.jpg") }
        coVerify { repository.updateCategoryVisuals(7, "Pets", 5, "") }
    }

    @Test
    fun `updateCategoryVisuals keeps the old photo when the new one fails to save`() = runTest {
        val uri = mockk<Uri>()
        coEvery { repository.getCategory(7) } returns
            groceries.copy(id = 7, imagePath = "visuals/old.jpg")
        coEvery { visualStore.save(uri) } returns ""

        viewModel.updateCategoryVisuals(7, "Pets", 5, imagePath = "", imageUri = uri)

        coVerify(exactly = 0) { visualStore.delete(any()) }
        coVerify { repository.updateCategoryVisuals(7, "Pets", 5, "visuals/old.jpg") }
    }

    @Test
    fun `updateCategoryVisuals keeps old photo when database write fails`() = runTest {
        coEvery { repository.getCategory(7) } returns
            groceries.copy(id = 7, imagePath = "visuals/old.jpg")
        coEvery { repository.updateCategoryVisuals(any(), any(), any(), any()) } throws RuntimeException("db")

        viewModel.updateCategoryVisuals(7, "Pets", 5, imagePath = "")

        coVerify(exactly = 0) { visualStore.delete(any()) }
    }

    @Test
    fun `addCustomBank passes the name and the selected color to the repository`() = runTest {
        viewModel.addCustomBank(name = "Тинькофф", iconName = "", colorIndex = 3)
        coVerify { repository.addCustomBank(name = "Тинькофф", iconName = "", colorIndex = 3, imagePath = "") }
    }

    @Test
    fun `addCustomBank saves the picked photo and passes its path`() = runTest {
        val uri = mockk<Uri>()
        coEvery { visualStore.save(uri) } returns "visuals/bank.jpg"

        viewModel.addCustomBank("Тинькофф", "Wallet", 3, uri)

        coVerify { repository.addCustomBank("Тинькофф", "Wallet", 3, "visuals/bank.jpg") }
    }

    @Test
    fun `addCustomBank removes the saved photo when the bank was not created`() = runTest {
        val uri = mockk<Uri>()
        coEvery { visualStore.save(uri) } returns "visuals/bank.jpg"
        coEvery { repository.addCustomBank(any(), any(), any(), any()) } returns -1L

        viewModel.addCustomBank("Тинькофф", "", 3, uri)

        coVerify { visualStore.delete("visuals/bank.jpg") }
    }

    @Test
    fun `updateBankVisuals deletes the previous photo when a new one is saved`() = runTest {
        val uri = mockk<Uri>()
        coEvery { repository.getBank(10) } returns vtb.copy(imagePath = "visuals/old.jpg")
        coEvery { visualStore.save(uri) } returns "visuals/new.jpg"

        viewModel.updateBankVisuals(10, "Wallet", 2, imageUri = uri)

        coVerify { visualStore.delete("visuals/old.jpg") }
        coVerify { repository.updateBankVisuals(10, "Wallet", 2, "visuals/new.jpg") }
    }

    @Test
    fun `updateBankVisuals keeps old photo when database write fails`() = runTest {
        coEvery { repository.getBank(10) } returns vtb.copy(imagePath = "visuals/old.jpg")
        coEvery { repository.updateBankVisuals(any(), any(), any(), any()) } throws RuntimeException("db")

        viewModel.updateBankVisuals(10, "Wallet", 2, imagePath = "")

        coVerify(exactly = 0) { visualStore.delete(any()) }
    }

    @Test
    fun `deleteBank deletes the bank photo file`() = runTest {
        coEvery { repository.getBank(10) } returns vtb.copy(imagePath = "visuals/bank.jpg")

        viewModel.deleteBank(10)

        coVerify { repository.deleteBank(10) }
        coVerify { visualStore.delete("visuals/bank.jpg") }
    }

    @Test
    fun `deleteCategory deletes the category photo file`() = runTest {
        coEvery { repository.getCategory(1) } returns groceries.copy(imagePath = "visuals/cat.jpg")

        viewModel.deleteCategory(1)

        coVerify { repository.deleteCategory(1) }
        coVerify { visualStore.delete("visuals/cat.jpg") }
    }

    @Test
    fun `updateCategory renames preset and keeps preset key`() = runTest {
        viewModel.updateCategory(groceries.copy(name = "Продукты 2")) shouldBe true
        coVerify {
            repository.updateCategory(
                id = 1L, name = "Продукты 2", isCustom = true,
                iconName = any(), colorIndex = any(), imagePath = any()
            )
        }
    }

    @Test
    fun `updateCategory keeps old photo when database write fails`() = runTest {
        coEvery { repository.getCategory(1) } returns groceries.copy(imagePath = "visuals/old.jpg")
        coEvery { repository.updateCategory(any(), any(), any(), any(), any(), any()) } throws RuntimeException("db")

        viewModel.updateCategory(groceries.copy(name = "Продукты 2"), clearImage = true) shouldBe false

        coVerify(exactly = 0) { visualStore.delete(any()) }
    }

    @Test
    fun `updateCategory rejects duplicate name`() = runTest {
        viewModel.categories.test {
            awaitItem()
            viewModel.updateCategory(groceries.copy(name = "Красота")) shouldBe false
            coVerify(exactly = 0) { repository.updateCategory(any(), any(), any(), any(), any(), any()) }
            cancelAndIgnoreRemainingEvents()
        }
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
