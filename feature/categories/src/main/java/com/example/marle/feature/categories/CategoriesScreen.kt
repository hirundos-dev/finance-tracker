package com.example.marle.feature.categories

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.res.painterResource
import com.example.marle.data.Category
import com.example.marle.data.TransactionType
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.LoadingBlock
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.UniversalCell
import com.example.marle.core.ui.availableColors
import com.example.marle.core.ui.availableIcons
import com.example.marle.core.ui.availableIconsByName
import com.example.marle.core.ui.components.rememberVisualImageModel
import com.example.marle.core.designsystem.theme.ElevationLevel
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.elevationShadow
import com.example.marle.core.presentation.CategoriesViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.ui.R as CoreUiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    navController: NavController,
    viewModel: CategoriesViewModel
) {
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()
    CategoriesScreenContent(
        navController = navController,
        expenseCategories = expenseCategories,
        incomeCategories = incomeCategories
    )
}

/** `internal` — чтобы экранные тесты видели состояние без ViewModel и навигации. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategoriesScreenContent(
    navController: NavController,
    expenseCategories: List<Category>?,
    incomeCategories: List<Category>?
) {

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(CoreUiR.string.nav_categories),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val inc = incomeCategories
            val exp = expenseCategories
            val allCategories = remember(inc, exp) {
                if (inc == null || exp == null) null
                else inc + exp
            }

            if (allCategories == null) {
                LoadingBlock(modifier = Modifier.weight(1f).fillMaxWidth())
            } else if (allCategories.isEmpty()) {
                EmptyState(
                    painter = painterResource(CoreUiR.drawable.empty_state),
                    title = stringResource(R.string.category_no_categories),
                    description = stringResource(R.string.category_empty_hint),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            } else {
                Box(
                    modifier = Modifier.weight(1f)
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        items(allCategories, key = { it.id }, contentType = { "category" }) { category ->
                            val catColor = if (category.colorIndex < availableColors.size)
                                availableColors[category.colorIndex]
                            else availableColors[0]
                            val catIcon = availableIconsByName[category.iconName]

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
                            ) {
                                UniversalCell(
                                        icon = {
                                            AppIcon24(
                                                imageVector = catIcon?.icon ?: Icons.Rounded.Category,
                                                contentDescription = category.name,
                                                tint = Color.White
                                            )
                                        },
                                        imageModel = rememberVisualImageModel(category.imagePath),
                                        iconBackground = catColor,
                                        title = category.name,
                                        subtitle = category.keywords.takeIf { it.isNotBlank() },
                                        value = "",
                                        onClick = { navController.navigate(Screen.EditCategory(category.id).route) { launchSingleTop = true } },
                                    )
                            }
                        }
                    }
                }
            }

            ButtonBar(
                primaryButton = {
                    Button(
                        onClick = { navController.navigate(Screen.AddCategory.route) { launchSingleTop = true } },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY,
                        icon = { AppIcon24(Icons.Rounded.Add, contentDescription = stringResource(CoreUiR.string.add)) }
                    )                     { Text(stringResource(R.string.category_add_button)) }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun CategoriesScreenPreview() {
    MarleTheme {
        val navController = rememberNavController()
        CategoriesScreenContent(
            navController = navController,
            expenseCategories = listOf(
                Category(id = 1, name = "Продукты", keywords = "магнит,пятерочка", type = TransactionType.EXPENSE, colorIndex = 0),
                Category(id = 2, name = "Транспорт", keywords = "метро,такси", type = TransactionType.EXPENSE, colorIndex = 1),
                Category(id = 3, name = "Развлечения", keywords = "кино,игры", type = TransactionType.EXPENSE, colorIndex = 2)
            ),
            incomeCategories = listOf(
                Category(id = 4, name = "Зарплата", keywords = "оклад,аванс", type = TransactionType.INCOME, colorIndex = 3)
            )
        )
    }
}
