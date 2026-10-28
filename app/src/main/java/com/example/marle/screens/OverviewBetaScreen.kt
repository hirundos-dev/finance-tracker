package com.example.marle.screens

import com.example.marle.core.ui.cashbackCategoryLabel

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cached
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.R
import com.example.marle.data.Bank
import com.example.marle.data.CashbackCategory
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.CategoryAvatarRow
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.OnestFont
import com.example.marle.core.designsystem.theme.mediumShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.common.AvailableCardData
import com.example.marle.utils.BankPercent
import com.example.marle.utils.CashbackGroup
import com.example.marle.utils.CashbackSummary
import com.example.marle.core.common.Currency
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.utils.MonthNames
import com.example.marle.utils.buildCashbackSummary
import com.example.marle.core.common.computeAvailableCard
import com.example.marle.core.common.formatMoney
import com.example.marle.utils.formatPercent
import com.example.marle.utils.getMonthNamePrepositional
import com.example.marle.utils.sortGroupsByBestPercent
import com.example.marle.core.presentation.CashbackViewModel
import com.example.marle.core.presentation.FinanceViewModel
import com.example.marle.feature.settings.SettingsViewModel
import java.time.LocalDate
import com.example.marle.core.ui.R as CoreUiR

// ponytail: цвета карточки — по моку Figma (Frame 205), токенов в палитре проекта нет;
// путь апгрейда: перенести в SemanticColors, когда дизайн-токены соберём в Figma
private val CardBackground = Color(0xFF1C1B20)
private val CardLabel = Color(0xFFB3B2B2)
private val CardValue = Color(0xFFFAFAFA)
private val CardIncome = Color(0xFFC9F938)
private val CardExpense = Color(0xFF6939F9)
private val CardTrack = Color(0x29FFFFFF) // 16% белый — заглушка полосы при нулевых оборотах

// ponytail: цвета виджета кешбэка — по моку Figma (Frame 206), в палитре проекта таких нет;
// путь апгрейда: перенести в SemanticColors вместе с остальными цветами виджета
private val CashbackTitleText = Color(0xFF35373B)
private val CashbackSummaryText = Color(0xFFB3B2B2)
private val CashbackCategoriesText = Color(0xFF5F5E61)

// 12px в типографике проекта нет — стиль только для строки категорий этого виджета
private val CashbackCategoriesTextStyle = TextStyle(
    fontFamily = OnestFont,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp
)

/**
 * Сколько кружков помещается в ряд виджета вместе с бейджем «+N»:
 * внутри карточки 296dp, кружок 40dp с нахлёстом 8 → шаг 32dp, `32 × 9 − 8 = 280 ≤ 296`.
 */
private const val CashbackMaxAvatars = 9

/**
 * Высота карточки кешбэка — из макета (`Frame 206`: 328×176). Держим её постоянной,
 * чтобы блок не «прыгал» при смене числа категорий: две строки списка дают ровно 176dp,
 * одна строка — на 16dp меньше, поэтому задаётся минимум, а не фиксированная высота
 * (при увеличенном системном шрифте текст не должен обрезаться).
 */
private val CashbackWidgetMinHeight = 176.dp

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
    // Название месяца берём из ресурсов языка приложения, а не из локали системы.
    val context = LocalContext.current
    val monthNames = remember(context) { MonthNames.from(context.resources) }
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
                title = stringResource(CoreUiR.string.settings_beta),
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
                    monthLabel = getMonthNamePrepositional(today.monthValue - 1, monthNames),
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
        stringResource(CoreUiR.string.privacy_amount_placeholder)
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
                        imageVector = Icons.Rounded.Cached,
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
    if (groups.isEmpty()) {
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
                text = stringResource(CoreUiR.string.cashback_title),
                style = FinanceTypography.h3,
                color = FinanceTheme.colors.textDefault
            )
            Text(
                text = stringResource(R.string.cashback_widget_empty),
                style = FinanceTypography.body2,
                color = FinanceTheme.colors.textSoft
            )
        }
        return
    }
    CashbackWidgetCard(groups = groups, onOpen = onOpen, modifier = modifier)
}

/**
 * Виджет кешбэка на обзоре (Figma `Frame 206`): белая карточка с заголовком,
 * сводкой, рядом иконок категорий и списком категорий в две строки.
 * Высота постоянна при любом числе категорий — в ряд помещается ограниченное их число,
 * остаток показывается кружком «+N».
 */
@Composable
private fun CashbackWidgetCard(
    groups: List<CashbackGroup>,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(Radius.btn)
    val sorted = remember(groups) { sortGroupsByBestPercent(groups) }
    val summary = remember(groups) { buildCashbackSummary(groups) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CashbackWidgetMinHeight)
            .mediumShadow(shape)
            .background(FinanceTheme.colors.backgroundSurface01, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onOpen
            )
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = stringResource(R.string.cashback_widget_title),
                style = FinanceTypography.h3,
                color = CashbackTitleText
            )
            Text(
                text = cashbackSummaryText(summary),
                style = FinanceTypography.caption,
                color = CashbackSummaryText
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            CategoryAvatarRow(
                categories = sorted.map { it.category },
                size = 40.dp,
                overlap = 8.dp,
                maxSlots = CashbackMaxAvatars
            )
            val categoryNames = sorted.map { cashbackCategoryLabel(it.category) }
            Text(
                text = categoryNames.joinToString(", "),
                style = CashbackCategoriesTextStyle,
                color = CashbackCategoriesText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Сводка виджета: «8 вариантов · 4 банка · 1 – 5%». */
@Composable
private fun cashbackSummaryText(summary: CashbackSummary): String {
    val categories = pluralStringResource(
        R.plurals.cashback_widget_categories, summary.categoryCount, summary.categoryCount
    )
    val banks = pluralStringResource(
        R.plurals.cashback_widget_banks, summary.bankCount, summary.bankCount
    )
    // В карточку попадаем только с непустым списком, поэтому разброс всегда определён.
    val min = summary.minPercent
    val max = summary.maxPercent
    val range = if (min != null && max != null && min == max) {
        formatPercent(min)
    } else {
        stringResource(
            R.string.cashback_widget_range,
            formatPercent(min ?: 0.0),
            formatPercent(max ?: 0.0)
        )
    }
    return stringResource(R.string.cashback_widget_summary, categories, banks, range)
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
            text = if (masked) stringResource(CoreUiR.string.privacy_amount_placeholder)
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

@Preview(name = "Кешбэк — 11 категорий", showBackground = true)
@Composable
private fun CashbackWidgetCardPreview() {
    val categories = listOf(
        "Продукты", "Рестораны и кафе", "Красота", "Медицина", "Спорттовары",
        "Транспорт", "АЗС", "Одежда и обувь", "Электроника", "Путешествия", "Все траты"
    )
    val groups = categories.mapIndexed { index, name ->
        CashbackGroup(
            category = CashbackCategory(
                id = (index + 1).toLong(),
                name = name,
                presetKey = ""
            ),
            banks = listOf(
                BankPercent(Bank(id = 1, name = "Сбербанк"), percent = 1.0 + index * 0.5)
            )
        )
    }
    MarleTheme {
        CashbackWidgetCard(groups = groups, onOpen = {})
    }
}

@Preview(name = "Кешбэк — 3 категории", showBackground = true)
@Composable
private fun CashbackWidgetCardShortPreview() {
    val groups = listOf("Продукты", "Транспорт", "Путешествия").mapIndexed { index, name ->
        CashbackGroup(
            category = CashbackCategory(id = (index + 1).toLong(), name = name, presetKey = ""),
            banks = listOf(BankPercent(Bank(id = 1, name = "Сбербанк"), percent = 5.0))
        )
    }
    MarleTheme {
        CashbackWidgetCard(groups = groups, onOpen = {})
    }
}
