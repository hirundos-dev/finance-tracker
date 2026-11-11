package com.example.marle.feature.goals

import com.example.marle.core.ui.R as CoreUiR

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BarBackground
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.ColorPicker
import com.example.marle.core.ui.components.IconPicker
import com.example.marle.core.ui.availableIcons
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.presentation.GoalsViewModel
import com.example.marle.core.common.parseMoneyEdit

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddGoalScreen(
    goalsViewModel: GoalsViewModel,
    navController: NavController
) {
    AddGoalScreenContent(
        navController = navController,
        onAddGoal = { name, keyword, amountMinor, initialAmountMinor, iconName, colorIndex ->
            goalsViewModel.addGoal(name, keyword, amountMinor, initialAmountMinor, iconName, colorIndex)
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AddGoalScreenContent(
    navController: NavController,
    onAddGoal: (name: String, keyword: String, amountMinor: Long, initialAmountMinor: Long, iconName: String, colorIndex: Int) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var keyword by rememberSaveable { mutableStateOf("") }
    var targetAmount by rememberSaveable { mutableStateOf("") }
    var initialAmount by rememberSaveable { mutableStateOf("") }
    var selectedIconName by rememberSaveable { mutableStateOf(availableIcons.firstOrNull()?.name ?: "") }
    var selectedColorIndex by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.goal_new),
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
                                onAddGoal(name, keyword, amountMinor, parseMoneyEdit(initialAmount) ?: 0L, selectedIconName, selectedColorIndex)
                                navController.popBackStack()
                            }
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY,
                        enabled = name.isNotBlank() && keyword.isNotBlank() && parseMoneyEdit(targetAmount) != null &&
                                (initialAmount.isBlank() || parseMoneyEdit(initialAmount) != null)
                    ) { Text(stringResource(R.string.goal_add_button)) }
                }
            )
        }
    ) { paddingValues ->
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
            IconPicker(selectedIconName, onSelect = { selectedIconName = it })

            Spacer(modifier = Modifier.height(12.dp))
            ColorPicker(selectedColorIndex, onSelect = { selectedColorIndex = it })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun AddGoalScreenPreview() {
    MarleTheme {
        AddGoalScreenContent(
            navController = rememberNavController(),
            onAddGoal = { _, _, _, _, _, _ -> }
        )
    }
}
