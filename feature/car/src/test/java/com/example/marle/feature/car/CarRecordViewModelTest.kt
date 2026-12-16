package com.example.marle.feature.car

import com.example.marle.data.Car
import com.example.marle.data.CarBackupData
import com.example.marle.data.CarRecord
import com.example.marle.data.CarRecordWork
import com.example.marle.data.CarRepository
import com.example.marle.data.CarWorkKind
import com.example.marle.data.VisualStore
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Форма записи: дата по умолчанию, отмеченные работы и своя работа без интервалов. */
class CarRecordViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `date defaults to today`() = runTest {
        val viewModel = CarRecordViewModel(FakeRecordRepository(), FakeVisualStore())

        viewModel.state.value.dateText shouldBe
            LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    }

    @Test
    fun `two selected works produce two rows`() = runTest {
        val repository = FakeRecordRepository()
        val viewModel = CarRecordViewModel(repository, FakeVisualStore())

        viewModel.toggleWork("engine_oil")
        viewModel.toggleWork("air_filter")
        viewModel.setOdometer("17600")
        viewModel.save(carId = 1)
        testScheduler.advanceUntilIdle()

        val saved = repository.receivedWorks
        saved.size shouldBe 2
        saved.map { it.workKey } shouldBe listOf("engine_oil", "air_filter")
        repository.receivedRecord?.odometerKm shouldBe 17_600
        repository.receivedRecord?.carId shouldBe 1
    }

    @Test
    fun `custom work is saved without intervals`() = runTest {
        val repository = FakeRecordRepository()
        val viewModel = CarRecordViewModel(repository, FakeVisualStore())

        viewModel.setCustomTitle("  Антикор  ")
        viewModel.setOdometer("17600")
        viewModel.save(carId = 1)
        testScheduler.advanceUntilIdle()

        val custom = repository.receivedWorks.single()
        custom.kind shouldBe CarWorkKind.CUSTOM
        custom.title shouldBe "Антикор"
        custom.workKey.shouldBeNull()
        custom.intervalKm.shouldBeNull()
        custom.intervalMonths.shouldBeNull()
    }

    @Test
    fun `save without works reports an error and stores nothing`() = runTest {
        val repository = FakeRecordRepository()
        val viewModel = CarRecordViewModel(repository, FakeVisualStore())

        viewModel.setOdometer("17600")
        viewModel.save(carId = 1)
        testScheduler.advanceUntilIdle()

        viewModel.state.value.worksError shouldBe true
        repository.receivedWorks.shouldBeEmpty()
        repository.receivedRecord.shouldBeNull()
    }

    @Test
    fun `odometer text keeps digits only`() = runTest {
        val viewModel = CarRecordViewModel(FakeRecordRepository(), FakeVisualStore())

        viewModel.setOdometer("17 600 км")

        viewModel.state.value.odometerText shouldBe "17600"
    }

    @Test
    fun `photo path is saved with the record`() = runTest {
        val repository = FakeRecordRepository()
        val viewModel = CarRecordViewModel(repository, FakeVisualStore())

        viewModel.onPhotoSaved("visuals/a.jpg")
        viewModel.toggleWork("engine_oil")
        viewModel.setOdometer("17600")
        viewModel.save(carId = 1)
        testScheduler.advanceUntilIdle()

        repository.receivedRecord?.photoPath shouldBe "visuals/a.jpg"
    }

    @Test
    fun `replacing a photo deletes the previous file`() = runTest {
        val visuals = FakeVisualStore()
        val viewModel = CarRecordViewModel(FakeRecordRepository(), visuals)

        viewModel.onPhotoSaved("visuals/a.jpg")
        viewModel.onPhotoSaved("visuals/b.jpg")
        testScheduler.advanceUntilIdle()

        viewModel.state.value.photoPath shouldBe "visuals/b.jpg"
        visuals.deleted shouldBe listOf("visuals/a.jpg")
    }

    @Test
    fun `removing a photo clears the path and deletes the file`() = runTest {
        val visuals = FakeVisualStore()
        val viewModel = CarRecordViewModel(FakeRecordRepository(), visuals)

        viewModel.onPhotoSaved("visuals/a.jpg")
        viewModel.removePhoto()
        testScheduler.advanceUntilIdle()

        viewModel.state.value.photoPath shouldBe ""
        visuals.deleted shouldBe listOf("visuals/a.jpg")
    }
}

/** Заглушка хранилища: реальный `VisualStore` требует Android-контекст и Bitmap. */
private class FakeVisualStore : VisualStore {

    val deleted = mutableListOf<String>()

    override val directory: File = File("")

    override suspend fun save(uri: android.net.Uri): String = ""

    override suspend fun delete(path: String) {
        deleted += path
    }
}

private class FakeRecordRepository : CarRepository {

    val receivedWorks = mutableListOf<CarRecordWork>()
    var receivedRecord: CarRecord? = null
    private val errors = MutableSharedFlow<Unit>(extraBufferCapacity = 16)

    override val onError: SharedFlow<Unit> = errors

    override fun observeCar(): Flow<Car?> = emptyFlow()

    override fun observeRecords(carId: Long): Flow<List<CarRecord>> = emptyFlow()

    override fun observeWorks(carId: Long): Flow<List<CarRecordWork>> = emptyFlow()

    override suspend fun getCar(): Car? = null

    override suspend fun getRecords(carId: Long): List<CarRecord> = emptyList()

    override suspend fun getWorks(carId: Long): List<CarRecordWork> = emptyList()

    override suspend fun saveCar(car: Car): Long = car.id

    override suspend fun updateOdometer(carId: Long, km: Int) = Unit

    override suspend fun addRecord(record: CarRecord, works: List<CarRecordWork>): Long {
        receivedRecord = record
        receivedWorks += works
        return 1L
    }

    override suspend fun deleteRecord(recordId: Long) = Unit

    override suspend fun exportForBackup(): CarBackupData? = null

    override suspend fun replaceFromBackup(data: CarBackupData): Int = 0
}
