package com.example.marle.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Доступ к таблицам авто-журнала. */
@Dao
interface CarDao {

    @Query("SELECT * FROM cars ORDER BY id ASC LIMIT 1")
    fun observeCar(): Flow<Car?>

    @Query("SELECT * FROM cars ORDER BY id ASC LIMIT 1")
    suspend fun getCar(): Car?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCar(car: Car): Long

    @Update
    suspend fun updateCar(car: Car)

    /** Пробег только растёт: строка не обновится, если новое значение меньше текущего. */
    @Query("UPDATE cars SET odometerKm = :km, updatedAtMillis = :now WHERE id = :carId AND odometerKm < :km")
    suspend fun raiseOdometer(carId: Long, km: Int, now: Long)

    @Query("SELECT * FROM car_records WHERE carId = :carId ORDER BY dateEpochDay DESC, id DESC")
    fun observeRecords(carId: Long): Flow<List<CarRecord>>

    @Query("SELECT * FROM car_records WHERE carId = :carId ORDER BY dateEpochDay ASC, id ASC")
    suspend fun getRecords(carId: Long): List<CarRecord>

    @Query(
        "SELECT * FROM car_record_works WHERE recordId IN " +
            "(SELECT id FROM car_records WHERE carId = :carId) ORDER BY id ASC"
    )
    suspend fun getWorks(carId: Long): List<CarRecordWork>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: CarRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorks(works: List<CarRecordWork>): List<Long>

    @Query(
        "SELECT * FROM car_record_works WHERE recordId IN " +
            "(SELECT id FROM car_records WHERE carId = :carId) ORDER BY id ASC"
    )
    fun observeWorks(carId: Long): Flow<List<CarRecordWork>>

    @Query("DELETE FROM car_records WHERE id = :recordId")
    suspend fun deleteRecord(recordId: Long)

    @Query("DELETE FROM car_record_works WHERE recordId = :recordId")
    suspend fun deleteWorksByRecord(recordId: Long)

    // Бэкап: разовые чтения всего журнала и полная замена.

    @Query("SELECT * FROM car_records ORDER BY dateEpochDay ASC, id ASC")
    suspend fun getAllRecords(): List<CarRecord>

    @Query("SELECT * FROM car_record_works ORDER BY id ASC")
    suspend fun getAllWorks(): List<CarRecordWork>

    @Query("DELETE FROM car_record_works")
    suspend fun deleteAllWorks()

    @Query("DELETE FROM car_records")
    suspend fun deleteAllRecords()

    @Query("DELETE FROM cars")
    suspend fun deleteAllCars()
}
