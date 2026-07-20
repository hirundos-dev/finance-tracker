package com.example.financetrackercompose.viewmodels

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import app.cash.turbine.test
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.CategoryRepository
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionRepository
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.utils.BackupData
import com.example.financetrackercompose.utils.BackupManager
import com.example.financetrackercompose.utils.CSVHelper
import com.example.financetrackercompose.utils.SnackbarType
import com.example.financetrackercompose.utils.UiEvent
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream

@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: TransactionRepository
    private lateinit var categoryRepository: CategoryRepository
    private lateinit var context: Context
    private lateinit var contentResolver: ContentResolver
    private lateinit var viewModel: BackupViewModel

    private val testCategory = Category(
        id = 1, name = "Еда", type = TransactionType.EXPENSE,
        keywords = "кафе", iconName = "Restaurant", colorIndex = 2
    )
    private val testTransaction = Transaction(
        id = 1, amount = 500.0, category = "Еда",
        type = TransactionType.EXPENSE, date = 1000L,
        note = "обед"
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        categoryRepository = mockk(relaxed = true)
        context = mockk(relaxed = true)
        contentResolver = mockk(relaxed = true)

        every { context.contentResolver } returns contentResolver
        every { context.getString(any()) } returns "stub"
        every { context.getString(any(), any()) } returns "stub"
        every { context.getString(any(), any(), any()) } returns "stub"

        mockkObject(CSVHelper)
        mockkObject(BackupManager)

        viewModel = BackupViewModel(repository, categoryRepository, context)
    }

    @After
    fun tearDown() {
        unmockkObject(CSVHelper)
        unmockkObject(BackupManager)
        Dispatchers.resetMain()
    }

    @Test
    fun `exportCSV sets isExportingCSV true then false`() = runTest {
        every { CSVHelper.exportToCSV(any(), any(), any()) } returns "backup.csv"

        viewModel.isExportingCSV.test {
            awaitItem() shouldBe false
            viewModel.exportCSV()
            awaitItem() shouldBe true
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `exportCSV sends success snackbar`() = runTest {
        every { CSVHelper.exportToCSV(any(), any(), any()) } returns "backup.csv"

        viewModel.events.test {
            viewModel.exportCSV()
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.SUCCESS
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `exportJSON sets isExportingJSON true then false`() = runTest {
        every { BackupManager.exportToJSON(any(), any(), any()) } returns "backup.json"

        viewModel.isExportingJSON.test {
            awaitItem() shouldBe false
            viewModel.exportJSON()
            awaitItem() shouldBe true
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `importFile RESTORE clears and inserts`() = runTest {
        val backupData = BackupData(
            categories = listOf(testCategory),
            transactions = listOf(testTransaction)
        )
        every { CSVHelper.importFromCSV(any()) } returns backupData
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        val uri = mockk<Uri>()
        viewModel.importFile(uri, ImportMode.RESTORE)

        coVerify { repository.clearAll() }
        coVerify { categoryRepository.clearAll() }
        coVerify { categoryRepository.addCategory(testCategory) }
        coVerify { repository.addTransaction(testTransaction) }
    }

    @Test
    fun `importFile IMPORT deduplicates`() = runTest {
        val backupData = BackupData(
            categories = listOf(testCategory),
            transactions = listOf(testTransaction)
        )
        every { CSVHelper.importFromCSV(any()) } returns backupData
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())
        coEvery { categoryRepository.getAllOnce() } returns listOf(testCategory)
        coEvery { repository.countByUnique(any(), any(), any(), any()) } returns 1

        val uri = mockk<Uri>()
        viewModel.importFile(uri, ImportMode.IMPORT)

        coVerify(exactly = 0) { repository.addTransaction(any()) }
        coVerify(exactly = 0) { categoryRepository.addCategory(any()) }
    }

    @Test
    fun `importFile updates totalTransactions`() = runTest {
        val backupData = BackupData(
            categories = emptyList(),
            transactions = listOf(testTransaction)
        )
        every { CSVHelper.importFromCSV(any()) } returns backupData
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())
        coEvery { repository.getAllTransactionsOnce() } returns listOf(testTransaction)

        val uri = mockk<Uri>()
        viewModel.importFile(uri, ImportMode.RESTORE)

        viewModel.totalTransactions.test {
            awaitItem() shouldBe 1
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `importFile file too large sends error`() = runTest {
        val largeData = ByteArray(10 * 1024 * 1024 + 2) { 'a'.code.toByte() }
        every { contentResolver.openInputStream(any()) } returns ByteArrayInputStream(largeData)

        val uri = mockk<Uri>()
        viewModel.events.test {
            viewModel.importFile(uri, ImportMode.RESTORE)
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `importFile invalid format sends error`() = runTest {
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("invalid data".toByteArray())
        every { BackupManager.importFromJSON(any()) } throws
            IllegalArgumentException("Unsupported format")

        val uri = mockk<Uri>()
        viewModel.events.test {
            viewModel.importFile(uri, ImportMode.RESTORE)
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }
}
