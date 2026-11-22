package com.example.marle.feature.goals

import com.example.marle.core.ui.R as CoreUiR

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.core.ui.components.AppDateField
import com.example.marle.core.ui.components.AppHeaderH4
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BarBackground
import com.example.marle.core.ui.components.BarOrientation
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.UniversalBottomSheet
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.data.Goal
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.presentation.GoalsViewModel
import com.example.marle.core.common.DateMask
import com.example.marle.core.common.minorToDecimal
import com.example.marle.core.common.parseMoneyEdit
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditGoalScreen(
    goalId: Long,
    goalsViewModel: GoalsViewModel,
    navController: NavController
) {
    var currentGoal by remember { mutableStateOf<Goal?>(null) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(goalId) {
        val goal = goalsViewModel.getGoalById(goalId)
        if (goal != null) {
            currentGoal = goal
        }
        loaded = true
    }

    EditGoalScreenContent(
        goalId = goalId,
        goal = currentGoal,
        loaded = loaded,
        navController = navController,
        onUpdateGoal = { name, keyword, amountMinor, initialAmountMinor, deadlineEpochDay ->
            goalsViewModel.updateGoal(name, keyword, amountMinor, initialAmountMinor, deadlineEpochDay, goalId)
        },
        onDeleteGoal = { goalsViewModel.deleteGoal(it) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditGoalScreenContent(
    goalId: Long,
    goal: Goal?,
    loaded: Boolean,
    navController: NavController,
    onUpdateGoal: (name: String, keyword: String, amountMinor: Long, initialAmountMinor: Long, deadlineEpochDay: Long?) -> Unit,
    onDeleteGoal: (Goal) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var keyword by rememberSaveable { mutableStateOf("") }
    var targetAmount by rememberSaveable { mutableStateOf("") }
    var initialAmount by rememberSaveable { mutableStateOf("") }
    var deadlineEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    // Заполнение из БД — один раз на цель: иначе поворот экрана затирает
    // несохранённые правки (goal перезагружается, поля восстановлены из saveable).
    var filledForGoalId by rememberSaveable { mutableLongStateOf(-1L) }

    LaunchedEffect(goal?.id) {
        val g = goal ?: return@LaunchedEffect
        if (filledForGoalId == g.id) return@LaunchedEffect
        name = g.name
        keyword = g.keyword
        targetAmount = minorToDecimal(g.targetAmountMinor).stripTrailingZeros().toPlainString()
        initialAmount = if (g.initialAmountMinor == 0L) "" else minorToDecimal(g.initialAmountMinor).stripTrailingZeros().toPlainString()
        deadlineEpochDay = g.deadlineEpochDay
        filledForGoalId = g.id
    }

    val deadlineText = deadlineEpochDay?.let {
        DateMask.formatMillis(
            LocalDate.ofEpochDay(it).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        )
    } ?: stringResource(R.string.goal_deadline_not_set)

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.goal_edit_title),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        },
        bottomBar = {
            ButtonBar(
                background = BarBackground.SEMI_TRANSPARENT,
                primaryButton = {
                    Button(
                        onClick = {
                            val amountMinor = parseMoneyEdit(targetAmount)
                            if (name.isNotBlank() && amountMinor != null && amountMinor > 0) {
                                onUpdateGoal(name, keyword, amountMinor, parseMoneyEdit(initialAmount) ?: 0L, deadlineEpochDay)
                                navController.popBackStack()
                            }
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY,
                        enabled = name.isNotBlank() && (parseMoneyEdit(targetAmount) ?: 0L) > 0
                    ) { Text(stringResource(CoreUiR.string.save)) }
                },
                secondaryButton = {
                    Button(
                        onClick = { navController.popBackStack() },
                        size = ButtonSize.L,
                        variant = ButtonVariant.SECONDARY
                    ) { Text(stringResource(CoreUiR.string.cancel)) }
                }
            )
        }
    ) { paddingValues ->
        if (!loaded) return@Scaffold

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.goal_name_label),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isClearable = true
            )

            Spacer(modifier = Modifier.height(8.dp))
            AppTextField(
                value = keyword,
                onValueChange = { keyword = it },
                label = stringResource(R.string.goal_keyword_label),
                placeholder = stringResource(R.string.goal_keyword_placeholder),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isClearable = true
            )

            Spacer(modifier = Modifier.height(16.dp))
            AppHeaderH4(title = stringResource(R.string.goal_target_amount_label))

            Spacer(modifier = Modifier.height(16.dp))
            AppTextField(
                value = targetAmount,
                onValueChange = { targetAmount = it.filter { c -> c.isDigit() || c == '.' } },
                label = stringResource(R.string.goal_target_amount_label),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isClearable = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            Spacer(modifier = Modifier.height(8.dp))
            AppTextField(
                value = initialAmount,
                onValueChange = { initialAmount = it.filter { c -> c.isDigit() || c == '.' } },
                label = stringResource(R.string.goal_initial_amount_label),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isClearable = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            Spacer(modifier = Modifier.height(16.dp))
            AppHeaderH4(title = stringResource(R.string.goal_deadline_label))

            Spacer(modifier = Modifier.height(16.dp))
            GoalDeadlineCard(
                deadlineSet = deadlineEpochDay != null,
                onToggle = {
                    if (deadlineEpochDay == null) showDatePicker = true
                    else deadlineEpochDay = null
                }
            )

            if (deadlineEpochDay != null) {
                Spacer(modifier = Modifier.height(8.dp))
                AppDateField(
                    value = deadlineText,
                    onValueChange = {},
                    label = stringResource(R.string.goal_deadline_date_label),
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    onCalendarClick = { showDatePicker = true }
                )
            }

            if (goal != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { showDeleteDialog = true },
                    size = ButtonSize.M,
                    variant = ButtonVariant.SECONDARY
                ) { Text(stringResource(R.string.goal_delete_button)) }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = deadlineEpochDay?.let {
                LocalDate.ofEpochDay(it).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            } ?: System.currentTimeMillis()
        )
        UniversalBottomSheet(
            isOpen = showDatePicker,
            onDismiss = { showDatePicker = false },
            isScrollable = false,
            fillMaxHeight = true,
            title = stringResource(R.string.goal_deadline_label)
        ) {
            DatePicker(state = datePickerState)
            Spacer(modifier = Modifier.height(16.dp))
            ButtonBar(
                orientation = BarOrientation.HORIZONTAL,
                primaryButton = {
                    Button(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { millis ->
                                deadlineEpochDay = Instant.ofEpochMilli(millis)
                                    .atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                            }
                            showDatePicker = false
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY
                    ) { Text(stringResource(R.string.goal_deadline_apply)) }
                },
                secondaryButton = {
                    Button(
                        onClick = { showDatePicker = false },
                        size = ButtonSize.L,
                        variant = ButtonVariant.SECONDARY
                    ) { Text(stringResource(CoreUiR.string.cancel)) }
                }
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.goal_delete_confirm_title)) },
            text = { Text(stringResource(R.string.goal_delete_confirm_text, goal?.name.orEmpty())) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    goal?.let(onDeleteGoal)
                    navController.popBackStack(Screen.Goals.route, false)
                }) { Text(stringResource(CoreUiR.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(CoreUiR.string.cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun EditGoalScreenPreview() {
    MarleTheme {
        EditGoalScreenContent(
            goalId = 1,
            goal = Goal(
                id = 1,
                name = "Отпуск",
                keyword = "отпуск",
                targetAmountMinor = 20_000_000L,
                initialAmountMinor = 8_500_000L,
                deadlineEpochDay = 20_000L
            ),
            loaded = true,
            navController = rememberNavController(),
            onUpdateGoal = { _, _, _, _, _ -> },
            onDeleteGoal = {}
        )
    }
}
