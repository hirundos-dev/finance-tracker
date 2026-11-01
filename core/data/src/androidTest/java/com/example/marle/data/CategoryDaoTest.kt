package com.example.marle.data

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
class CategoryDaoTest {

    private lateinit var db: FinanceDatabase
    private lateinit var dao: CategoryDao

    @Before
    fun createDb() {
        db = TestDatabase.create()
        dao = db.categoryDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    private fun cat(
        name: String = "Тест",
        type: TransactionType = TransactionType.EXPENSE,
        keywords: String = "",
        iconName: String = "",
        colorIndex: Int = 0,
        isDefault: Boolean = false
    ) = Category(name = name, type = type, keywords = keywords, iconName = iconName, colorIndex = colorIndex, isDefault = isDefault)

    @Test
    fun insert_and_getAll() = runTest {
        dao.insert(cat(name = "Еда"))
        dao.insert(cat(name = "Транспорт"))
        val all = dao.getAllOnce()
        all shouldHaveSize 2
    }

    @Test
    fun getByType_filters() = runTest {
        dao.insert(cat(name = "Еда", type = TransactionType.EXPENSE))
        dao.insert(cat(name = "Зарплата", type = TransactionType.INCOME))
        dao.getByType(TransactionType.EXPENSE).test {
            awaitItem() shouldHaveSize 1
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun update_changes_fields() = runTest {
        dao.insert(cat(name = "Старое"))
        val original = dao.getAllOnce()[0]
        dao.update(original.copy(name = "Новое"))
        val updated = dao.getCategoryById(original.id)
        updated.shouldNotBeNull()
        updated.name shouldBe "Новое"
    }

    @Test
    fun delete_removes() = runTest {
        dao.insert(cat(name = "Удаляемая"))
        val item = dao.getAllOnce()[0]
        dao.delete(item)
        dao.getAllOnce() shouldHaveSize 0
    }

    @Test
    fun getCategoryById_returns_null_for_unknown() = runTest {
        dao.getCategoryById(999).shouldBeNull()
    }

    @Test
    fun getAllOnce_orders_by_name() = runTest {
        dao.insert(cat(name = "Я"))
        dao.insert(cat(name = "А"))
        dao.insert(cat(name = "М"))
        val all = dao.getAllOnce()
        all[0].name shouldBe "А"
        all[1].name shouldBe "М"
        all[2].name shouldBe "Я"
    }

    @Test
    fun deleteAll_clears_table() = runTest {
        // имена различаются: categories.name — уникальный индекс
        dao.insert(cat(name = "Первая"))
        dao.insert(cat(name = "Вторая"))
        dao.deleteAll()
        dao.getAllOnce() shouldHaveSize 0
    }

    @Test
    fun insert_preserves_isDefault() = runTest {
        dao.insert(cat(name = "Доход", isDefault = true))
        val result = dao.getAllOnce()
        result[0].isDefault shouldBe true
    }
}
