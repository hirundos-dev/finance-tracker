package com.example.marle.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.compose.runtime.Stable
import kotlinx.coroutines.flow.Flow

@Stable
data class GoalProgress(
    val id: Long,
    /** Прогресс в минорных единицах (копейках). */
    val progressMinor: Long
)

/** Дата последнего взноса в формате [Transaction.date] (millis) или null, если взносов не было. */
@Stable
data class GoalLastContribution(
    val id: Long,
    val lastContributionDate: Long?
)

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY id ASC")
    fun getAllGoals(): Flow<List<Goal>>

    @Query("SELECT * FROM goals WHERE id = :id")
    suspend fun getGoalById(id: Long): Goal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: Goal): Long

    @Query("UPDATE goals SET name = :name, keyword = :keyword, targetAmountMinor = :targetAmountMinor, initialAmountMinor = :initialAmountMinor, deadlineEpochDay = :deadlineEpochDay WHERE id = :id")
    suspend fun updateGoal(
        id: Long,
        name: String,
        keyword: String,
        targetAmountMinor: Long,
        initialAmountMinor: Long,
        deadlineEpochDay: Long?
    )

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)

    @Query("SELECT * FROM goals ORDER BY id ASC")
    suspend fun getAllGoalsOnce(): List<Goal>

    @Query("DELETE FROM goals")
    suspend fun deleteAll()

    // Прогресс цели — только расходы по её ключевому слову. Доход, попавший в
    // ключевое слово (зарплата с примечанием «отпуск»), прогресс не меняет: раньше
    // он вычитался и накопленная сумма уходила в минус.
    @Query("""
        SELECT g.id AS id,
               COALESCE(SUM(CASE WHEN t.type = :expenseType THEN t.amountMinor ELSE 0 END), 0) AS progressMinor
        FROM goals g
        LEFT JOIN transactions t ON LOWER(t.note) = LOWER(g.keyword)
        WHERE g.keyword <> ''
        GROUP BY g.id
    """)
    fun getAllGoalsProgress(expenseType: TransactionType): Flow<List<GoalProgress>>

    // Взнос за месяц — только расходы по ключевому слову цели внутри периода.
    @Query("""
        SELECT g.id AS id,
               COALESCE(SUM(CASE WHEN t.type = :expenseType THEN t.amountMinor ELSE 0 END), 0) AS progressMinor
        FROM goals g
        LEFT JOIN transactions t ON LOWER(t.note) = LOWER(g.keyword)
            AND t.date BETWEEN :startDate AND :endDate
        WHERE g.keyword <> ''
        GROUP BY g.id
    """)
    fun getGoalsMonthlyProgress(
        expenseType: TransactionType,
        startDate: Long,
        endDate: Long
    ): Flow<List<GoalProgress>>

    // Последний взнос — дата последней операции-расхода с комментарием, равным
    // ключевому слову цели. Без взносов MAX по пустому LEFT JOIN даёт NULL.
    @Query("""
        SELECT g.id AS id, MAX(t.date) AS lastContributionDate
        FROM goals g
        LEFT JOIN transactions t ON LOWER(t.note) = LOWER(g.keyword)
            AND t.type = :expenseType
        WHERE g.keyword <> ''
        GROUP BY g.id
    """)
    fun getLastGoalContributions(expenseType: TransactionType): Flow<List<GoalLastContribution>>
}
