package com.example.marle.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.R
import com.example.marle.navigation.Screen
import com.example.marle.ui.components.BackIcon
import com.example.marle.ui.components.BankAvatarStack
import com.example.marle.ui.components.BarCloud
import com.example.marle.ui.components.CustomNavigationBar
import com.example.marle.ui.theme.FinanceTheme
import com.example.marle.ui.theme.FinanceTypography
import com.example.marle.ui.theme.MarleTheme
import com.example.marle.ui.theme.mediumShadow
import com.example.marle.ui.tokens.Radius
import com.example.marle.ui.tokens.Spacing
import com.example.marle.utils.AvailableCardData
import com.example.marle.utils.CashbackGroup
import com.example.marle.utils.Currency
import com.example.marle.utils.LocalCurrency
import com.example.marle.utils.computeAvailableCard
import com.example.marle.utils.formatMoney
import com.example.marle.utils.getMonthNamePrepositional
import com.example.marle.utils.sortGroupsByBestPercent
import com.example.marle.viewmodels.CashbackViewModel
import com.example.marle.viewmodels.FinanceViewModel
import com.example.marle.viewmodels.SettingsViewModel
import java.time.LocalDate

// ponytail: цвета карточки — по моку Figma (Frame 205), токенов в палитре проекта нет;
// путь апгрейда: перенести в SemanticColors, когда дизайн-токены соберём в Figma
private val CardBackground = Color(0xFF1C1B20)
private val CardLabel = Color(0xFFB3B2B2)
private val CardValue = Color(0xFFFAFAFA)
private val CardIncome = Color(0xFFC9F938)
private val CardExpense = Color(0xFF6939F9)
private val CardTrack = Color(0x29FFFFFF) // 16% белый — заглушка полосы при нулевых оборотах

// ponytail: цвета чипса кешбэка — по моку Figma (Frame 206), в палитре такого серого нет;
// путь апгрейда: перенести в SemanticColors вместе с остальными цветами виджета
private val ChipBackground = Color(0xFFE6E6E6)
private val ChipText = Color(0xFF1C1C21)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewBetaScreen(
    navController: NavController,
    viewModel: FinanceViewModel,
    settingsViewModel: SettingsViewModel,
    cashbackViewModel: CashbackViewModel
) {
    val months by viewModel.allMonthsData.collectAsStateWithLifecycle()
    val masked by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
    val currency = LocalCurrency.current
    val today = remember { LocalDate.now() }
    val currentMonth = months?.firstOrNull { it.year == today.year && it.month == today.monthValue - 1 }
    val data = remember(currentMonth) {
        computeAvailableCard(
            income = currentMonth?.income ?: 0.0,
            expense = currentMonth?.expense ?: 0.0,
            today = today
        )
    }
    var perDayMode by rememberSaveable { mutableStateOf(false) }
    val cashbackGroups by cashbackViewModel.currentGroups.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.settings_beta),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        },
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(Spacing.md)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                OverviewAvailableCard(
                    data = data,
                    perDayMode = perDayMode,
                    masked = masked,
                    monthLabel = getMonthNamePrepositional(today.monthValue - 1),
                    currency = currency,
                    onToggleMode = { perDayMode = !perDayMode }
                )

                if (cashbackGroups != null) {
                    CashbackSection(
                        groups = cashbackGroups.orEmpty(),
                        onOpen = { navController.navigate(Screen.Cashback.route) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewAvailableCard(
    data: AvailableCardData,
    perDayMode: Boolean,
    masked: Boolean,
    monthLabel: String,
    currency: Currency,
    onToggleMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    val shown = if (perDayMode) data.perDay else data.available
    val label = if (perDayMode) {
        stringResource(R.string.overview_beta_available_per_day)
    } else {
        stringResource(R.string.overview_beta_available_in, monthLabel)
    }
    val shownText = if (masked) {
        stringResource(R.string.privacy_amount_placeholder)
    } else {
        formatMoney(shown, showSign = shown < 0, currency = currency)
    }
    val shownColor = if (!masked && shown < 0) FinanceTheme.colors.errorDefault else CardValue

    Column(
        modifier = modifier
            .fillMaxWidth()
            .mediumShadow(shape)
            .background(CardBackground, shape)
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(text = label, style = FinanceTypography.caption, color = CardLabel)
                Text(text = shownText, style = FinanceTypography.h2, color = shownColor)
            }
            // Plain-Box вместо IconButton: тот clip(CircleShape) срезал угловой кружок.
            // Тач-таргет 48dp заканчивается у угла (внутри карточки), кружок 24dp — в углу по моку.
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onToggleMode
                    ),
                contentAlignment = Alignment.TopEnd
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(CardValue.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Cached,
                        contentDescription = stringResource(R.string.overview_beta_toggle_mode),
                        tint = CardValue,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (data.incomeShare + data.expenseShare > 0f) {
                if (data.incomeShare > 0f) {
                    Box(
                        Modifier
                            .weight(data.incomeShare)
                            .fillMaxHeight()
                            .background(CardIncome, RoundedCornerShape(999.dp))
                    )
                }
                if (data.expenseShare > 0f) {
                    Box(
                        Modifier
                            .weight(data.expenseShare)
                            .fillMaxHeight()
                            .background(CardExpense, RoundedCornerShape(999.dp))
                    )
                }
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .background(CardTrack, RoundedCornerShape(999.dp))
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CardLegendItem(
                color = CardIncome,
                label = stringResource(R.string.income_title),
                amount = data.income,
                masked = masked,
                currency = currency,
                modifier = Modifier.weight(1f)
            )
            CardLegendItem(
                color = CardExpense,
                label = stringResource(R.string.expense_title),
                amount = data.expense,
                masked = masked,
                currency = currency,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CashbackSection(
    groups: List<CashbackGroup>,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onOpen
            ),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = stringResource(R.string.cashback_title),
            style = FinanceTypography.h3,
            color = FinanceTheme.colors.textDefault
        )
        if (groups.isEmpty()) {
            Text(
                text = stringResource(R.string.cashback_widget_empty),
                style = FinanceTypography.body2,
                color = FinanceTheme.colors.textSoft
            )
        } else {
            BarCloud {
                sortGroupsByBestPercent(groups).forEach { group ->
                    CashbackChip(group = group)
                }
            }
        }
    }
}

@Composable
private fun CashbackChip(group: CashbackGroup, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.md))
            .background(ChipBackground)
            .padding(start = Spacing.ms, end = Spacing.sm, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        Text(
            text = cashbackCategoryLabel(group.category),
            style = FinanceTypography.caption,
            color = ChipText
        )
        BankAvatarStack(
            banks = group.banks.map { it.bank },
            size = 20.dp,
            overlap = 8.dp,
            maxAvatars = 3
        )
    }
}

@Composable
private fun CardLegendItem(
    color: Color,
    label: String,
    amount: Double,
    masked: Boolean,
    currency: Currency,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .background(color, CircleShape)
            )
            Text(text = label, style = FinanceTypography.caption, color = CardLabel)
        }
        Text(
            text = if (masked) stringResource(R.string.privacy_amount_placeholder)
            else formatMoney(amount, currency = currency),
            style = FinanceTypography.body2,
            color = CardValue
        )
    }
}

@Preview
@Composable
private fun OverviewAvailableCardPreview() {
    MarleTheme {
        OverviewAvailableCard(
            data = AvailableCardData(
                income = 120301.8,
                expense = 70000.0,
                available = 50301.8,
                daysLeft = 14,
                perDay = 3593.0,
                incomeShare = 0.63f,
                expenseShare = 0.37f
            ),
            perDayMode = false,
            masked = false,
            monthLabel = "сентябре",
            currency = Currency.DEFAULT,
            onToggleMode = {}
        )
    }
}
