package com.example.marle.data

import com.example.marle.core.common.AndroidLogger
import com.example.marle.core.common.Level
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Репозиторий авто-журнала поверх [CarDao]. */
class CarRepositoryImpl(private val carDao: CarDao) : CarRepository {

    private val logger = AndroidLogger.getLogger(CarRepositoryImpl::class.java.name)
    private val _onError = MutableSharedFlow<Unit>(extraBufferCapacity = 64)
    override val onError: SharedFlow<Unit> = _onError.asSharedFlow()

    override fun observeCar(): Flow<Car?> =
        carDao.observeCar().catchDbErrors(logger, "observeCar", null, _onError)

    override fun observeRecords(carId: Long): Flow<List<CarRecord>> =
        carDao.observeRecords(carId).catchDbErrors(logger, "observeRecords", emptyList(), _onError)

    override fun observeWorks(carId: Long): Flow<List<CarRecordWork>> =
        carDao.observeWorks(carId).catchDbErrors(logger, "observeWorks", emptyList(), _onError)

    override suspend fun getCar(): Car? = try {
        carDao.getCar()
    } catch (e: Exception) {
        logger.log(Level.SEVERE, "getCar failed", e)
        throw e
    }

    override suspend fun getRecords(carId: Long): List<CarRecord> = try {
        carDao.getRecords(carId)
    } catch (e: Exception) {
        logger.log(Level.SEVERE, "getRecords failed", e)
        throw e
    }

    override suspend fun getWorks(carId: Long): List<CarRecordWork> = try {
        carDao.getWorks(carId)
    } catch (e: Exception) {
        logger.log(Level.SEVERE, "getWorks failed", e)
        throw e
    }

    override suspend fun saveCar(car: Car): Long = try {
        if (car.id == 0L) {
            carDao.insertCar(car)
        } else {
            carDao.updateCar(car.copy(updatedAtMillis = System.currentTimeMillis()))
            car.id
        }
    } catch (e: Exception) {
        logger.log(Level.SEVERE, "saveCar failed", e)
        throw e
    }

    override suspend fun updateOdometer(carId: Long, km: Int) {
        try {
            carDao.raiseOdometer(carId, km, System.currentTimeMillis())
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "updateOdometer failed", e)
            throw e
        }
    }

    override suspend fun addRecord(record: CarRecord, works: List<CarRecordWork>): Long {
        return try {
            val recordId = carDao.insertRecord(record)
            if (works.isNotEmpty()) {
                carDao.insertWorks(works.map { it.copy(recordId = recordId) })
            }
            carDao.raiseOdometer(record.carId, record.odometerKm, System.currentTimeMillis())
            recordId
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "addRecord failed", e)
            throw e
        }
    }

    override suspend fun deleteRecord(recordId: Long) {
        try {
            carDao.deleteWorksByRecord(recordId)
            carDao.deleteRecord(recordId)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "deleteRecord failed", e)
            throw e
        }
    }

    override suspend fun exportForBackup(): CarBackupData? {
        return try {
            val car = carDao.getCar() ?: return null
            val worksByRecord = carDao.getAllWorks().groupBy { it.recordId }
            val records = carDao.getAllRecords()
                .filter { it.carId == car.id }
                .map { record ->
                    CarBackupRecord(
                        dateEpochDay = record.dateEpochDay,
                        odometerKm = record.odometerKm,
                        note = record.note,
                        photoPath = record.photoPath,
                        works = worksByRecord[record.id].orEmpty().map { it.copy(recordId = 0, id = 0) }
                    )
                }
            CarBackupData(car = car.copy(id = 0), records = records)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "exportForBackup failed", e)
            throw e
        }
    }

    override suspend fun replaceFromBackup(data: CarBackupData): Int {
        return try {
            carDao.deleteAllWorks()
            carDao.deleteAllRecords()
            carDao.deleteAllCars()

            val carId = carDao.insertCar(data.car.copy(id = 0))
            var inserted = 0
            for (entry in data.records) {
                val recordId = carDao.insertRecord(
                    CarRecord(
                        carId = carId,
                        dateEpochDay = entry.dateEpochDay,
                        odometerKm = entry.odometerKm,
                        note = entry.note,
                        photoPath = entry.photoPath
                    )
                )
                if (entry.works.isNotEmpty()) {
                    carDao.insertWorks(entry.works.map { it.copy(id = 0, recordId = recordId) })
                }
                inserted++
            }
            inserted
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "replaceFromBackup failed", e)
            throw e
        }
    }
}
