package com.example.marle.feature.cashback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.presentation.CashbackViewModel
import com.example.marle.core.ui.cashbackCategoryLabel
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.AppSearchField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CategoryAvatar
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.EntityRow
import com.example.marle.core.ui.components.ModalCard
import com.example.marle.core.ui.components.ModalCardAction
import com.example.marle.core.ui.components.ModalHero
import com.example.marle.core.ui.haptics.LocalHaptics
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.data.CashbackCategory
import com.example.marle.core.ui.R as CoreUiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashbackCategoriesScreen(
    viewModel: CashbackViewModel,
    navController: NavController
) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    CashbackCategoriesScreenContent(
        categories = categories.orEmpty(),
        navController = navController,
        onDelete = { viewModel.deleteCategory(it.id) }
    )
}

/** Подписи собираются в composable-контексте; фильтр дальше работает с чистым списком. */
@Composable
private fun categoryLabels(categories: List<CashbackCategory>): List<Pair<CashbackCategory, String>> {
    val labeled = ArrayList<Pair<CashbackCategory, String>>(categories.size)
    for (category in categories) labeled += category to cashbackCategoryLabel(category)
    return labeled
}

/** `internal` — чтобы экранные тесты видели состояние без ViewModel и навигации. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CashbackCategoriesScreenContent(
    categories: List<CashbackCategory>,
    navController: NavController,
    onDelete: (CashbackCategory) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var pendingDeleteId by rememberSaveable { mutableLongStateOf(-1L) }
    val pendingDelete = categories.firstOrNull { it.id == pendingDeleteId }

    val labeled = categoryLabels(categories)
    val visible = labeled.filter { it.second.contains(query, ignoreCase = true) }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.cashback_categories_title),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            AppSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.cashback_categories_search_placeholder)
            )

            if (visible.isEmpty()) {
                EmptyState(
                    painter = painterResource(CoreUiR.drawable.empty_state),
                    title = stringResource(R.string.cashback_categories_empty_title),
                    description = stringResource(R.string.cashback_categories_empty_hint),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visible, key = { it.first.id }) { (category, label) ->
                        EntityRow(
                            avatar = { CategoryAvatar(category = category, size = 40.dp) },
                            title = label,
                            trailing = if (category.isCustom) {
                                {
                                    IconButton(onClick = { pendingDeleteId = category.id }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = stringResource(CoreUiR.string.delete),
                                            tint = FinanceTheme.colors.errorDefault
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            onClick = {
                                navController.navigate(Screen.EditCashbackCategory(category.id).route) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }
            }

            ButtonBar(
                primaryButton = {
                    Button(
                        onClick = {
                            navController.navigate(Screen.AddCashbackCategory.route) {
                                launchSingleTop = true
                            }
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY,
                        icon = {
                            AppIcon24(
                                Icons.Rounded.Add,
                                contentDescription = stringResource(CoreUiR.string.add)
                            )
                        }
                    ) { Text(stringResource(R.string.cashback_add_category)) }
                }
            )
        }
    }

    if (pendingDelete != null) {
        val haptics = LocalHaptics.current
        ModalCard(
            visible = true,
            onDismiss = { pendingDeleteId = -1L },
            title = stringResource(R.string.cashback_delete_category_title),
            description = stringResource(R.string.cashback_delete_category_message),
            heroImage = {
                ModalHero(
                    imageVector = Icons.Rounded.Delete,
                    backgroundColor = FinanceTheme.colors.errorSoft,
                    tint = FinanceTheme.colors.errorDefault
                )
            },
            primaryAction = ModalCardAction(
                text = stringResource(CoreUiR.string.delete),
                onClick = {
                    haptics.confirm()
                    pendingDeleteId = -1L
                    onDelete(pendingDelete)
                }
            ),
            secondaryAction = ModalCardAction(
                text = stringResource(CoreUiR.string.cancel),
                onClick = { pendingDeleteId = -1L }
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun CashbackCategoriesScreenPreview() {
    MarleTheme {
        CashbackCategoriesScreenContent(
            categories = listOf(
                CashbackCategory(id = 1, name = "Все траты", presetKey = "all"),
                CashbackCategory(id = 2, name = "Продукты", presetKey = "groceries"),
                CashbackCategory(id = 3, name = "Мой магазин", isCustom = true)
            ),
            navController = rememberNavController(),
            onDelete = {}
        )
    }
}
