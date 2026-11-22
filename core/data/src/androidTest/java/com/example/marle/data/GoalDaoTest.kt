package com.example.marle.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull

@RunWith(AndroidJUnit4::class)
class GoalDaoTest {

    private lateinit var db: FinanceDatabase
    private lateinit var goalDao: GoalDao
    private lateinit var transactionDao: TransactionDao

    @Before
    fun createDb() {
        db = TestDatabase.create()
        goalDao = db.goalDao()
        transactionDao = db.transactionDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    private fun goal(
        name: String = "На отпуск",
        keyword: String = "отпуск",
        targetAmountMinor: Long = 10_000_000L,
        initialAmountMinor: Long = 0L,
        deadlineEpochDay: Long? = null,
        createdAtEpochDay: Long? = null
    ) = Goal(
        name = name,
        keyword = keyword,
        targetAmountMinor = targetAmountMinor,
        initialAmountMinor = initialAmountMinor,
        deadlineEpochDay = deadlineEpochDay,
        createdAtEpochDay = createdAtEpochDay
    )

    @Test
    fun insertGoal_and_getAllGoals() = runTest {
        goalDao.insertGoal(goal(name = "На отпуск"))
        goalDao.insertGoal(goal(name = "На телефон"))

        goalDao.getAllGoals().test {
            awaitItem() shouldHaveSize 2
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getGoalById_returns_correct() = runTest {
        val id = goalDao.insertGoal(goal(name = "Цель"))

        val result = goalDao.getGoalById(id)
        result.shouldNotBeNull()
        result.name shouldBe "Цель"
    }

    @Test
    fun insertGoal_and_updateGoal_keep_createdAtEpochDay() = runTest {
        val id = goalDao.insertGoal(goal(createdAtEpochDay = 20_000L))

        val inserted = goalDao.getGoalById(id)
        inserted.shouldNotBeNull()
        inserted.createdAtEpochDay shouldBe 20_000L

        goalDao.updateGoal(id, "Новое", "новое", 20_000_000L, 0L, null)

        val updated = goalDao.getGoalById(id)
        updated.shouldNotBeNull()
        updated.createdAtEpochDay shouldBe 20_000L
    }

    @Test
    fun getGoalById_returns_null_for_unknown() = runTest {
        goalDao.getGoalById(999).shouldBeNull()
    }

    @Test
    fun deleteGoalById_removes() = runTest {
        val id = goalDao.insertGoal(goal())

        goalDao.deleteGoalById(id)

        goalDao.getAllGoals().test {
            awaitItem() shouldHaveSize 0
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun updateGoal_changes_fields() = runTest {
        val id = goalDao.insertGoal(goal(name = "Старое"))

        goalDao.updateGoal(id, name = "Новое", keyword = "новое", targetAmountMinor = 5_000_000L, initialAmountMinor = 1_500_000L, deadlineEpochDay = 20_000L)

        val result = goalDao.getGoalById(id)
        result.shouldNotBeNull()
        result.name shouldBe "Новое"
        result.keyword shouldBe "новое"
        result.targetAmountMinor shouldBe 5_000_000L
        result.initialAmountMinor shouldBe 1_500_000L
        result.deadlineEpochDay shouldBe 20_000L
    }

    @Test
    fun getAllGoalsProgress_calculates_from_transactions() = runTest {
        val goalId = goalDao.insertGoal(goal(keyword = "отпуск"))

        transactionDao.insert(
            Transaction(
                amountMinor = 5_000_000L,
                category = "Накопления",
                type = TransactionType.EXPENSE,
                date = System.currentTimeMillis(),
                note = "отпуск"
            )
        )

        goalDao.getAllGoalsProgress(TransactionType.EXPENSE).test {
            val progress = awaitItem()
            progress shouldHaveSize 1
            progress[0].id shouldBe goalId
            progress[0].progressMinor shouldBe 5_000_000L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getAllGoalsProgress_no_matching_transactions() = runTest {
        goalDao.insertGoal(goal(keyword = "отпуск"))

        goalDao.getAllGoalsProgress(TransactionType.EXPENSE).test {
            val progress = awaitItem()
            progress shouldHaveSize 1
            progress[0].progressMinor shouldBe 0L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getAllGoalsProgress_ignores_income() = runTest {
        goalDao.insertGoal(goal(keyword = "отпуск"))

        transactionDao.insert(
            Transaction(
                amountMinor = 10_000_000L,
                category = "Зарплата",
                type = TransactionType.INCOME,
                date = System.currentTimeMillis(),
                note = "отпуск"
            )
        )

        goalDao.getAllGoalsProgress(TransactionType.EXPENSE).test {
            val progress = awaitItem()
            progress[0].progressMinor shouldBe 0L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun uppercase_keyword_from_backup_matches_lowercase_note() = runTest {
        val goalId = goalDao.insertGoal(goal(keyword = "Отпуск"))
        val contributionDate = 1_000L
        transactionDao.insert(
            Transaction(
                amountMinor = 5_000_000L,
                category = "Накопления",
                type = TransactionType.EXPENSE,
                date = contributionDate,
                note = "отпуск"
            )
        )

        goalDao.getAllGoalsProgress(TransactionType.EXPENSE).test {
            val progress = awaitItem()
            progress shouldHaveSize 1
            progress[0].id shouldBe goalId
            progress[0].progressMinor shouldBe 5_000_000L
            cancelAndIgnoreRemainingEvents()
        }
        goalDao.getGoalsMonthlyProgress(TransactionType.EXPENSE, 0L, 2_000L).test {
            val progress = awaitItem()
            progress shouldHaveSize 1
            progress[0].progressMinor shouldBe 5_000_000L
            cancelAndIgnoreRemainingEvents()
        }
        goalDao.getLastGoalContributions(TransactionType.EXPENSE).test {
            val contributions = awaitItem()
            contributions.single() shouldBe GoalLastContribution(
                id = goalId,
                lastContributionDate = contributionDate
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getAllGoalsOnce_returnsInsertedGoals() = runTest {
        goalDao.insertGoal(goal(name = "Цель 1"))
        goalDao.insertGoal(goal(name = "Цель 2"))

        val result = goalDao.getAllGoalsOnce()
        result shouldHaveSize 2
        result[0].name shouldBe "Цель 1"
        result[1].name shouldBe "Цель 2"
    }

    @Test
    fun deleteAll_removesEverything() = runTest {
        goalDao.insertGoal(goal(name = "Цель 1"))
        goalDao.insertGoal(goal(name = "Цель 2"))

        goalDao.deleteAll()

        val result = goalDao.getAllGoalsOnce()
        result shouldHaveSize 0
    }

    @Test
    fun getLastGoalContributions_returns_latest_expense_date_only() = runTest {
        val goalId = goalDao.insertGoal(goal(keyword = "отпуск"))
        goalDao.insertGoal(goal(name = "Без ключа", keyword = ""))

        listOf(100L, 200L).forEach { date ->
            transactionDao.insert(
                Transaction(
                    amountMinor = 100_000L,
                    category = "Накопления",
                    type = TransactionType.EXPENSE,
                    date = date,
                    note = "Отпуск"
                )
            )
        }
        transactionDao.insert(
            Transaction(
                amountMinor = 300_000L,
                category = "Зарплата",
                type = TransactionType.INCOME,
                date = 300L,
                note = "отпуск"
            )
        )
        transactionDao.insert(
            Transaction(
                amountMinor = 400_000L,
                category = "Прочее",
                type = TransactionType.EXPENSE,
                date = 400L,
                note = ""
            )
        )

        goalDao.getLastGoalContributions(TransactionType.EXPENSE).test {
            val result = awaitItem()
            // Цель с пустым ключом не должна захватывать операции с пустым комментарием.
            result shouldHaveSize 1
            result.single() shouldBe GoalLastContribution(id = goalId, lastContributionDate = 200L)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun goals_with_empty_keyword_do_not_collect_transactions() = runTest {
        val goalId = goalDao.insertGoal(goal(keyword = ""))
        transactionDao.insert(
            Transaction(
                amountMinor = 100_000L,
                category = "Прочее",
                type = TransactionType.EXPENSE,
                date = 100L,
                note = ""
            )
        )

        // WHERE g.keyword <> '' убирает такую цель из выборок прогресса целиком:
        // без неё пустой комментарий операции засчитывался бы как взнос.
        goalDao.getAllGoalsProgress(TransactionType.EXPENSE).test {
            val progress = awaitItem()
            progress.any { it.id == goalId } shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
        goalDao.getGoalsMonthlyProgress(TransactionType.EXPENSE, 0L, 1_000L).test {
            val progress = awaitItem()
            progress.any { it.id == goalId } shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
        goalDao.getLastGoalContributions(TransactionType.EXPENSE).test {
            val contributions = awaitItem()
            contributions.any { it.id == goalId } shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }
}
