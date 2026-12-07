package com.example.marle.core.presentation

import android.content.Context
import android.net.Uri
import app.cash.turbine.test
import com.example.marle.core.presentation.R
import com.example.marle.data.Category
import com.example.marle.data.CategoryRepository
import com.example.marle.data.TransactionRepository
import com.example.marle.data.TransactionType
import com.example.marle.data.VisualStore
import io.kotest.matchers.shouldBe
import io.kotest.matchers.collections.shouldHaveSize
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
class CategoriesViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var categoryRepository: CategoryRepository
    private lateinit var transactionRepository: TransactionRepository
    private lateinit var context: Context
    private lateinit var eventHelper: EventHelper
    private lateinit var visualStore: VisualStore
    private lateinit var viewModel: CategoriesViewModel

    private val expenseCategory = Category(
        id = 1, name = "Еда", type = TransactionType.EXPENSE,
        keywords = "кафе", iconName = "Restaurant", colorIndex = 2
    )
    private val incomeCategory = Category(
        id = 2, name = "Зарплата", type = TransactionType.INCOME,
        keywords = "зп", iconName = "TrendingUp", colorIndex = 0
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        categoryRepository = mockk(relaxed = true)
        transactionRepository = mockk(relaxed = true)
        context = mockk(relaxed = true)
        every { context.getString(any()) } returns "stub"
        every { context.getString(any(), any()) } returns "stub"
        every { categoryRepository.onError } returns MutableSharedFlow<Unit>()
        every { categoryRepository.getExpenseCategories() } returns flowOf(listOf(expenseCategory))
        every { categoryRepository.getIncomeCategories() } returns flowOf(listOf(incomeCategory))
        eventHelper = EventHelper()
        visualStore = mockk(relaxed = true)
        coEvery { visualStore.save(any()) } returns "visuals/photo.jpg"
        viewModel = CategoriesViewModel(
            categoryRepository,
            transactionRepository,
            context,
            eventHelper,
            visualStore
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `expenseCategories emits from repository`() = runTest {
        viewModel.expenseCategories.test {
            val items = awaitItem()!!
            items shouldHaveSize 1
            items[0].name shouldBe "Еда"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `incomeCategories emits from repository`() = runTest {
        viewModel.incomeCategories.test {
            val items = awaitItem()!!
            items shouldHaveSize 1
            items[0].name shouldBe "Зарплата"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addCategory calls repository with constructed category`() = runTest {
        viewModel.addCategory(
            name = "Транспорт",
            type = TransactionType.EXPENSE,
            keywords = "метро, автобус",
            iconName = "DirectionsBus",
            colorIndex = 3
        )
        coVerify {
            categoryRepository.addCategory(match {
                it.name == "Транспорт" &&
                        it.type == TransactionType.EXPENSE &&
                        it.keywords == "метро, автобус" &&
                        it.iconName == "DirectionsBus" &&
                        it.colorIndex == 3 &&
                        it.isDefault == false
            })
        }
    }

    @Test
    fun `addCategory normalizes keywords`() = runTest {
        viewModel.addCategory(
            name = "Транспорт",
            type = TransactionType.EXPENSE,
            keywords = "  Метро , Автобус , , Метро  "
        )
        coVerify {
            categoryRepository.addCategory(match {
                it.keywords == "метро, автобус"
            })
        }
    }

    @Test
    fun `updateCategory calls transactionRepository and categoryRepository`() = runTest {
        val updated = expenseCategory.copy(name = "Еда и кафе")
        viewModel.updateCategory(updated, oldName = "Еда")
        coVerify { transactionRepository.updateTransactionCategory("Еда", "Еда и кафе") }
        coVerify {
            categoryRepository.updateCategory(match {
                it.name == "Еда и кафе" &&
                        it.keywords == "кафе"
            })
        }
    }

    @Test
    fun `deleteCategory calls repository for non-default category`() = runTest {
        viewModel.deleteCategory(expenseCategory)
        coVerify { transactionRepository.clearTransactionCategory("Еда") }
        coVerify { categoryRepository.deleteCategory(expenseCategory) }
    }

    @Test
    fun `deleteCategory does not delete default category`() = runTest {
        val defaultCategory = expenseCategory.copy(isDefault = true)
        viewModel.deleteCategory(defaultCategory)
        coVerify(exactly = 0) { categoryRepository.deleteCategory(any()) }
        coVerify(exactly = 0) { transactionRepository.clearTransactionCategory(any()) }
    }

    @Test
    fun `getCategoryById delegates to repository`() = runTest {
        coEvery { categoryRepository.getCategoryById(1L) } returns expenseCategory
        val result = viewModel.getCategoryById(1L)
        result shouldBe expenseCategory
    }

    @Test
    fun `addCategory stores picked photo path`() = runTest {
        val uri = mockk<Uri>()
        viewModel.addCategory(
            name = "Еда",
            type = TransactionType.EXPENSE,
            imageUri = uri
        )
        coVerify { visualStore.save(uri) }
        coVerify {
            categoryRepository.addCategory(match { it.imagePath == "visuals/photo.jpg" })
        }
    }

    @Test
    fun `updateCategory removes old photo when icon chosen`() = runTest {
        coEvery { categoryRepository.getCategoryById(1L) } returns
            expenseCategory.copy(imagePath = "visuals/old.jpg")
        viewModel.updateCategory(
            expenseCategory.copy(iconName = "Restaurant", imagePath = ""),
            oldName = "Еда"
        )
        coVerify { visualStore.delete("visuals/old.jpg") }
        coVerify {
            categoryRepository.updateCategory(match { it.imagePath.isEmpty() })
        }
    }

    @Test
    fun `deleteCategory removes photo file`() = runTest {
        val withPhoto = expenseCategory.copy(imagePath = "visuals/old.jpg")
        viewModel.deleteCategory(withPhoto)
        coVerify { visualStore.delete("visuals/old.jpg") }
    }
}
