package com.example.marle.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.R
import com.example.marle.data.CashbackCategory
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.ui.components.AddIcon
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BankAvatarStack
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.Segment
import com.example.marle.core.ui.components.SegmentedControl
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.utils.CashbackGroup
import com.example.marle.utils.formatPercent
import com.example.marle.core.presentation.CashbackViewModel

@Composable
fun CashbackScreen(
    navController: NavController,
    viewModel: CashbackViewModel
) {
    val groups = viewModel.selectedGroups.collectAsStateWithLifecycle().value
    val monthOffset = viewModel.monthOffset.collectAsStateWithLifecycle().value

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.cashback_title),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() },
                rightIcon1 = { AddIcon() },
                rightAction1 = { navController.navigate(Screen.AddCashback.route) }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            SegmentedControl(
                segments = listOf(
                    Segment(label = stringResource(R.string.cashback_tab_current)),
                    Segment(label = stringResource(R.string.cashback_tab_next))
                ),
                selectedIndex = monthOffset,
                onSelect = viewModel::selectMonth,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.md, vertical = Spacing.ms)
            )

            CashbackGroupList(
                groups = groups,
                onAdd = { navController.navigate(Screen.AddCashback.route) }
            )
        }
    }
}

@Composable
private fun CashbackGroupList(groups: List<CashbackGroup>?, onAdd: () -> Unit) {
    when {
        groups == null -> Unit
        groups.isEmpty() -> EmptyState(
            title = stringResource(R.string.cashback_empty_title),
            description = stringResource(R.string.cashback_empty_description),
            buttonText = stringResource(R.string.cashback_add_button),
            onButtonClick = onAdd,
            modifier = Modifier.fillMaxSize()
        )
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Spacing.md,
                top = 24.dp,
                end = Spacing.md,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            items(groups, key = { it.category.id }) { group ->
                CashbackCategoryCard(group = group)
            }
        }
    }
}

@Composable
private fun CashbackCategoryCard(group: CashbackGroup, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.lg))
            .background(FinanceTheme.colors.backgroundSurface01)
            .padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.ms)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = cashbackCategoryLabel(group.category),
                style = FinanceTypography.h5,
                color = FinanceTheme.colors.textDefault
            )
            Text(
                text = group.banks.joinToString(", ") { "${it.bank.name} ${formatPercent(it.percent)}" },
                style = FinanceTypography.caption,
                color = FinanceTheme.colors.textSoft
            )
        }
        BankAvatarStack(
            banks = group.banks.map { it.bank },
            size = 40.dp,
            overlap = 16.dp,
            maxAvatars = 4
        )
    }
}

/** Имя категории: у преднастроенной — локализованное по `presetKey`, у своей — как ввёл пользователь. */
@Composable
internal fun cashbackCategoryLabel(category: CashbackCategory): String {
    val resId = when (category.presetKey) {
        "groceries" -> R.string.cashback_category_groceries
        "restaurants" -> R.string.cashback_category_restaurants
        "beauty" -> R.string.cashback_category_beauty
        "medicine" -> R.string.cashback_category_medicine
        "sport" -> R.string.cashback_category_sport
        "transport" -> R.string.cashback_category_transport
        "fuel" -> R.string.cashback_category_fuel
        "clothes" -> R.string.cashback_category_clothes
        "electronics" -> R.string.cashback_category_electronics
        "travel" -> R.string.cashback_category_travel
        "all" -> R.string.cashback_category_all
        else -> null
    }
    return resId?.let { stringResource(it) } ?: category.name
}
