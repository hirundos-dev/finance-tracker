package com.example.marle.feature.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import app.cash.turbine.test
import com.example.marle.data.AppLocaleManager
import com.example.marle.data.BackupRestoreRepository
import com.example.marle.data.Bank
import com.example.marle.data.CashbackBackupData
import com.example.marle.data.CashbackBackupEntry
import com.example.marle.data.CashbackCategory
import com.example.marle.data.CashbackRepository
import com.example.marle.data.Category
import com.example.marle.data.CarRepository
import com.example.marle.data.CategoryRepository
import com.example.marle.data.Goal
import com.example.marle.data.GoalRepository
import com.example.marle.data.Merchant
import com.example.marle.data.MerchantRepository
import com.example.marle.data.RestoreReport
import com.example.marle.data.Task
import com.example.marle.data.TaskRepository
import com.example.marle.data.TaskStatus
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionRepository
import com.example.marle.data.TransactionType
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.data.VisualStore
import com.example.marle.core.common.Currency
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.LanguageMode
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.ThemeMode
import com.example.marle.core.common.UiEvent
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: TransactionRepository
    private lateinit var categoryRepository: CategoryRepository
    private lateinit var goalRepository: GoalRepository
    private lateinit var merchantRepository: MerchantRepository
    private lateinit var taskRepository: TaskRepository
    private lateinit var carRepository: CarRepository
    private lateinit var restoreRepository: BackupRestoreRepository
    private lateinit var context: Context
    private lateinit var contentResolver: ContentResolver
    private lateinit var eventHelper: EventHelper
    private lateinit var userPreferencesRepository: UserPreferencesRepository
    private lateinit var cashbackRepository: CashbackRepository
    private lateinit var appLocaleManager: AppLocaleManager
    private lateinit var visualStore: VisualStore
    private lateinit var viewModel: BackupViewModel

    private val includeImages = MutableStateFlow(false)
    private val visualsDir = File(System.getProperty("java.io.tmpdir"), "marle-visuals-test")
    private val cacheDir = File(System.getProperty("java.io.tmpdir"), "marle-backup-test")

    private val testCategory = Category(
        id = 1, name = "Еда", type = TransactionType.EXPENSE,
        keywords = "кафе", iconName = "Restaurant", colorIndex = 2
    )
    private val testTransaction = Transaction(
        id = 1, amountMinor = 50_000L, category = "Еда",
        type = TransactionType.EXPENSE, date = 1000L,
        note = "обед"
    )
    private val testGoal = Goal(
        id = 1, name = "Отпуск", keyword = "путешествие",
        targetAmountMinor = 10_000_000L
    )
    private val testTask = Task(
        id = 5, title = "Позвонить", status = TaskStatus.IN_PROGRESS,
        createdAtMillis = 1_000L, statusChangedAtMillis = 2_000L
    )
    private val cashbackBank = Bank(id = 1, name = "Мой банк", isCustom = true)
    private val cashbackCategory = CashbackCategory(
        id = 2, name = "Кофе", isCustom = true, iconName = "coffee", colorIndex = 3
    )
    private val cashbackEntry = CashbackBackupEntry(
        bankName = cashbackBank.name,
        categoryName = cashbackCategory.name,
        percent = 5.5,
        year = 2026,
        month = 11
    )
    private val nonEmptyCashback = CashbackBackupData(
        banks = listOf(cashbackBank),
        categories = listOf(cashbackCategory),
        entries = listOf(cashbackEntry)
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        categoryRepository = mockk(relaxed = true)
        goalRepository = mockk(relaxed = true)
        merchantRepository = mockk(relaxed = true)
        taskRepository = mockk(relaxed = true)
        carRepository = mockk(relaxed = true)
        restoreRepository = mockk(relaxed = true)
        context = mockk(relaxed = true)
        contentResolver = mockk(relaxed = true)

        every { context.contentResolver } returns contentResolver
        every { context.getString(any()) } returns "stub"
        every { context.getString(any(), any()) } returns "stub"
        every { context.getString(any(), any(), any()) } returns "stub"
        every { context.getString(any(), any(), any(), any()) } returns "stub"

        mockkObject(CSVHelper)
        mockkObject(BackupManager)
        mockkObject(XlsxHelper)

        eventHelper = EventHelper()
        userPreferencesRepository = mockk(relaxed = true)
        cashbackRepository = mockk(relaxed = true)
        appLocaleManager = mockk(relaxed = true)
        visualStore = mockk(relaxed = true)

        every { context.cacheDir } returns cacheDir.apply { mkdirs() }
        every { visualStore.directory } returns visualsDir
        every { userPreferencesRepository.backupIncludeImages } returns includeImages

        every { userPreferencesRepository.themeMode } returns flowOf(ThemeMode.SYSTEM)
        every { userPreferencesRepository.languageMode } returns flowOf(LanguageMode.SYSTEM)
        every { userPreferencesRepository.currency } returns flowOf(Currency.DEFAULT)
        every { userPreferencesRepository.privacyHideEnabled } returns flowOf(false)
        every { userPreferencesRepository.idleRemindersEnabled } returns flowOf(false)
        every { userPreferencesRepository.backupRemindersEnabled } returns flowOf(false)
        every { userPreferencesRepository.idleThresholdDays } returns flowOf(7)
        every { userPreferencesRepository.backupThresholdDays } returns flowOf(30)
        coEvery { cashbackRepository.getBackupSnapshot(any()) } returns CashbackBackupData()

        coEvery { restoreRepository.replaceAll(any(), any(), any(), any(), any(), any(), any(), any()) } returns
            RestoreReport(
                categoriesCount = 1,
                transactionsCount = 1,
                goalsCount = 1,
                duplicates = 0,
                cashbackCount = 0
            )
        viewModel = BackupViewModel(
            repository,
            categoryRepository,
            goalRepository,
            merchantRepository,
            taskRepository,
            carRepository,
            restoreRepository,
            context,
            eventHelper,
            userPreferencesRepository,
            cashbackRepository,
            appLocaleManager,
            visualStore
        )
    }

    @After
    fun tearDown() {
        unmockkObject(CSVHelper)
        unmockkObject(BackupManager)
        unmockkObject(XlsxHelper)
        Dispatchers.resetMain()
    }

    @Test
    fun `exportCSV sets isExportingCSV true then false`() = runTest {
        every { CSVHelper.exportToCSV(any(), any(), any(), any(), any(), any(), any()) } returns "backup.csv"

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
        every { CSVHelper.exportToCSV(any(), any(), any(), any(), any(), any(), any()) } returns "backup.csv"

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
        every { BackupManager.exportToJSON(any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns "backup.json"

        viewModel.isExportingJSON.test {
            awaitItem() shouldBe false
            viewModel.exportJSON()
            awaitItem() shouldBe true
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `importFile RESTORE delegates to atomic replace`() = runTest {
        val backupData = BackupData(
            categories = listOf(testCategory),
            transactions = listOf(testTransaction),
            goals = listOf(testGoal)
        )
        every { CSVHelper.importFromCSV(any()) } returns backupData
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        val uri = mockk<Uri>()
        viewModel.importFile(uri, ImportMode.RESTORE)

        awaitImportCompletion()

        coVerify {
            restoreRepository.replaceAll(
                categories = listOf(testCategory),
                transactions = listOf(testTransaction),
                goals = listOf(testGoal),
                cashback = any(),
                cashbackFrom = any(),
                merchants = any(),
                tasks = any()
            )
        }
        coVerify(exactly = 0) { repository.clearAll() }
        coVerify(exactly = 0) { categoryRepository.clearAll() }
        coVerify(exactly = 0) { goalRepository.clearAll() }
    }

    @Test
    fun `importFile IMPORT deduplicates`() = runTest {
        val backupData = BackupData(
            categories = listOf(testCategory),
            transactions = listOf(testTransaction),
            goals = listOf(testGoal)
        )
        every { CSVHelper.importFromCSV(any()) } returns backupData
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())
        coEvery { categoryRepository.getAllOnce() } returns listOf(testCategory)
        coEvery { goalRepository.getAllGoalsOnce() } returns listOf(testGoal)
        coEvery { repository.insertAllOrIgnore(any()) } returns listOf(-1L)

        val uri = mockk<Uri>()
        viewModel.importFile(uri, ImportMode.IMPORT)

        awaitImportCompletion()

        coVerify { repository.insertAllOrIgnore(listOf(testTransaction)) }
        coVerify(exactly = 0) { repository.addTransaction(any()) }
        coVerify(exactly = 0) { categoryRepository.addCategory(any()) }
        coVerify(exactly = 0) { goalRepository.addGoal(any()) }
    }

    @Test
    fun `importFile IMPORT inserts new goals`() = runTest {
        val backupData = BackupData(
            categories = emptyList(),
            transactions = emptyList(),
            goals = listOf(testGoal)
        )
        every { CSVHelper.importFromCSV(any()) } returns backupData
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())
        coEvery { categoryRepository.getAllOnce() } returns emptyList()
        coEvery { goalRepository.getAllGoalsOnce() } returns emptyList()

        val uri = mockk<Uri>()
        viewModel.importFile(uri, ImportMode.IMPORT)

        awaitImportCompletion()

        coVerify { goalRepository.addGoal(testGoal) }
    }

    @Test
    fun `import counts rows that failed to insert`() = runTest {
        val backupData = BackupData(
            categories = listOf(testCategory),
            transactions = emptyList(),
            goals = listOf(testGoal)
        )
        every { CSVHelper.importFromCSV(any()) } returns backupData
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())
        coEvery { categoryRepository.getAllOnce() } returns emptyList()
        coEvery { goalRepository.getAllGoalsOnce() } returns emptyList()
        coEvery { categoryRepository.addCategory(any()) } throws IllegalStateException("unique")
        coEvery { goalRepository.addGoal(any()) } throws IllegalStateException("unique")

        val uri = mockk<Uri>()
        viewModel.importFile(uri, ImportMode.IMPORT)

        awaitImportCompletion()

        // Раньше такие строки исчезали молча: счётчик должен дойти до пользователя.
        coVerify { categoryRepository.addCategory(any()) }
        coVerify { goalRepository.addGoal(any()) }
        verify { context.getString(R.string.settings_import_failed, 2) }
    }

    @Test
    fun `importFile RESTORE passes empty goals list through`() = runTest {
        val backupData = BackupData(
            categories = listOf(testCategory),
            transactions = listOf(testTransaction),
            goals = emptyList()
        )
        every { CSVHelper.importFromCSV(any()) } returns backupData
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        val uri = mockk<Uri>()
        viewModel.importFile(uri, ImportMode.RESTORE)

        awaitImportCompletion()

        // Очистка таблицы целей и пропуск вставок при пустом списке — забота
        // BackupRestoreRepositoryImpl (см. его тест); здесь проверяется, что
        // ViewModel передаёт пустой список как есть, а не подменяет его.
        coVerify {
            restoreRepository.replaceAll(
                categories = listOf(testCategory),
                transactions = listOf(testTransaction),
                goals = emptyList(),
                cashback = any(),
                cashbackFrom = any(),
                merchants = any(),
                tasks = any()
            )
        }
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
        coEvery { repository.getTransactionCount() } returns 1

        val uri = mockk<Uri>()
        viewModel.isImporting.test {
            awaitItem() shouldBe false
            viewModel.importFile(uri, ImportMode.RESTORE)
            awaitItem() shouldBe true
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
        viewModel.totalTransactions.value shouldBe 1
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

    @Test
    fun `importFile reports error when insert fails`() = runTest {
        every { BackupManager.importFromJSON(any()) } returns
            BackupData(transactions = listOf(testTransaction))
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("{}".toByteArray())
        coEvery { repository.insertAllOrIgnore(any()) } throws IllegalStateException("db failure")

        val uri = mockk<Uri>()
        viewModel.events.test {
            viewModel.importFile(uri, ImportMode.IMPORT)
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 0) { userPreferencesRepository.setLastBackupAtEpochDay(any()) }
    }

    @Test
    fun `importFile RESTORE with empty payload does not clear data`() = runTest {
        every { BackupManager.importFromJSON(any()) } returns BackupData()
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("{}".toByteArray())

        val uri = mockk<Uri>()
        viewModel.events.test {
            viewModel.importFile(uri, ImportMode.RESTORE)
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 0) { restoreRepository.replaceAll(any(), any(), any(), any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) { userPreferencesRepository.setLastBackupAtEpochDay(any()) }
    }

    @Test
    fun `importFile RESTORE reports error when atomic replace fails`() = runTest {
        every { BackupManager.importFromJSON(any()) } returns
            BackupData(transactions = listOf(testTransaction))
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("{}".toByteArray())
        coEvery { restoreRepository.replaceAll(any(), any(), any(), any(), any(), any(), any(), any()) } throws
            IllegalStateException("transaction rolled back")

        val uri = mockk<Uri>()
        viewModel.events.test {
            viewModel.importFile(uri, ImportMode.RESTORE)
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 0) { userPreferencesRepository.setLastBackupAtEpochDay(any()) }
    }

    @Test
    fun `exportCSV success records last backup date`() = runTest {
        every { CSVHelper.exportToCSV(any(), any(), any(), any(), any(), any(), any()) } returns "backup.csv"

        viewModel.isExportingCSV.test {
            awaitItem() shouldBe false
            viewModel.exportCSV()
            awaitItem() shouldBe true
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }

        coVerify { userPreferencesRepository.setLastBackupAtEpochDay(any()) }
    }

    @Test
    fun `exportCSV failure does not record last backup date`() = runTest {
        every { CSVHelper.exportToCSV(any(), any(), any(), any(), any(), any(), any()) } returns null

        viewModel.isExportingCSV.test {
            awaitItem() shouldBe false
            viewModel.exportCSV()
            awaitItem() shouldBe true
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 0) { userPreferencesRepository.setLastBackupAtEpochDay(any()) }
    }

    @Test
    fun `exportJSON success records last backup date`() = runTest {
        every { BackupManager.exportToJSON(any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns "backup.json"

        viewModel.isExportingJSON.test {
            awaitItem() shouldBe false
            viewModel.exportJSON()
            awaitItem() shouldBe true
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }

        coVerify { userPreferencesRepository.setLastBackupAtEpochDay(any()) }
    }

    @Test
    fun `importFile success records last backup date`() = runTest {
        val backupData = BackupData(
            categories = listOf(testCategory),
            transactions = listOf(testTransaction),
            goals = listOf(testGoal)
        )
        every { CSVHelper.importFromCSV(any()) } returns backupData
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        val uri = mockk<Uri>()
        viewModel.importFile(uri, ImportMode.RESTORE)

        awaitImportCompletion()

        coVerify { userPreferencesRepository.setLastBackupAtEpochDay(any()) }
    }

    @Test
    fun `exportXLSX sets isExportingXLSX true then false`() = runTest {
        every { XlsxHelper.exportToXlsx(any(), any(), any(), any(), any(), any(), any()) } returns "backup.xlsx"

        viewModel.isExportingXLSX.test {
            awaitItem() shouldBe false
            viewModel.exportXLSX()
            awaitItem() shouldBe true
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `importFile detects xlsx by PK magic`() = runTest {
        every { BackupManager.readZip(any()) } returns null
        every { XlsxHelper.importFromXlsx(any()) } returns
            BackupData(transactions = listOf(testTransaction))
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream(byteArrayOf(0x50, 0x4B, 0x03, 0x04))

        val uri = mockk<Uri>()
        viewModel.importFile(uri, ImportMode.RESTORE)

        awaitImportCompletion()

        coVerify {
            restoreRepository.replaceAll(
                categories = emptyList(),
                transactions = listOf(testTransaction),
                goals = emptyList(),
                cashback = any(),
                cashbackFrom = any(),
                merchants = any(),
                tasks = any()
            )
        }
        coVerify(exactly = 0) { CSVHelper.importFromCSV(any()) }
        coVerify(exactly = 0) { BackupManager.importFromJSON(any()) }
    }

    @Test
    fun `exportJSON with images writes zip backup`() = runTest {
        includeImages.value = true
        every { BackupManager.buildJSON(any(), any(), any(), any(), any(), any(), any(), any()) } returns "{}"
        every { BackupManager.exportToZip(any(), any(), any()) } returns "backup.zip"

        viewModel.isExportingJSON.test {
            awaitItem() shouldBe false
            viewModel.exportJSON()
            awaitItem() shouldBe true
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }

        verify { BackupManager.exportToZip(context, "{}", visualsDir) }
        verify(exactly = 0) {
            BackupManager.exportToJSON(any(), any(), any(), any(), any(), any(), any(), any(), any())
        }
    }

    @Test
    fun `setBackupIncludeImages delegates to repository`() = runTest {
        viewModel.setBackupIncludeImages(false)

        coVerify { userPreferencesRepository.setBackupIncludeImages(false) }
    }

    @Test
    fun `import zip restores visuals and data`() = runTest {
        val visualName = "11111111-2222-3333-4444-555555555555.jpg"
        val visuals = mapOf(visualName to byteArrayOf(1, 2, 3))
        every { BackupManager.readZip(any()) } returns ZipBackup("{}", visuals)
        every { BackupManager.importFromJSON(any()) } returns
            BackupData(transactions = listOf(testTransaction))
        every { BackupManager.writeVisuals(any(), any()) } returns 1
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream(byteArrayOf(0x50, 0x4B, 0x03, 0x04))

        viewModel.importFile(mockk<Uri>(), ImportMode.RESTORE)
        awaitImportCompletion()

        verify { BackupManager.writeVisuals(visuals, visualsDir) }
        coVerify {
            restoreRepository.replaceAll(
                categories = emptyList(),
                transactions = listOf(testTransaction),
                goals = emptyList(),
                cashback = any(),
                cashbackFrom = any(),
                merchants = any(),
                tasks = any()
            )
        }
        coVerify(exactly = 0) { XlsxHelper.importFromXlsx(any()) }
    }

    // ===== Кешбэк и настройки =====


    @Test
    fun `exportJSON passes cashback snapshot and settings`() = runTest {
        val snapshot = nonEmptyCashback
        coEvery { cashbackRepository.getBackupSnapshot(any()) } returns snapshot
        every { userPreferencesRepository.themeMode } returns flowOf(ThemeMode.DARK)
        every { userPreferencesRepository.languageMode } returns flowOf(LanguageMode.EN)
        every { userPreferencesRepository.currency } returns flowOf(Currency.USD)
        every { userPreferencesRepository.privacyHideEnabled } returns flowOf(true)
        every { userPreferencesRepository.idleRemindersEnabled } returns flowOf(false)
        every { userPreferencesRepository.backupRemindersEnabled } returns flowOf(true)
        every { userPreferencesRepository.idleThresholdDays } returns flowOf(5)
        every { userPreferencesRepository.backupThresholdDays } returns flowOf(21)
        every { BackupManager.exportToJSON(any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns "backup.json"

        viewModel.isExportingJSON.test {
            awaitItem() shouldBe false
            viewModel.exportJSON()
            awaitItem() shouldBe true
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }

        val expectedSettings = BackupSettings(
            themeMode = ThemeMode.DARK,
            languageMode = LanguageMode.EN,
            currency = Currency.USD,
            privacyHideEnabled = true,
            idleRemindersEnabled = false,
            backupRemindersEnabled = true,
            idleThresholdDays = 5,
            backupThresholdDays = 21
        )
        verify {
            BackupManager.exportToJSON(
                context = context,
                categories = any(),
                transactions = any(),
                goals = any(),
                cashback = snapshot,
                settings = expectedSettings,
                merchants = any(),
                tasks = any(),
                car = any()
            )
        }
    }

    @Test
    fun `restore applies settings`() = runTest {
        val settings = BackupSettings(
            themeMode = ThemeMode.DARK,
            languageMode = LanguageMode.EN,
            currency = Currency.USD,
            privacyHideEnabled = true,
            idleRemindersEnabled = false,
            backupRemindersEnabled = true,
            idleThresholdDays = 5,
            backupThresholdDays = 21
        )
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            categories = listOf(testCategory),
            transactions = listOf(testTransaction),
            goals = listOf(testGoal),
            settings = settings
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        viewModel.importFile(mockk<Uri>(), ImportMode.RESTORE)
        awaitImportCompletion()

        coVerify { userPreferencesRepository.setThemeMode(ThemeMode.DARK) }
        coVerify { userPreferencesRepository.setCurrency(Currency.USD) }
        coVerify { userPreferencesRepository.setPrivacyHideEnabled(true) }
        coVerify { userPreferencesRepository.setIdleRemindersEnabled(false) }
        coVerify { userPreferencesRepository.setBackupRemindersEnabled(true) }
        coVerify { userPreferencesRepository.setIdleThresholdDays(5) }
        coVerify { userPreferencesRepository.setBackupThresholdDays(21) }
        coVerify { appLocaleManager.setLanguageMode(LanguageMode.EN) }
        // Язык пишет только AppLocaleManager — ещё раз в DataStore не пишем.
        coVerify(exactly = 0) { userPreferencesRepository.setLanguageMode(any()) }
    }

    @Test
    fun `import does not apply settings`() = runTest {
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            categories = listOf(testCategory),
            transactions = listOf(testTransaction),
            goals = listOf(testGoal),
            settings = BackupSettings(
                themeMode = ThemeMode.DARK,
                languageMode = LanguageMode.EN,
                currency = Currency.USD
            )
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        viewModel.importFile(mockk<Uri>(), ImportMode.IMPORT)
        awaitImportCompletion()

        coVerify(exactly = 0) { userPreferencesRepository.setThemeMode(any()) }
        coVerify(exactly = 0) { userPreferencesRepository.setCurrency(any()) }
        coVerify(exactly = 0) { appLocaleManager.setLanguageMode(any()) }
    }

    @Test
    fun `import calls importCashback`() = runTest {
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            transactions = listOf(testTransaction),
            cashback = nonEmptyCashback
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())
        coEvery { restoreRepository.importCashback(any(), any()) } returns 1

        viewModel.importFile(mockk<Uri>(), ImportMode.IMPORT)
        awaitImportCompletion()

        coVerify { restoreRepository.importCashback(nonEmptyCashback, any()) }
    }

    @Test
    fun `restore with only cashback is allowed`() = runTest {
        every { CSVHelper.importFromCSV(any()) } returns BackupData(cashback = nonEmptyCashback)
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        viewModel.importFile(mockk<Uri>(), ImportMode.RESTORE)
        awaitImportCompletion()

        coVerify {
            restoreRepository.replaceAll(
                categories = emptyList(),
                transactions = emptyList(),
                goals = emptyList(),
                cashback = nonEmptyCashback,
                cashbackFrom = any(),
                merchants = any(),
                tasks = any()
            )
        }
    }

    @Test
    fun `cashback count sends a separate snackbar`() = runTest {
        coEvery { restoreRepository.replaceAll(any(), any(), any(), any(), any(), any(), any(), any()) } returns
            RestoreReport(
                categoriesCount = 1,
                transactionsCount = 1,
                goalsCount = 1,
                duplicates = 0,
                cashbackCount = 2
            )
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            categories = listOf(testCategory),
            transactions = listOf(testTransaction),
            goals = listOf(testGoal),
            cashback = nonEmptyCashback
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        viewModel.events.test {
            viewModel.importFile(mockk<Uri>(), ImportMode.RESTORE)
            val mainEvent = awaitItem()
            mainEvent.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            mainEvent.type shouldBe SnackbarType.SUCCESS

            val cashbackEvent = awaitItem()
            cashbackEvent.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            cashbackEvent.type shouldBe SnackbarType.SUCCESS

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `restore old file without cashback passes null block`() = runTest {
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            categories = listOf(testCategory),
            transactions = listOf(testTransaction)
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        viewModel.importFile(mockk<Uri>(), ImportMode.RESTORE)
        awaitImportCompletion()

        // null — «в файле не было кешбэка»: репозиторий не должен удалять
        // текущие и будущие записи.
        coVerify {
            restoreRepository.replaceAll(
                categories = listOf(testCategory),
                transactions = listOf(testTransaction),
                goals = emptyList(),
                cashback = null,
                cashbackFrom = any(),
                merchants = any(),
                tasks = any()
            )
        }
    }

    @Test
    fun `restore applies only settings present in the file`() = runTest {
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            categories = listOf(testCategory),
            transactions = listOf(testTransaction),
            settings = BackupSettings(themeMode = ThemeMode.DARK)
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        viewModel.importFile(mockk<Uri>(), ImportMode.RESTORE)
        awaitImportCompletion()

        coVerify { userPreferencesRepository.setThemeMode(ThemeMode.DARK) }
        coVerify(exactly = 0) { userPreferencesRepository.setCurrency(any()) }
        coVerify(exactly = 0) { appLocaleManager.setLanguageMode(any()) }
        coVerify(exactly = 0) { userPreferencesRepository.setPrivacyHideEnabled(any()) }
        coVerify(exactly = 0) { userPreferencesRepository.setIdleThresholdDays(any()) }
    }

    // ===== Мерчанты =====

    @Test
    fun `stale_merchant_image_path_is_cleared`() = runTest {
        val merchant = Merchant(
            name = "ТестМаг",
            keywords = "тест",
            iconName = "Storefront",
            colorIndex = 3,
            imagePath = "11111111-2222-3333-4444-555555555555.jpg",
            isCustom = true
        )
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            categories = listOf(testCategory),
            merchants = listOf(merchant),
            hasMerchants = true
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())
        val emptyVisualsDir = File(visualsDir, "stale-path-${System.nanoTime()}").apply { mkdirs() }
        every { visualStore.directory } returns emptyVisualsDir

        viewModel.importFile(mockk<Uri>(), ImportMode.RESTORE)
        awaitImportCompletion()

        coVerify {
            restoreRepository.replaceAll(
                categories = listOf(testCategory),
                transactions = emptyList(),
                goals = emptyList(),
                cashback = null,
                cashbackFrom = any(),
                merchants = listOf(merchant.copy(imagePath = "")),
                tasks = isNull()
            )
        }
    }

    @Test
    fun `restore_without_merchants_section_passes_null`() = runTest {
        // То, что парсер возвращает для CSV без секции #MERCHANTS:
        // hasMerchants = false и пустой merchants — оба значения по умолчанию.
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            categories = listOf(testCategory),
            transactions = listOf(testTransaction)
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        viewModel.importFile(mockk<Uri>(), ImportMode.RESTORE)
        awaitImportCompletion()

        // null — это «пересеять предустановки»; подмена на emptyList() удалила бы всех мерчантов.
        coVerify {
            restoreRepository.replaceAll(
                categories = listOf(testCategory),
                transactions = listOf(testTransaction),
                goals = emptyList(),
                cashback = null,
                cashbackFrom = any(),
                merchants = isNull(),
                tasks = isNull()
            )
        }
    }

    @Test
    fun `restore_with_empty_merchants_section_passes_empty_list`() = runTest {
        // Секция #MERCHANTS есть, но строк в ней нет: hasMerchants = true, список пуст.
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            categories = listOf(testCategory),
            merchants = emptyList(),
            hasMerchants = true
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        viewModel.importFile(mockk<Uri>(), ImportMode.RESTORE)
        awaitImportCompletion()

        // Пустой список не должен превращаться в null — это другая семантика replaceAll.
        coVerify {
            restoreRepository.replaceAll(
                categories = listOf(testCategory),
                transactions = emptyList(),
                goals = emptyList(),
                cashback = null,
                cashbackFrom = any(),
                merchants = emptyList(),
                tasks = isNull()
            )
        }
    }

    @Test
    fun `import_skips_existing_merchant_names`() = runTest {
        val existing = Merchant(name = "Уже есть", keywords = "старое")
        val fresh = Merchant(name = "Новый", keywords = "новое")
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            transactions = listOf(testTransaction),
            merchants = listOf(existing, fresh),
            hasMerchants = true
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())
        coEvery { repository.insertAllOrIgnore(any()) } returns listOf(1L)
        coEvery { merchantRepository.findByName(existing.name) } returns existing
        coEvery { merchantRepository.findByName(fresh.name) } returns null

        viewModel.importFile(mockk<Uri>(), ImportMode.IMPORT)
        awaitImportCompletion()

        coVerify(exactly = 1) { merchantRepository.addIgnore(fresh.copy(id = 0)) }
        coVerify(exactly = 0) { merchantRepository.addIgnore(existing) }
        verify { context.getString(R.string.settings_import_merchants_skipped, 1) }
    }

    @Test
    fun `import does not count merchant ignored by repository`() = runTest {
        val merchant = Merchant(name = "Дубль", keywords = "дубль")
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            transactions = listOf(testTransaction),
            merchants = listOf(merchant),
            hasMerchants = true
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())
        coEvery { repository.insertAllOrIgnore(any()) } returns listOf(1L)
        coEvery { merchantRepository.findByName(merchant.name) } returns null
        coEvery { merchantRepository.addIgnore(any()) } returns -1L

        viewModel.importFile(mockk<Uri>(), ImportMode.IMPORT)
        awaitImportCompletion()

        coVerify(exactly = 1) { merchantRepository.addIgnore(merchant.copy(id = 0)) }
        verify(exactly = 0) { context.getString(R.string.settings_import_merchants, any()) }
    }

    // ===== Задачи =====

    @Test
    fun `restore passes tasks from backup`() = runTest {
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            categories = listOf(testCategory),
            tasks = listOf(testTask),
            hasTasks = true
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        viewModel.importFile(mockk<Uri>(), ImportMode.RESTORE)
        awaitImportCompletion()

        coVerify {
            restoreRepository.replaceAll(
                categories = listOf(testCategory),
                transactions = emptyList(),
                goals = emptyList(),
                cashback = any(),
                cashbackFrom = any(),
                merchants = any(),
                tasks = listOf(testTask)
            )
        }
    }

    @Test
    fun `restore with only tasks is allowed`() = runTest {
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            tasks = listOf(testTask),
            hasTasks = true
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        viewModel.importFile(mockk<Uri>(), ImportMode.RESTORE)
        awaitImportCompletion()

        coVerify {
            restoreRepository.replaceAll(
                categories = emptyList(),
                transactions = emptyList(),
                goals = emptyList(),
                cashback = any(),
                cashbackFrom = any(),
                merchants = any(),
                tasks = listOf(testTask)
            )
        }
    }

    @Test
    fun `import inserts new tasks and skips existing`() = runTest {
        val existing = testTask.copy(id = 1)
        val fresh = testTask.copy(id = 2, title = "Новая", createdAtMillis = 3_000L)
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            tasks = listOf(existing, fresh),
            hasTasks = true
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())
        coEvery { taskRepository.getAllOnce() } returns listOf(existing)
        coEvery { taskRepository.insert(any()) } returns 10L

        viewModel.importFile(mockk<Uri>(), ImportMode.IMPORT)
        awaitImportCompletion()

        coVerify(exactly = 1) { taskRepository.insert(fresh.copy(id = 0)) }
        coVerify(exactly = 0) { taskRepository.insert(existing.copy(id = 0)) }
    }

    // Регрессия: подписка на isImporting идёт уже после завершения импорта —
    // StateFlow отдаёт конечное false, ждать второго эмита нечего.
    @Test
    fun `awaitImportCompletion не зависает, если импорт уже завершён`() = runTest {
        every { CSVHelper.importFromCSV(any()) } returns BackupData(
            categories = listOf(testCategory), transactions = listOf(testTransaction)
        )
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        viewModel.importFile(mockk<Uri>(), ImportMode.RESTORE)
        awaitImportCompletion()
        awaitImportCompletion()

        coVerify { restoreRepository.replaceAll(any(), any(), any(), any(), any(), any(), any(), any()) }
    }

    /**
     * Ждёт завершения импорта. Подписка идёт уже после `importFile`, поэтому StateFlow может
     * отдать сразу конечное `false`: импорт успевает закончиться раньше (на быстрых моках это
     * гонка, из-за неё тест падал по таймауту). В этом случае ждать нечего.
     */
    private suspend fun awaitImportCompletion() {
        viewModel.isImporting.test {
            if (awaitItem()) awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }
}
