package com.example.marle.data

import com.example.marle.core.common.AndroidLogger
import com.example.marle.core.common.Level
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.time.YearMonth

class CashbackRepositoryImpl(
    private val cashbackDao: CashbackDao
) : CashbackRepository {

    private val logger = AndroidLogger.getLogger(CashbackRepositoryImpl::class.java.name)

    private val _onError = MutableSharedFlow<Unit>(extraBufferCapacity = 64)
    override val onError: SharedFlow<Unit> = _onError.asSharedFlow()

    override suspend fun getBackupSnapshot(from: YearMonth): CashbackBackupData =
        runCatching {
            val banks = cashbackDao.getAllBanksOnce()
            val categories = cashbackDao.getAllCategoriesOnce()
            val bankNames = banks.associate { it.id to it.name }
            val categoryNames = categories.associate { it.id to it.name }
            val entries = cashbackDao.getEntriesFrom(from.year, from.monthValue)
                .mapNotNull { entry ->
                    val bankName = bankNames[entry.bankId] ?: return@mapNotNull null
                    val categoryName = categoryNames[entry.categoryId] ?: return@mapNotNull null
                    CashbackBackupEntry(
                        bankName = bankName,
                        categoryName = categoryName,
                        percent = entry.percent,
                        year = entry.year,
                        month = entry.month
                    )
                }
            CashbackBackupData(
                banks = banks.filter { it.isCustom },
                categories = categories.filter { it.isCustom },
                entries = entries
            )
        }.getOrElse { e ->
            if (e is CancellationException) throw e
            logger.log(Level.WARNING, "getBackupSnapshot failed", e)
            _onError.tryEmit(Unit)
            CashbackBackupData()
        }

    override fun observeEntries(year: Int, month: Int): Flow<List<CashbackEntryRow>> =
        cashbackDao.observeEntries(year, month)
            .catchDbErrors(logger, "observeCashbackEntries", emptyList(), _onError)

    override fun observeBanks(): Flow<List<Bank>> =
        cashbackDao.observeBanks()
            .catchDbErrors(logger, "observeBanks", emptyList(), _onError)

    override fun observeCategories(): Flow<List<CashbackCategory>> =
        cashbackDao.observeCategories()
            .catchDbErrors(logger, "observeCashbackCategories", emptyList(), _onError)

    override suspend fun saveBankMonth(bankId: Long, year: Int, month: Int, entries: List<CashbackEntry>) {
        runCatching {
            cashbackDao.replaceBankMonth(bankId, year, month, entries)
        }.onFailure { e ->
            logger.log(Level.SEVERE, "saveBankMonth failed", e)
            _onError.tryEmit(Unit)
            throw e
        }
    }

    override suspend fun addCustomBank(
        name: String,
        iconName: String,
        colorIndex: Int,
        imagePath: String
    ): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        return runCatching {
            val id = cashbackDao.insertBank(
                Bank(
                    name = trimmed,
                    presetKey = "",
                    colorIndex = colorIndex,
                    logoKey = "",
                    isCustom = true,
                    imagePath = imagePath,
                    iconName = iconName
                )
            )
            if (id == -1L) {
                cashbackDao.findBankByName(trimmed)?.id ?: -1L
            } else {
                id
            }
        }.onFailure { e ->
            logger.log(Level.SEVERE, "addCustomBank failed", e)
            _onError.tryEmit(Unit)
            throw e
        }.getOrDefault(-1L)
    }

    override suspend fun addCustomCategory(
        name: String,
        iconName: String,
        colorIndex: Int,
        imagePath: String
    ): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        return runCatching {
            val id = cashbackDao.insertCategory(
                CashbackCategory(
                    name = trimmed,
                    presetKey = "",
                    isCustom = true,
                    iconName = iconName,
                    colorIndex = colorIndex,
                    imagePath = imagePath
                )
            )
            if (id == -1L) {
                cashbackDao.findCategoryByName(trimmed)?.id ?: -1L
            } else {
                id
            }
        }.onFailure { e ->
            logger.log(Level.SEVERE, "addCustomCategory failed", e)
            _onError.tryEmit(Unit)
            throw e
        }.getOrDefault(-1L)
    }

    override suspend fun updateCategoryVisuals(id: Long, iconName: String, colorIndex: Int, imagePath: String) {
        runCatching {
            cashbackDao.updateCategoryVisuals(id, iconName, colorIndex, imagePath)
        }.onFailure { e ->
            logger.log(Level.SEVERE, "updateCategoryVisuals failed", e)
            _onError.tryEmit(Unit)
            throw e
        }
    }

    override suspend fun updateCategory(
        id: Long,
        name: String,
        isCustom: Boolean,
        iconName: String,
        colorIndex: Int,
        imagePath: String
    ) {
        runCatching {
            cashbackDao.updateCategory(id, name, isCustom, iconName, colorIndex, imagePath)
        }.onFailure { e ->
            logger.log(Level.SEVERE, "updateCategory failed", e)
            _onError.tryEmit(Unit)
            throw e
        }
    }

    override suspend fun updateBankVisuals(id: Long, iconName: String, colorIndex: Int, imagePath: String) {
        runCatching {
            cashbackDao.updateBankVisuals(id, iconName, colorIndex, imagePath)
        }.onFailure { e ->
            logger.log(Level.SEVERE, "updateBankVisuals failed", e)
            _onError.tryEmit(Unit)
            throw e
        }
    }

    override suspend fun getBank(id: Long): Bank? =
        runCatching { cashbackDao.findBank(id) }.getOrElse { e ->
            if (e is CancellationException) throw e
            logger.log(Level.WARNING, "getBank failed", e)
            _onError.tryEmit(Unit)
            null
        }

    override suspend fun getCategory(id: Long): CashbackCategory? =
        runCatching { cashbackDao.findCategory(id) }.getOrElse { e ->
            if (e is CancellationException) throw e
            logger.log(Level.WARNING, "getCategory failed", e)
            _onError.tryEmit(Unit)
            null
        }

    override suspend fun deleteBank(id: Long) {
        runCatching {
            cashbackDao.deleteBank(id)
        }.onFailure { e ->
            logger.log(Level.SEVERE, "deleteBank failed", e)
            _onError.tryEmit(Unit)
            throw e
        }
    }

    override suspend fun deleteCategory(id: Long) {
        runCatching {
            cashbackDao.deleteCategory(id)
        }.onFailure { e ->
            logger.log(Level.SEVERE, "deleteCategory failed", e)
            _onError.tryEmit(Unit)
            throw e
        }
    }
}