package com.example.marle.data

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CashbackRepositoryImplTest {

    private val dao = mockk<CashbackDao>(relaxed = true)
    private val repository = CashbackRepositoryImpl(dao)

    // ===== Фото при создании сущностей =====

    @Test
    fun `addCustomBank writes the photo path into the bank`() = runTest {
        val slot = slot<Bank>()
        coEvery { dao.insertBank(capture(slot)) } returns 5L

        repository.addCustomBank("Тинькофф", "Wallet", 3, "visuals/a.jpg") shouldBe 5L

        slot.captured.imagePath shouldBe "visuals/a.jpg"
        slot.captured.iconName shouldBe "Wallet"
        slot.captured.colorIndex shouldBe 3
        slot.captured.isCustom shouldBe true
    }

    @Test
    fun `addCustomCategory writes the photo path into the category`() = runTest {
        val slot = slot<CashbackCategory>()
        coEvery { dao.insertCategory(capture(slot)) } returns 6L

        repository.addCustomCategory("Зоотовары", "Pets", 4, "visuals/c.jpg") shouldBe 6L

        slot.captured.imagePath shouldBe "visuals/c.jpg"
        slot.captured.iconName shouldBe "Pets"
        slot.captured.colorIndex shouldBe 4
    }

    @Test
    fun `addCustomBank without a photo stores an empty path`() = runTest {
        val slot = slot<Bank>()
        coEvery { dao.insertBank(capture(slot)) } returns 5L

        repository.addCustomBank("Тинькофф", "", 3)

        slot.captured.imagePath shouldBe ""
        slot.captured.iconName shouldBe ""
    }

    // ===== Правка визуала =====

    @Test
    fun `updateBankVisuals sends color and photo path to the dao`() = runTest {
        repository.updateBankVisuals(7, "Wallet", 2, "visuals/b.jpg")

        coVerify { dao.updateBankVisuals(7, "Wallet", 2, "visuals/b.jpg") }
    }

    @Test
    fun `updateCategoryVisuals sends the photo path to the dao`() = runTest {
        repository.updateCategoryVisuals(9, "Pets", 4, "visuals/c.jpg")

        coVerify { dao.updateCategoryVisuals(9, "Pets", 4, "visuals/c.jpg") }
    }

    // ===== Чтение по id для жизненного цикла файлов =====

    @Test
    fun `getBank returns the dao row`() = runTest {
        val bank = Bank(id = 10, name = "ВТБ", imagePath = "visuals/b.jpg")
        coEvery { dao.findBank(10) } returns bank

        repository.getBank(10) shouldBe bank
    }

    @Test
    fun `getCategory returns the dao row`() = runTest {
        val category = CashbackCategory(id = 1, name = "Продукты", imagePath = "visuals/c.jpg")
        coEvery { dao.findCategory(1) } returns category

        repository.getCategory(1) shouldBe category
    }
}
