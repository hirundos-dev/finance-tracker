package com.example.marle.data

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.YearMonth

class CashbackBackupSnapshotTest {

    private val dao = mockk<CashbackDao>(relaxed = true)
    private val repository = CashbackRepositoryImpl(dao)

    private val presetBank = Bank(id = 1, name = "Сбер", presetKey = "sber", isCustom = false)
    private val customBank = Bank(id = 2, name = "Мой банк", isCustom = true)

    private val presetCategory = CashbackCategory(
        id = 10,
        name = "Супермаркеты",
        presetKey = "groceries",
        isCustom = false
    )
    private val customCategory = CashbackCategory(
        id = 20,
        name = "Кофе",
        isCustom = true,
        iconName = "coffee",
        colorIndex = 3
    )

    private fun stubCatalog(
        banks: List<Bank> = listOf(presetBank, customBank),
        categories: List<CashbackCategory> = listOf(presetCategory, customCategory),
        entries: List<CashbackEntry> = emptyList()
    ) {
        coEvery { dao.getAllBanksOnce() } returns banks
        coEvery { dao.getAllCategoriesOnce() } returns categories
        coEvery { dao.getEntriesFrom(any(), any()) } returns entries
    }

    @Test
    fun `returns only custom banks and categories`() = runTest {
        stubCatalog()

        val snapshot = repository.getBackupSnapshot(YearMonth.of(2026, 11))

        snapshot.banks shouldBe listOf(customBank)
        snapshot.categories shouldBe listOf(customCategory)
        snapshot.entries.shouldBeEmpty()
    }

    @Test
    fun `resolves names for preset entities used by entries`() = runTest {
        stubCatalog(
            entries = listOf(
                CashbackEntry(
                    id = 1,
                    bankId = presetBank.id,
                    categoryId = presetCategory.id,
                    percent = 5.5,
                    year = 2026,
                    month = 11
                )
            )
        )

        val snapshot = repository.getBackupSnapshot(YearMonth.of(2026, 11))

        snapshot.banks shouldBe listOf(customBank)
        snapshot.categories shouldBe listOf(customCategory)
        val entry = snapshot.entries.single()
        entry.bankName shouldBe presetBank.name
        entry.categoryName shouldBe presetCategory.name
        entry.percent shouldBe 5.5
        entry.year shouldBe 2026
        entry.month shouldBe 11
    }

    @Test
    fun `asks dao for entries from the given month`() = runTest {
        stubCatalog()

        repository.getBackupSnapshot(YearMonth.of(2026, 11))

        coVerify { dao.getEntriesFrom(2026, 11) }
    }

    @Test
    fun `skips entries with unknown bank or category`() = runTest {
        stubCatalog(
            entries = listOf(
                CashbackEntry(id = 1, bankId = 99, categoryId = customCategory.id, percent = 1.0, year = 2026, month = 11),
                CashbackEntry(id = 2, bankId = customBank.id, categoryId = 99, percent = 1.0, year = 2026, month = 11)
            )
        )

        val snapshot = repository.getBackupSnapshot(YearMonth.of(2026, 11))

        snapshot.entries.shouldBeEmpty()
    }

    @Test
    fun `dao failure returns empty snapshot`() = runTest {
        coEvery { dao.getAllBanksOnce() } throws IllegalStateException("db is locked")

        val snapshot = repository.getBackupSnapshot(YearMonth.of(2026, 11))

        snapshot.isEmpty shouldBe true
        snapshot.banks.shouldHaveSize(0)
    }
}
