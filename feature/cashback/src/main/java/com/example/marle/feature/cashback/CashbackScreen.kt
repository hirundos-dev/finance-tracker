package com.example.marle.feature.cashback

import com.example.marle.core.ui.cashbackCategoryLabel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.core.ui.R as CoreUiR
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.ui.components.AddIcon
import com.example.marle.core.ui.components.AppHeaderH1
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BankAvatarStack
import com.example.marle.core.ui.components.CategoryAvatar
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.Segment
import com.example.marle.core.ui.components.SegmentedControl
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.utils.CashbackBankPill
import com.example.marle.utils.CashbackGroup
import com.example.marle.utils.buildBankPills
import com.example.marle.utils.formatPercent
import com.example.marle.utils.sortGroupsByBestPercent
import com.example.marle.core.presentation.CashbackViewModel

@Composable
fun CashbackScreen(
    navController: NavController,
    viewModel: CashbackViewModel
) {
    val groups by viewModel.selectedGroups.collectAsStateWithLifecycle()
    val monthOffset by viewModel.monthOffset.collectAsStateWithLifecycle()
    val onAdd = { navController.navigate(Screen.AddCashback.route) }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = null,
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
            Column(
                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                AppHeaderH1(
                    title = stringResource(CoreUiR.string.cashback_title),
                    trailingIcon = { AddIcon() },
                    onTrailingClick = onAdd
                )
                SegmentedControl(
                    segments = listOf(
                        Segment(label = stringResource(R.string.cashback_tab_current)),
                        Segment(label = stringResource(R.string.cashback_tab_next))
                    ),
                    selectedIndex = monthOffset,
                    onSelect = viewModel::selectMonth,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            CashbackGroupList(groups = groups, onAdd = onAdd)
        }
    }
}

@Composable
private fun CashbackGroupList(groups: List<CashbackGroup>?, onAdd: () -> Unit) {
    when {
        groups == null -> Unit
        groups.isEmpty() -> EmptyState(
            painter = painterResource(CoreUiR.drawable.empty_state),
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
                top = Spacing.lg,
                end = Spacing.md,
                bottom = Spacing.lg
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            // Самая выгодная категория — сверху, как в макете «сортировка по высокому проценту».
            items(sortGroupsByBestPercent(groups), key = { it.category.id }) { group ->
                CashbackCategoryCard(group = group)
            }
        }
    }
}

@Composable
internal fun CashbackCategoryCard(group: CashbackGroup, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(Radius.lg)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 66.dp)
            .figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)
            .clip(shape)
            .background(FinanceTheme.colors.backgroundElevated01)
            .padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        CategoryAvatar(category = group.category, size = 40.dp)
        Text(
            text = cashbackCategoryLabel(group.category),
            style = FinanceTypography.h5,
            color = FinanceTheme.colors.textDefault,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        BankPillRow(pills = buildBankPills(group.banks))
    }
}

/** Банки с равным процентом — одна пилюля, с разным — отдельные пилюли по убыванию процента. */
@Composable
private fun BankPillRow(pills: List<CashbackBankPill>) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        pills.forEach { pill -> BankPill(pill = pill) }
    }
}

@Composable
private fun BankPill(pill: CashbackBankPill) {
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(Radius.full))
            .background(FinanceTheme.colors.backgroundSurface02)
            .border(
                width = 1.dp,
                color = FinanceTheme.colors.alphaWhiteSoft,
                shape = RoundedCornerShape(Radius.full)
            )
            .padding(horizontal = Spacing.xs + 2.dp, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        BankAvatarStack(
            banks = pill.banks,
            size = 24.dp,
            overlap = 8.dp,
            maxAvatars = pill.banks.size
        )
        Text(
            text = formatPercent(pill.percent),
            style = FinanceTypography.h6,
            color = FinanceTheme.colors.textDefault,
            maxLines = 1
        )
    }
}
