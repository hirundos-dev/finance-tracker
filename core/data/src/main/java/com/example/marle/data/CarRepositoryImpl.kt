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
}
