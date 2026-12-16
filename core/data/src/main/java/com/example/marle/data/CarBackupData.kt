package com.example.marle.data

/**
 * Запись авто-журнала в бэкапе: работы вложены в запись.
 *
 * Плоские списки записей и работ потребовали бы пересборки ссылок `recordId`
 * при восстановлении — id в новой базе другие. Вложенность делает это ненужным.
 */
data class CarBackupRecord(
    val dateEpochDay: Long,
    val odometerKm: Int,
    val note: String? = null,
    val photoPath: String? = null,
    val works: List<CarRecordWork> = emptyList()
)

/**
 * Блок `car` бэкапа: машина и её журнал.
 *
 * `null` на месте этого блока означает, что в файле его не было (бэкап до
 * версии 4) — тогда текущий журнал при восстановлении не трогается.
 */
data class CarBackupData(
    val car: Car,
    val records: List<CarBackupRecord> = emptyList()
)
