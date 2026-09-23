package com.example.financetrackercompose.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.financetrackercompose.R
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.ui.components.AppIcon24
import com.example.financetrackercompose.ui.components.BackIcon
import com.example.financetrackercompose.ui.components.Button
import com.example.financetrackercompose.ui.components.ButtonBar
import com.example.financetrackercompose.ui.components.ButtonSize
import com.example.financetrackercompose.ui.components.ButtonVariant
import com.example.financetrackercompose.ui.components.EmptyState
import com.example.financetrackercompose.ui.components.LoadingBlock
import com.example.financetrackercompose.ui.components.PullToRefresh
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.components.UniversalCell
import com.example.financetrackercompose.data.availableColors
import com.example.financetrackercompose.data.availableIcons
import com.example.financetrackercompose.data.availableIconsByName
import com.example.financetrackercompose.ui.theme.ElevationLevel
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.elevationShadow
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetrackercompose.navigation.Screen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoriesScreenContent(
    navController: NavController,
    expenseCategories: List<Category>?,
    incomeCategories: List<Category>?
) {

    var isRefreshing by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.nav_categories),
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
                    painter = painterResource(R.drawable.empty_state),
                    title = stringResource(R.string.category_no_categories),
                    description = stringResource(R.string.category_empty_hint),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            } else {
                PullToRefresh(
                    modifier = Modifier.weight(1f),
                    isRefreshing = isRefreshing,
                    onRefresh = { scope.launch { isRefreshing = true; delay(600); isRefreshing = false } }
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
                                                imageVector = catIcon?.icon ?: Icons.Default.Category,
                                                contentDescription = category.name,
                                                tint = Color.White
                                            )
                                        },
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
                        icon = { AppIcon24(Icons.Default.Add, contentDescription = stringResource(R.string.add)) }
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
    FinanceTrackerTheme {
        val navController = rememberNavController()
        CategoriesScreenContent(
            navController = navController,
            expenseCategories = listOf(
                Category(id = 1, name = "РџСЂРѕРґСѓРєС‚С‹", keywords = "РјР°РіРЅРёС‚,РїСЏС‚РµСЂРѕС‡РєР°", type = TransactionType.EXPENSE, colorIndex = 0),
                Category(id = 2, name = "РўСЂР°РЅСЃРїРѕСЂС‚", keywords = "РјРµС‚СЂРѕ,С‚Р°РєСЃРё", type = TransactionType.EXPENSE, colorIndex = 1),
                Category(id = 3, name = "Р Р°Р·РІР»РµС‡РµРЅРёСЏ", keywords = "РєРёРЅРѕ,РёРіСЂС‹", type = TransactionType.EXPENSE, colorIndex = 2)
            ),
            incomeCategories = listOf(
                Category(id = 4, name = "Р—Р°СЂРїР»Р°С‚Р°", keywords = "РѕРєР»Р°Рґ,Р°РІР°РЅСЃ", type = TransactionType.INCOME, colorIndex = 3)
            )
        )
    }
}
