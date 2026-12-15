package com.example.marle.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CarDaoTest {

    private lateinit var db: FinanceDatabase
    private lateinit var carDao: CarDao

    @Before
    fun createDb() {
        db = TestDatabase.create()
        carDao = db.carDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    private fun golf(odometerKm: Int = 150_000) = Car(
        brand = "Volkswagen",
        model = "Golf V",
        engineCode = "BCA",
        engineTitle = "1.4 75 л.с.",
        gearbox = "MQ200",
        odometerKm = odometerKm
    )

    @Test
    fun raiseOdometer_does_not_decrease_and_raises_when_greater() = runTest {
        val carId = carDao.insertCar(golf(odometerKm = 150_000))

        carDao.raiseOdometer(carId, 149_500, now = 1L)
        carDao.getCar()!!.odometerKm shouldBe 150_000

        carDao.raiseOdometer(carId, 151_200, now = 2L)
        carDao.getCar()!!.odometerKm shouldBe 151_200
        carDao.getCar()!!.updatedAtMillis shouldBe 2L
    }

    @Test
    fun addRecord_and_works_are_observable_for_the_car() = runTest {
        val carId = carDao.insertCar(golf())
        val recordId = carDao.insertRecord(
            CarRecord(carId = carId, dateEpochDay = 20_000L, odometerKm = 151_000)
        )
        carDao.insertWorks(
            listOf(
                CarRecordWork(
                    recordId = recordId,
                    workKey = "engine_oil",
                    title = "Замена масла",
                    kind = CarWorkKind.REPLACE,
                    intervalKm = 8_000,
                    intervalMonths = 12
                )
            )
        )

        carDao.observeRecords(carId).first() shouldHaveSize 1
        carDao.observeWorks(carId).first().single().workKey shouldBe "engine_oil"
    }

    @Test
    fun deleteRecord_keeps_cascade_consistent() = runTest {
        val carId = carDao.insertCar(golf())
        val recordId = carDao.insertRecord(
            CarRecord(carId = carId, dateEpochDay = 20_000L, odometerKm = 151_000)
        )
        carDao.insertWorks(
            listOf(
                CarRecordWork(
                    recordId = recordId,
                    title = "Замена масла",
                    kind = CarWorkKind.REPLACE
                )
            )
        )

        carDao.deleteWorksByRecord(recordId)
        carDao.deleteRecord(recordId)

        carDao.observeRecords(carId).first() shouldHaveSize 0
        carDao.observeWorks(carId).first() shouldHaveSize 0
    }
}
