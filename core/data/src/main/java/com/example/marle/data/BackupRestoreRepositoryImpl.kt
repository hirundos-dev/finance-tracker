package com.example.marle.data

import kotlinx.coroutines.CancellationException
import java.time.YearMonth

class BackupRestoreRepositoryImpl(
    private val transactionRunner: TransactionRunner,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val goalRepository: GoalRepository,
    private val cashbackDao: CashbackDao,
    private val merchantRepository: MerchantRepository,
    private val taskRepository: TaskRepository,
    private val carRepository: CarRepository
) : BackupRestoreRepository {

    override suspend fun replaceAll(
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal>,
        cashback: CashbackBackupData?,
        cashbackFrom: YearMonth?,
        merchants: List<Merchant>?,
        tasks: List<Task>?,
        car: CarBackupData?
    ): RestoreReport = transactionRunner.runInTransaction {
        transactionRepository.clearAll()
        categoryRepository.clearAll()
        goalRepository.clearAll()

        // Замена мерчантов — в той же транзакции, что и остальные таблицы:
        // сбой вставки откатывает и очистку, и засев предустановок.
        merchantRepository.deleteAll()
        // Пресеты всегда берём из текущей сборки: старый бэкап может нести
        // удалённые справочники, и он не должен их вернуть. Из файла берём
        // только пользовательские мерчанты.
        merchantRepository.seedPresets()
        var insertedMerchants = merchantPresets.size
        for (merchant in merchants.orEmpty()) {
            if (!merchant.isCustom) continue
            if (merchantRepository.addIgnore(merchant.copy(id = 0)) != -1L) insertedMerchants++
        }

        var insertedCategories = 0
        for (category in categories) {
            try {
                categoryRepository.addCategory(category)
                insertedCategories++
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Дубликат по имени (в бэкапе до дедупликации v11 это возможно)
                // пропускаем, как и раньше: одна плохая категория не должна
                // отменять всё восстановление.
            }
        }

        val insertedIds = transactionRepository.insertAllOrIgnore(transactions)
        val insertedTransactions = insertedIds.count { it != -1L }

        var insertedGoals = 0
        for (goal in goals) {
            try {
                goalRepository.addGoal(goal)
                insertedGoals++
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // См. категории: одно плохое имя цели не отменяет восстановление.
            }
        }

        val insertedCashback = if (cashback != null && cashbackFrom != null) {
            restoreCashback(cashback, cashbackFrom)
        } else {
            0
        }

        // null — в файле не было блока задач (старый бэкап): не трогаем текущие.
        val insertedTasks = if (tasks != null) {
            taskRepository.clearAll()
            taskRepository.insertAll(tasks.map { it.copy(id = 0) })
        } else {
            0
        }

        // Авто-журнал: null — блока в файле не было, журнал остаётся как есть.
        val insertedCarRecords = if (car != null) {
            carRepository.replaceFromBackup(car)
        } else {
            0
        }

        RestoreReport(
            categoriesCount = insertedCategories,
            transactionsCount = insertedTransactions,
            goalsCount = insertedGoals,
            duplicates = transactions.size - insertedTransactions,
            cashbackCount = insertedCashback,
            merchantsCount = insertedMerchants,
            tasksCount = insertedTasks,
            carRecordsCount = insertedCarRecords
        )
    }

    override suspend fun importCashback(cashback: CashbackBackupData, from: YearMonth): Int =
        transactionRunner.runInTransaction { insertCashback(cashback, from) }

    /**
     * Восстановление: заменяем только текущий и будущие месяцы. Прошлые записи —
     * уже история, которую пользователь не просил откатывать.
     */
    private suspend fun restoreCashback(cashback: CashbackBackupData, from: YearMonth): Int {
        cashbackDao.deleteEntriesFrom(from.year, from.monthValue)
        return insertCashback(cashback, from)
    }

    private suspend fun insertCashback(cashback: CashbackBackupData, from: YearMonth): Int {
        for (bank in cashback.banks) {
            ensureBank(bank.name, bank)
        }
        for (category in cashback.categories) {
            ensureCategory(category.name, category)
        }

        var inserted = 0
        for (entry in cashback.entries) {
            if (!entry.isAtOrAfter(from)) continue
            val bankName = entry.bankName.trim()
            val categoryName = entry.categoryName.trim()
            if (bankName.isEmpty() || categoryName.isEmpty()) continue

            val bankId = ensureBank(bankName, source = null)
            val categoryId = ensureCategory(categoryName, source = null)
            if (bankId == -1L || categoryId == -1L) continue

            cashbackDao.upsertEntry(
                CashbackEntry(
                    bankId = bankId,
                    categoryId = categoryId,
                    percent = entry.percent,
                    year = entry.year,
                    month = entry.month
                )
            )
            inserted++
        }
        return inserted
    }

    /**
     * Существующую сущность не перезаписываем: пользователь мог поменять визуал после
     * экспорта. При гонке вставок `INSERT IGNORE` вернёт `-1`, тогда id добирается
     * повторным поиском по имени.
     */
    private suspend fun ensureBank(name: String, source: Bank?): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        cashbackDao.findBankByName(trimmed)?.let { return it.id }

        val entity = (source ?: Bank(name = trimmed)).copy(id = 0, name = trimmed, isCustom = true)
        val id = cashbackDao.insertBank(entity)
        return if (id == -1L) cashbackDao.findBankByName(trimmed)?.id ?: -1L else id
    }

    private suspend fun ensureCategory(name: String, source: CashbackCategory?): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        cashbackDao.findCategoryByName(trimmed)?.let { return it.id }

        val entity = (source ?: CashbackCategory(name = trimmed, isCustom = true))
            .copy(id = 0, name = trimmed, isCustom = true)
        val id = cashbackDao.insertCategory(entity)
        return if (id == -1L) cashbackDao.findCategoryByName(trimmed)?.id ?: -1L else id
    }
}
