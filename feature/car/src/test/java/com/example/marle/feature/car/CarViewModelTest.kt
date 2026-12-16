package com.example.marle.feature.car

import com.example.marle.data.Car
import com.example.marle.data.CarBackupData
import com.example.marle.data.CarRecord
import com.example.marle.data.CarRecordWork
import com.example.marle.data.CarRepository
import com.example.marle.data.CarWorkKind
import com.example.marle.data.DueLevel
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Экран «Авто»: состояние собирается из трёх потоков репозитория,
 * сроки считаются каталогом работ Golf V и [com.example.marle.data.DueCalculator].
 */
class CarViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `empty database has no car and no due items`() = runTest {
        val viewModel = CarViewModel(FakeCarRepository())
        collectState(viewModel)

        val state = viewModel.state.value
        state.car shouldBe null
        state.due shouldBe emptyList()
        state.records shouldBe emptyList()
        state.isLoading shouldBe false
    }

    @Test
    fun `engine oil becomes soon when four hundred kilometres remain`() = runTest {
        val repository = FakeCarRepository(
            car = golf(odometerKm = 17_600),
            records = listOf(oilRecord(id = 1, dateEpochDay = LocalDate.now().minusDays(30).toEpochDay(), odometerKm = 10_000)),
            works = listOf(oilWork(id = 1, recordId = 1))
        )
        val viewModel = CarViewModel(repository)
        collectState(viewModel)

        val oil = viewModel.state.value.due.first { it.workKey == "engine_oil" }
        oil.level shouldBe DueLevel.SOON
        oil.remainingKm shouldBe 400
        viewModel.state.value.worksByRecord[1] shouldBe listOf(oilWork(id = 1, recordId = 1))
    }

    @Test
    fun `setOdometer delegates to the repository`() = runTest {
        val repository = FakeCarRepository(car = golf(odometerKm = 17_600))
        val viewModel = CarViewModel(repository)
        collectState(viewModel)

        viewModel.setOdometer(17_900)
        testScheduler.advanceUntilIdle()

        repository.odometerUpdates shouldBe listOf(1L to 17_900)
    }

    private fun TestScope.collectState(viewModel: CarViewModel): Job =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

    private fun golf(odometerKm: Int) = Car(
        id = 1,
        brand = "Volkswagen",
        model = "Golf V",
        engineCode = "BCA",
        engineTitle = "1.4 55 кВт / 75 л.с.",
        gearbox = "MQ200",
        odometerKm = odometerKm
    )

    private fun oilRecord(id: Long, dateEpochDay: Long, odometerKm: Int) = CarRecord(
        id = id,
        carId = 1,
        dateEpochDay = dateEpochDay,
        odometerKm = odometerKm
    )

    private fun oilWork(id: Long, recordId: Long) = CarRecordWork(
        id = id,
        recordId = recordId,
        workKey = "engine_oil",
        title = "Масло ДВС",
        kind = CarWorkKind.REPLACE,
        intervalKm = 8_000,
        intervalMonths = 12
    )
}

private class FakeCarRepository(
    car: Car? = null,
    records: List<CarRecord> = emptyList(),
    works: List<CarRecordWork> = emptyList()
) : CarRepository {

    val cars = MutableStateFlow(car)
    val recordList = MutableStateFlow(records)
    val workList = MutableStateFlow(works)
    val odometerUpdates = mutableListOf<Pair<Long, Int>>()
    private val errors = MutableSharedFlow<Unit>(extraBufferCapacity = 16)

    override val onError: SharedFlow<Unit> = errors

    override fun observeCar(): Flow<Car?> = cars

    override fun observeRecords(carId: Long): Flow<List<CarRecord>> = recordList

    override fun observeWorks(carId: Long): Flow<List<CarRecordWork>> = workList

    override suspend fun getCar(): Car? = cars.value

    override suspend fun getRecords(carId: Long): List<CarRecord> = recordList.value

    override suspend fun getWorks(carId: Long): List<CarRecordWork> = workList.value

    override suspend fun saveCar(car: Car): Long = car.id

    override suspend fun updateOdometer(carId: Long, km: Int) {
        odometerUpdates += carId to km
    }

    override suspend fun addRecord(record: CarRecord, works: List<CarRecordWork>): Long = 0L

    override suspend fun deleteRecord(recordId: Long) = Unit

    override suspend fun exportForBackup(): CarBackupData? = null

    override suspend fun replaceFromBackup(data: CarBackupData): Int = 0
}
