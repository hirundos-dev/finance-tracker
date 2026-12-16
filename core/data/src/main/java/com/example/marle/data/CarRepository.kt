package com.example.marle.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow

/** Чтение и запись авто-журнала. */
interface CarRepository {

    /** Ошибки чтения из БД: интерфейс показывает снекбар и не падает. */
    val onError: SharedFlow<Unit>

    /** Первая (и пока единственная) машина; null — журнал ещё не заведён. */
    fun observeCar(): Flow<Car?>

    fun observeRecords(carId: Long): Flow<List<CarRecord>>

    fun observeWorks(carId: Long): Flow<List<CarRecordWork>>

    suspend fun getCar(): Car?

    /** Записи машины одним снимком — для напоминаний, которым не нужен поток. */
    suspend fun getRecords(carId: Long): List<CarRecord>

    /** Работы всех записей машины одним снимком. */
    suspend fun getWorks(carId: Long): List<CarRecordWork>

    /** Сохраняет машину: id == 0 — вставка, иначе обновление. Возвращает id. */
    suspend fun saveCar(car: Car): Long

    /** Поднимает одометр, если переданное значение больше текущего. */
    suspend fun updateOdometer(carId: Long, km: Int)

    /**
     * Добавляет запись вместе с работами: работе проставляется id записи,
     * а пробег записи поднимает одометр машины. Возвращает id записи.
     */
    suspend fun addRecord(record: CarRecord, works: List<CarRecordWork>): Long

    suspend fun deleteRecord(recordId: Long)

    /** Снимок журнала для бэкапа; null — машина не заведена. */
    suspend fun exportForBackup(): CarBackupData?

    /**
     * Полная замена журнала из бэкапа: старые машина, записи и работы удаляются,
     * файл вставляется заново. Возвращает число восстановленных записей.
     */
    suspend fun replaceFromBackup(data: CarBackupData): Int
}
