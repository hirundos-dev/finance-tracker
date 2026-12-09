package com.example.marle.feature.goals

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.marle.data.Goal
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.presentation.GoalWithProgress
import com.example.marle.core.ui.R as CoreUiR
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Состояния списка целей: загрузка, пусто, данные, приватность.
 * Экран берётся в stateless-виде, поэтому Hilt и БД не нужны.
 */
@RunWith(AndroidJUnit4::class)
class GoalsScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun show(goals: List<GoalWithProgress>?, privacyHidden: Boolean = false) {
        rule.setContent {
            MarleTheme {
                GoalsScreenContent(
                    navController = rememberNavController(),
                    goalsWithProgress = goals,
                    privacyHideEnabled = privacyHidden,
                    privacyHidden = privacyHidden
                )
            }
        }
    }

    @Test
    fun shows_empty_state_when_there_are_no_goals() {
        show(emptyList())

        rule.onNodeWithText(context.getString(R.string.goals_empty_title)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.goals_empty_description)).assertIsDisplayed()
    }

    @Test
    fun waits_for_data_before_showing_empty_state() {
        show(null)

        rule.waitForIdle()
        rule.onNodeWithText(context.getString(R.string.goals_empty_title)).assertDoesNotExist()
    }

    @Test
    fun lists_goal_by_name() {
        show(listOf(goalWithProgress(name = "Отпуск")))

        rule.onNodeWithText("Отпуск").assertIsDisplayed()
    }

    @Test
    fun masks_amounts_when_privacy_is_on() {
        show(listOf(goalWithProgress(name = "Отпуск")), privacyHidden = true)

        rule.onAllNodesWithContentDescription(context.getString(CoreUiR.string.privacy_sum_hidden))
            .onFirst()
            .assertIsDisplayed()
    }

    private fun goalWithProgress(name: String) = GoalWithProgress(
        goal = Goal(
            id = 1L,
            name = name,
            keyword = "отпуск",
            targetAmountMinor = 10_000_000L,
            initialAmountMinor = 0L,
            createdAtEpochDay = 0L
        ),
        currentAmountMinor = 2_500_000L,
        monthContributionMinor = 0L,
        lastContributionDate = null
    )
}
