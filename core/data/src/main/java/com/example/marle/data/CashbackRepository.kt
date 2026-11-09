package com.example.marle.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import java.time.YearMonth

interface CashbackRepository {
    val onError: SharedFlow<Unit>

    /**
     * Снимок кешбэка для резервной копии: только пользовательские банки/категории
     * и записи текущего и будущих месяцев.
     */
    suspend fun getBackupSnapshot(from: YearMonth): CashbackBackupData

    fun observeEntries(year: Int, month: Int): Flow<List<CashbackEntryRow>>
    fun observeBanks(): Flow<List<Bank>>
    fun observeCategories(): Flow<List<CashbackCategory>>

    suspend fun saveBankMonth(bankId: Long, year: Int, month: Int, entries: List<CashbackEntry>)
    suspend fun addCustomBank(name: String, colorIndex: Int): Long
    suspend fun addCustomCategory(name: String, iconName: String, colorIndex: Int): Long
    suspend fun updateCategoryVisuals(id: Long, iconName: String, colorIndex: Int)

    suspend fun deleteBank(id: Long)
    suspend fun deleteCategory(id: Long)
}