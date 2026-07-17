package com.example.financetrackercompose.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.compose.ui.res.painterResource
import com.example.financetrackercompose.R
import com.example.financetrackercompose.components.BackIcon
import com.example.financetrackercompose.components.Button
import com.example.financetrackercompose.components.ButtonBar
import com.example.financetrackercompose.components.ButtonSize
import com.example.financetrackercompose.components.ButtonVariant
import com.example.financetrackercompose.components.EmptyState
import com.example.financetrackercompose.components.CustomNavigationBar
import com.example.financetrackercompose.components.SwipeButtonLayoutBase
import com.example.financetrackercompose.components.rememberSwipeState
import com.example.financetrackercompose.components.UniversalCell
import com.example.financetrackercompose.data.availableColors
import com.example.financetrackercompose.data.availableIcons
import com.example.financetrackercompose.data.availableIconsByName
import com.example.financetrackercompose.ui.theme.ElevationLevel
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.elevationShadow
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetrackercompose.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    navController: NavController,
    viewModel: CategoriesViewModel
) {
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()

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
            val allCategories = remember(incomeCategories, expenseCategories) {
                incomeCategories + expenseCategories
            }

            if (allCategories.isEmpty()) {
                EmptyState(
                    painter = painterResource(R.drawable.empty_state),
                    title = stringResource(R.string.category_no_categories),
                    description = stringResource(R.string.category_empty_hint),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            } else {
                val swipeState = rememberSwipeState()
                LazyColumn(
                    modifier = Modifier.weight(1f),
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
                            SwipeButtonLayoutBase(
                                swipeKey = category.id,
                                swipeState = swipeState,
                                onEdit = { navController.navigate(Screen.EditCategory(category.id).route) { launchSingleTop = true } },
                                onDelete = if (category.isDefault) null else ({ viewModel.deleteCategory(category) }),
                            ) {
                                UniversalCell(
                                    icon = {
                                        Icon(
                                            imageVector = catIcon?.icon ?: Icons.Default.Category,
                                            contentDescription = category.name,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    iconBackground = catColor,
                                    title = category.name,
                                    subtitle = category.keywords.takeIf { it.isNotBlank() },
                                    value = "",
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
                        icon = { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add), modifier = Modifier.size(20.dp)) }
                    )                     { Text(stringResource(R.string.category_add_button)) }
                }
            )
        }
    }

}