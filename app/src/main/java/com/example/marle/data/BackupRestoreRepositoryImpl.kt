package com.example.marle.data

import kotlinx.coroutines.CancellationException

class BackupRestoreRepositoryImpl(
    private val transactionRunner: TransactionRunner,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val goalRepository: GoalRepository
) : BackupRestoreRepository {

    override suspend fun replaceAll(
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal>
    ): RestoreReport = transactionRunner.runInTransaction {
        transactionRepository.clearAll()
        categoryRepository.clearAll()
        goalRepository.clearAll()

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

        RestoreReport(
            categoriesCount = insertedCategories,
            transactionsCount = insertedTransactions,
            goalsCount = insertedGoals,
            duplicates = transactions.size - insertedTransactions
        )
    }
}
