package com.example.marle.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.nulls.shouldNotBeNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CashbackDaoTest {

    private lateinit var db: FinanceDatabase
    private lateinit var dao: CashbackDao

    @Before
    fun createDb() {
        db = TestDatabase.create()
        dao = db.cashbackDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    private suspend fun bank(name: String = "ВТБ", isCustom: Boolean = false): Long =
        dao.insertBank(Bank(name = name, colorIndex = 0, logoKey = "", isCustom = isCustom))

    private suspend fun category(name: String = "Продукты", isCustom: Boolean = false): Long =
        dao.insertCategory(CashbackCategory(name = name, isCustom = isCustom))

    private fun entry(
        bankId: Long,
        categoryId: Long,
        percent: Double,
        year: Int = 2026,
        month: Int = 9
    ) = CashbackEntry(bankId = bankId, categoryId = categoryId, percent = percent, year = year, month = month)

    @Test
    fun observeEntries_joins_bank_and_category() = runTest {
        val bankId = bank("ВТБ")
        val categoryId = category("Продукты")
        dao.upsertEntry(entry(bankId, categoryId, 5.0))
        dao.observeEntries(2026, 9).test {
            val rows = awaitItem()
            rows shouldHaveSize 1
            rows[0].bank.name shouldBe "ВТБ"
            rows[0].category.name shouldBe "Продукты"
            rows[0].percent shouldBe 5.0
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeEntries_filters_by_year_and_month() = runTest {
        val bankId = bank()
        val categoryId = category()
        dao.upsertEntry(entry(bankId, categoryId, 5.0, year = 2026, month = 9))
        dao.upsertEntry(entry(bankId, categoryId, 7.0, year = 2026, month = 10))
        dao.observeEntries(2026, 10).test {
            val rows = awaitItem()
            rows shouldHaveSize 1
            rows[0].percent shouldBe 7.0
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun upsertEntry_keeps_a_single_row_for_the_same_bank_category_month() = runTest {
        val bankId = bank()
        val categoryId = category()
        dao.upsertEntry(entry(bankId, categoryId, 5.0))
        dao.upsertEntry(entry(bankId, categoryId, 7.0))
        dao.observeEntries(2026, 9).test {
            val rows = awaitItem()
            rows shouldHaveSize 1
            rows[0].percent shouldBe 7.0
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun replaceBankMonth_removes_entries_that_are_not_in_the_new_list() = runTest {
        val bankId = bank()
        val groceries = category("Продукты")
        val beauty = category("Красота")
        dao.upsertEntry(entry(bankId, groceries, 5.0))
        dao.upsertEntry(entry(bankId, beauty, 3.0))
        dao.replaceBankMonth(bankId, 2026, 9, listOf(entry(bankId, beauty, 3.0)))
        dao.observeEntries(2026, 9).test {
            val rows = awaitItem()
            rows shouldHaveSize 1
            rows[0].category.name shouldBe "Красота"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun replaceBankMonth_writes_every_entry_of_the_list() = runTest {
        val bankId = bank()
        val groceries = category("Продукты")
        val beauty = category("Красота")
        dao.replaceBankMonth(bankId, 2026, 9, listOf(entry(bankId, groceries, 5.0), entry(bankId, beauty, 3.0)))
        dao.observeEntries(2026, 9).test {
            awaitItem() shouldHaveSize 2
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deleteBank_cascades_to_entries() = runTest {
        val bankId = bank()
        val categoryId = category()
        dao.upsertEntry(entry(bankId, categoryId, 5.0))
        dao.deleteBank(bankId)
        dao.observeEntries(2026, 9).test {
            awaitItem() shouldHaveSize 0
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deleteCategory_cascades_to_entries() = runTest {
        val bankId = bank()
        val categoryId = category()
        dao.upsertEntry(entry(bankId, categoryId, 5.0))
        dao.deleteCategory(categoryId)
        dao.observeEntries(2026, 9).test {
            awaitItem() shouldHaveSize 0
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun insertBank_ignores_a_duplicate_name() = runTest {
        val first = bank("ВТБ")
        val second = bank("ВТБ")
        second shouldBe -1L
        dao.findBankByName("ВТБ").shouldNotBeNull().id shouldBe first
    }

    @Test
    fun insertCategory_ignores_a_duplicate_name() = runTest {
        val first = category("Продукты")
        val second = category("Продукты")
        second shouldBe -1L
        dao.findCategoryByName("Продукты").shouldNotBeNull().id shouldBe first
    }

    @Test
    fun observeBanks_lists_presets_before_custom_banks() = runTest {
        bank("Свой", isCustom = true)
        bank("ВТБ", isCustom = false)
        bank("Альфа", isCustom = false)
        dao.observeBanks().test {
            awaitItem().map { it.name } shouldBe listOf("Альфа", "ВТБ", "Свой")
            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * Контракт 9.25: выбранные пользователем иконка и цвет доезжают до виджета
     * через тот же запрос, что читает Обзор (`observeEntries` → `CashbackEntryRow`).
     * Поэтому проверяется не только запись, но и то, что join отдаёт новые колонки.
     */
    @Test
    fun updateCategoryVisuals_is_visible_through_observeEntries() = runTest {
        val bankId = bank()
        val categoryId = dao.insertCategory(
            CashbackCategory(name = "Зоотовары", isCustom = true, iconName = "", colorIndex = CashbackColorUnset)
        )
        dao.upsertEntry(entry(bankId, categoryId, 5.0))

        dao.updateCategoryVisuals(categoryId, iconName = "Pets", colorIndex = 7, imagePath = "")

        dao.observeEntries(2026, 9).test {
            val row = awaitItem().single()
            row.category.iconName shouldBe "Pets"
            row.category.colorIndex shouldBe 7
            // имя и признак «своя» не перезаписаны частичным апдейтом
            row.category.name shouldBe "Зоотовары"
            row.category.isCustom shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun updateCategoryVisuals_touches_only_one_row() = runTest {
        val first = dao.insertCategory(CashbackCategory(name = "Первая", iconName = "Home", colorIndex = 1))
        val second = dao.insertCategory(CashbackCategory(name = "Вторая", iconName = "Work", colorIndex = 2))

        dao.updateCategoryVisuals(first, iconName = "Pets", colorIndex = 3, imagePath = "")

        val cats = dao.observeCategories().first()
        cats.first { it.id == first }.let {
            it.iconName shouldBe "Pets"
            it.colorIndex shouldBe 3
        }
        cats.first { it.id == second }.let {
            it.iconName shouldBe "Work"
            it.colorIndex shouldBe 2
        }
    }
}