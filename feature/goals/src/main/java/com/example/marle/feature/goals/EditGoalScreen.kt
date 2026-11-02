package com.example.marle.feature.goals

import com.example.marle.core.ui.R as CoreUiR

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BarBackground
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.data.Goal
import com.example.marle.core.ui.availableColors
import com.example.marle.core.ui.availableIcons
import com.example.marle.core.ui.iconLabelRes
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.presentation.GoalsViewModel
import com.example.marle.core.common.minorToDecimal
import com.example.marle.core.common.parseMoneyEdit

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
        onUpdateGoal = { name, keyword, amountMinor, initialAmountMinor, iconName, colorIndex ->
            goalsViewModel.updateGoal(name, keyword, amountMinor, initialAmountMinor, iconName, colorIndex, goalId)
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun EditGoalScreenContent(
    goalId: Long,
    goal: Goal?,
    loaded: Boolean,
    navController: NavController,
    onUpdateGoal: (name: String, keyword: String, amountMinor: Long, initialAmountMinor: Long, iconName: String, colorIndex: Int) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var keyword by rememberSaveable { mutableStateOf("") }
    var targetAmount by rememberSaveable { mutableStateOf("") }
    var initialAmount by rememberSaveable { mutableStateOf("") }
    var selectedIconName by rememberSaveable { mutableStateOf(availableIcons.firstOrNull()?.name ?: "") }
    var selectedColorIndex by rememberSaveable { mutableIntStateOf(0) }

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
        selectedIconName = g.iconName
        selectedColorIndex = g.colorIndex
        filledForGoalId = g.id
    }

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
                            if (name.isNotBlank() && keyword.isNotBlank() && amountMinor != null && amountMinor > 0) {
                                onUpdateGoal(name, keyword, amountMinor, parseMoneyEdit(initialAmount) ?: 0L, selectedIconName, selectedColorIndex)
                                navController.popBackStack()
                            }
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY,
                        enabled = name.isNotBlank() && keyword.isNotBlank() && parseMoneyEdit(targetAmount) != null &&
                                (initialAmount.isBlank() || parseMoneyEdit(initialAmount) != null)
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.goal_name_label),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))
            AppTextField(
                value = keyword,
                onValueChange = { keyword = it },
                label = stringResource(R.string.goal_keyword_label),
                placeholder = stringResource(R.string.goal_keyword_placeholder),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))
            AppTextField(
                value = targetAmount,
                onValueChange = { targetAmount = it.filter { c -> c.isDigit() || c == '.' } },
                label = stringResource(R.string.goal_target_amount_label),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            Spacer(modifier = Modifier.height(12.dp))
            AppTextField(
                value = initialAmount,
                onValueChange = { initialAmount = it.filter { c -> c.isDigit() || c == '.' } },
                label = stringResource(R.string.goal_initial_amount_label),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(stringResource(CoreUiR.string.category_icon_label), style = FinanceTypography.label1, color = FinanceTheme.colors.textSoft)
            Spacer(modifier = Modifier.height(4.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                availableIcons.forEach { iconOption ->
                    val isSelected = selectedIconName == iconOption.name
                    val iconLabel = stringResource(iconLabelRes(iconOption.name))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) FinanceTheme.colors.brandDefault
                                else FinanceTheme.colors.backgroundSurface03
                            )
                            .then(
                                if (isSelected) Modifier.border(2.dp, Color.White, CircleShape)
                                else Modifier
                            )
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { selectedIconName = iconOption.name }
                            )
                            .semantics { contentDescription = iconLabel },
                        contentAlignment = Alignment.Center
                    ) {
                        AppIcon24(
                            iconOption.icon,
                            contentDescription = null,
                            tint = if (isSelected) Color.White else FinanceTheme.colors.textDefault
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(stringResource(CoreUiR.string.category_color_label), style = FinanceTypography.label1, color = FinanceTheme.colors.textSoft)
            Spacer(modifier = Modifier.height(4.dp))
            val colorLabelBase = stringResource(CoreUiR.string.category_color_label)

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                availableColors.forEachIndexed { idx, color ->
                    val isSelected = selectedColorIndex == idx
                    val colorLabel = "$colorLabelBase ${idx + 1}"
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(color)
                            .then(
                                if (isSelected) Modifier.border(2.dp, Color.White, CircleShape)
                                else Modifier
                            )
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { selectedColorIndex = idx }
                            )
                            .semantics { contentDescription = colorLabel }
                    )
                }
            }

        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
                iconName = "",
                colorIndex = 1
            ),
            loaded = true,
            navController = rememberNavController(),
            onUpdateGoal = { _, _, _, _, _, _ -> }
        )
    }
}
