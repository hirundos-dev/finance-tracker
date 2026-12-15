package com.example.marle.data

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CarRepositoryImplTest {

    private val dao = mockk<CarDao>(relaxed = true)
    private val repository = CarRepositoryImpl(dao)

    private fun golf(odometerKm: Int = 150_000) = Car(
        brand = "Volkswagen",
        model = "Golf V",
        engineCode = "BCA",
        engineTitle = "1.4 75 л.с.",
        gearbox = "MQ200",
        odometerKm = odometerKm
    )

    @Test
    fun `saveCar inserts a new car and returns its id`() = runTest {
        val slot = slot<Car>()
        coEvery { dao.insertCar(capture(slot)) } returns 7L

        repository.saveCar(golf()) shouldBe 7L
        slot.captured.engineCode shouldBe "BCA"
    }

    @Test
    fun `saveCar updates an existing car with a fresh timestamp`() = runTest {
        val slot = slot<Car>()
        val before = System.currentTimeMillis()

        repository.saveCar(golf().copy(id = 5L, updatedAtMillis = 0L)) shouldBe 5L

        coVerify { dao.updateCar(capture(slot)) }
        slot.captured.id shouldBe 5L
        (slot.captured.updatedAtMillis >= before) shouldBe true
    }

    @Test
    fun `addRecord stamps its id on works and raises the odometer`() = runTest {
        val works = slot<List<CarRecordWork>>()
        coEvery { dao.insertRecord(any()) } returns 3L
        coEvery { dao.insertWorks(capture(works)) } returns listOf(11L)

        val recordId = repository.addRecord(
            record = CarRecord(carId = 1L, dateEpochDay = 20_000L, odometerKm = 151_000),
            works = listOf(
                CarRecordWork(
                    recordId = 0L,
                    title = "Замена масла",
                    kind = CarWorkKind.REPLACE,
                    intervalKm = 8_000
                )
            )
        )

        recordId shouldBe 3L
        works.captured.single().recordId shouldBe 3L
        coVerify { dao.raiseOdometer(1L, 151_000, any()) }
    }

    @Test
    fun `addRecord skips works insert when the record has none`() = runTest {
        coEvery { dao.insertRecord(any()) } returns 4L

        repository.addRecord(
            record = CarRecord(carId = 1L, dateEpochDay = 20_000L, odometerKm = 150_500),
            works = emptyList()
        ) shouldBe 4L

        coVerify(exactly = 0) { dao.insertWorks(any()) }
    }

    @Test
    fun `deleteRecord removes works before the record`() = runTest {
        repository.deleteRecord(9L)

        coVerifyOrder {
            dao.deleteWorksByRecord(9L)
            dao.deleteRecord(9L)
        }
    }

    @Test
    fun `updateOdometer delegates to dao with current time`() = runTest {
        repository.updateOdometer(1L, 152_000)

        coVerify { dao.raiseOdometer(1L, 152_000, any()) }
    }

    @Test
    fun `dao failure is rethrown after logging`() = runTest {
        coEvery { dao.insertRecord(any()) } throws IllegalStateException("db")

        val error = shouldThrow<IllegalStateException> {
            repository.addRecord(
                record = CarRecord(carId = 1L, dateEpochDay = 20_000L, odometerKm = 150_000),
                works = emptyList()
            )
        }
        error.message shouldBe "db"
    }
}
