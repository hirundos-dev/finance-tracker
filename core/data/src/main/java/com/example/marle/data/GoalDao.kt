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

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY id ASC")
    fun getAllGoals(): Flow<List<Goal>>

    @Query("SELECT * FROM goals WHERE id = :id")
    suspend fun getGoalById(id: Long): Goal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: Goal): Long

    @Query("UPDATE goals SET name = :name, keyword = :keyword, targetAmountMinor = :targetAmountMinor, initialAmountMinor = :initialAmountMinor, iconName = :iconName, colorIndex = :colorIndex WHERE id = :id")
    suspend fun updateGoal(id: Long, name: String, keyword: String, targetAmountMinor: Long, initialAmountMinor: Long, iconName: String, colorIndex: Int)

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
        LEFT JOIN transactions t ON LOWER(t.note) = g.keyword
        GROUP BY g.id
    """)
    fun getAllGoalsProgress(expenseType: TransactionType): Flow<List<GoalProgress>>

    // Взнос за месяц — только расходы по ключевому слову цели внутри периода.
    @Query("""
        SELECT g.id AS id,
               COALESCE(SUM(CASE WHEN t.type = :expenseType THEN t.amountMinor ELSE 0 END), 0) AS progressMinor
        FROM goals g
        LEFT JOIN transactions t ON LOWER(t.note) = g.keyword
            AND t.date BETWEEN :startDate AND :endDate
        GROUP BY g.id
    """)
    fun getGoalsMonthlyProgress(
        expenseType: TransactionType,
        startDate: Long,
        endDate: Long
    ): Flow<List<GoalProgress>>
}
