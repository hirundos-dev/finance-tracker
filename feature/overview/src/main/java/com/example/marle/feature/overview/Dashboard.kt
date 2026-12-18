package com.example.marle.feature.overview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.res.painterResource
import com.example.marle.core.ui.components.AppHeaderH3
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.LoadingBlock
import com.example.marle.core.ui.components.MaskedAmountText
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.DonutChart
import com.example.marle.core.ui.components.GoalsIcon
import com.example.marle.core.ui.components.HistoryIcon
import com.example.marle.core.ui.components.Segment
import com.example.marle.core.ui.components.SegmentedControl
import com.example.marle.core.ui.components.UniversalCell
import com.example.marle.data.CategoryExpense
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import com.example.marle.core.ui.availableIconsByName
import com.example.marle.core.ui.getCategoryIcon
import com.example.marle.core.ui.CategoryVisuals
import com.example.marle.core.ui.rememberCategoryVisuals
import com.example.marle.core.ui.components.rememberVisualImageModel
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.categoryColors
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.utils.MonthNames
import com.example.marle.core.common.formatMoney
import com.example.marle.utils.monthOrYearLabel
import com.example.marle.core.presentation.FinanceViewModel
import com.example.marle.core.presentation.MonthData
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Stable
import com.example.marle.core.ui.navigation.Screen
import android.net.Uri
import com.example.marle.core.ui.R as CoreUiR

@Stable
private data class CategoryItemDisplay(
    val cat: CategoryExpense,
    val catIcon: com.example.marle.core.ui.IconOption?,
    val percentage: Int,
    val formattedValue: String
)

@Composable
private fun categorySliceColor(cat: CategoryExpense): Color =
    if (cat.colorIndex == CategoryExpense.UNRESOLVED_COLOR_INDEX) {
        if (cat.amountMinor < 0) FinanceTheme.colors.errorDefault else FinanceTheme.colors.successDefault
    } else {
        categoryColors(cat.colorIndex).second
    }

@Composable
private fun categoryIconColors(cat: CategoryExpense): Pair<Color, Color> =
    if (cat.colorIndex == CategoryExpense.UNRESOLVED_COLOR_INDEX) {
        val background = if (cat.amountMinor < 0) FinanceTheme.colors.errorDefault
        else FinanceTheme.colors.successDefault
        background to FinanceTheme.colors.staticLight
    } else {
        categoryColors(cat.colorIndex)
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Dashboard(
    viewModel: FinanceViewModel,
    privacyHideEnabled: Boolean,
    privacyHidden: Boolean,
    navController: NavController
) {
    val monthSummaryList by viewModel.allMonthsDisplayData.collectAsStateWithLifecycle()
    val yearSummaryList by viewModel.allYearsDisplayData.collectAsStateWithLifecycle()

    val masked = privacyHideEnabled && privacyHidden

    val recentTransactions by viewModel.recentTransactions.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val categoryVisuals = rememberCategoryVisuals(categories, null)

    DashboardContent(
        masked = masked,
        monthSummaryList = monthSummaryList,
        yearSummaryList = yearSummaryList,
        recentTransactions = recentTransactions,
        categoryVisuals = categoryVisuals,
        navController = navController
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardContent(
    masked: Boolean,
    monthSummaryList: List<MonthData>?,
    yearSummaryList: List<MonthData>?,
    recentTransactions: List<Transaction>? = null,
    categoryVisuals: CategoryVisuals = CategoryVisuals(emptyMap(), emptyMap()),
    navController: NavController
) {
    // Названия месяцев берём из ресурсов языка приложения, а не из локали системы.
    val context = LocalContext.current
    val monthNames = remember(context) { MonthNames.from(context.resources) }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val isYearMode = selectedTab == 1
    val activeData = if (isYearMode) yearSummaryList.orEmpty() else monthSummaryList.orEmpty()

    key(selectedTab) {
        val pagerState = rememberPagerState(
            initialPage = 0,
            pageCount = { activeData.size }
        )

        var autoScrolled by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(activeData) {
            if (!autoScrolled && activeData.isNotEmpty()) {
                pagerState.scrollToPage(activeData.size - 1)
                autoScrolled = true
            }
        }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top),
        topBar = {
            CustomNavigationBar(
                title = stringResource(CoreUiR.string.nav_overview),
                rightIcon1 = { HistoryIcon() },
                rightAction1 = {
                    navController.navigate(Screen.History.route) { launchSingleTop = true }
                },
                rightIcon2 = { GoalsIcon() },
                rightAction2 = {
                    navController.navigate(Screen.Goals.route) { launchSingleTop = true }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (monthSummaryList == null) {
                    LoadingBlock(modifier = Modifier.fillMaxSize())
                } else if (activeData.isEmpty()) {
                    EmptyState(
                        painter = painterResource(CoreUiR.drawable.empty_state),
                        title = stringResource(R.string.no_transactions_short),
                        description = stringResource(R.string.add_first_transaction),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val currentData = activeData[pagerState.currentPage]
                    val currency = LocalCurrency.current
                    val formattedExpense = remember(currentData.expenseMinor, currency) { formatMoney(currentData.expenseMinor, currency = currency) }

                    // Total expense for the month
                    MaskedAmountText(
                        text = formattedExpense,
                        masked = masked,
                        style = FinanceTypography.h1,
                        color = FinanceTheme.colors.textDefault,
                        modifier = Modifier.fillMaxWidth(),
                        blurRadius = 12.dp
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = stringResource(R.string.expenses_title),
                        style = FinanceTypography.label2_strong,
                        color = FinanceTheme.colors.textSoft,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Pie chart вЂ” swipeable monthly/yearly view
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        userScrollEnabled = true,
                        beyondViewportPageCount = 1
                    ) { page ->
                        val data = activeData[page]
                        if (data.incomeMinor > 0 || data.expenseMinor > 0) {
                            val totalMinor = data.incomeMinor + data.expenseMinor
                            val slices = data.categories
                                .filter { it.amountMinor != 0L }
                                .map {
                                    categorySliceColor(it) to
                                        (kotlin.math.abs(it.amountMinor).toDouble() / totalMinor).toFloat()
                                }
                            DonutChart(
                                label = remember(data.month, data.year, monthNames) {
                                    monthOrYearLabel(data.month, data.year, monthNames)
                                },
                                slices = slices,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    SegmentedControl(
                        segments = listOf(
                            Segment(label = stringResource(R.string.tab_months)),
                            Segment(label = stringResource(R.string.tab_years))
                        ),
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it }
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Category list
                    AppHeaderH3(title = stringResource(CoreUiR.string.categories_title))

                    Spacer(modifier = Modifier.height(16.dp))

                    MonthCategoriesList(
                        data = currentData,
                        masked = masked,
                        navController = navController
                    )

                    // Блок «Недавние операции» — глобальный, не привязан к месяцу в пагере.
                    // При null (загрузка) и пустом списке не рисуем: на экране уже есть
                    // EmptyState для случая «операций вообще нет».
                    val recent = recentTransactions
                    if (recent != null && recent.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(24.dp))

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .figmaShadow(shape = RoundedCornerShape(Radius.xl), style = FigmaShadowStyle.SHADOW_1),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
                        ) {
                            // Горизонтальный отступ — только у шапки. У строк ниже своя
                            // вставка по горизонтали уже есть в UniversalCell (startPadding),
                            // и обёртка добавляла бы вторую: строки уезжали на 16dp вправо
                            // относительно блока категорий. Вертикаль: 16 сверху под заголовок,
                            // 4 снизу — от нижнего края иконки до края карточки выходит 12 + 4 = 16.
                            Column(
                                modifier = Modifier.padding(
                                    top = Spacing.md,
                                    bottom = Spacing.xs
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = Spacing.md),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.recent_operations_title),
                                        style = FinanceTypography.h3,
                                        color = FinanceTheme.colors.textDefault,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = stringResource(R.string.show_all),
                                        style = FinanceTypography.label2_strong,
                                        color = FinanceTheme.colors.brandDefault,
                                        modifier = Modifier.clickable(
                                            role = Role.Button,
                                            onClick = {
                                                navController.navigate(Screen.History.route) { launchSingleTop = true }
                                            }
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.height(Spacing.md))

                                recent.forEach { transaction ->
                                    val formattedValue = if (transaction.type == TransactionType.INCOME) {
                                        formatMoney(transaction.amountMinor, showSign = true, currency = LocalCurrency.current)
                                    } else {
                                        formatMoney(-transaction.amountMinor, showSign = true, currency = LocalCurrency.current)
                                    }
                                    val valueColor = if (transaction.type == TransactionType.INCOME) {
                                        FinanceTheme.colors.successDefault
                                    } else {
                                        FinanceTheme.colors.textDefault
                                    }
                                    val maskedValue = @Composable {
                                        MaskedAmountText(
                                            text = formattedValue,
                                            masked = true,
                                            style = FinanceTypography.label1_strong,
                                            color = valueColor,
                                            blurRadius = 8.dp
                                        )
                                    }
                                    val recentBackground = categoryVisuals.colorMap[transaction.category]
                                        ?: FinanceTheme.colors.brandMuted
                                    val recentForeground = categoryVisuals.foregroundMap[transaction.category]
                                        ?: FinanceTheme.colors.brandHard

                                    UniversalCell(
                                        icon = {
                                            AppIcon24(
                                                imageVector = categoryVisuals.iconMap[transaction.category]
                                                    ?: getCategoryIcon(transaction.category),
                                                contentDescription = transaction.category,
                                                tint = recentForeground
                                            )
                                        },
                                        imageModel = rememberVisualImageModel(
                                            categoryVisuals.imagePathMap[transaction.category]
                                        ),
                                        iconBackground = recentBackground,
                                        title = transaction.note.ifEmpty { transaction.category },
                                        subtitle = transaction.category,
                                        value = formattedValue,
                                        valueColor = valueColor,
                                        valueContent = if (masked) maskedValue else null,
                                        onClick = {
                                            navController.navigate(Screen.EditTransaction(transaction.id).route) {
                                                launchSingleTop = true
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun MonthCategoriesList(
    data: MonthData,
    masked: Boolean,
    navController: NavController
) {
    val categories = data.categories
    val hasData = data.incomeMinor > 0 || data.expenseMinor > 0

    if (!hasData) {
        EmptyState(
            painter = painterResource(CoreUiR.drawable.empty_state),
            title = stringResource(R.string.no_transactions_short),
            description = stringResource(R.string.add_first_transaction),
            modifier = Modifier.fillMaxWidth().padding(32.dp)
        )
    } else {
        Column {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .figmaShadow(shape = RoundedCornerShape(Radius.xl), style = FigmaShadowStyle.SHADOW_1),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
            ) {
                Column(Modifier.padding(vertical = 4.dp)) {
                    val totalTransactions = data.categories.sumOf { it.count }
                    val totalAmountMinor = data.incomeMinor + data.expenseMinor

                    val currency = LocalCurrency.current
                    val categoryItems = remember(data, currency) {
                        data.categories.map { cat ->
                            val catIcon = availableIconsByName[cat.iconName]
                            val percentage = if (totalAmountMinor > 0) (kotlin.math.abs(cat.amountMinor) * 100 / totalAmountMinor).toInt() else 0
                            val formattedValue = formatMoney(cat.amountMinor, currency = currency)
                            CategoryItemDisplay(cat, catIcon, percentage, formattedValue)
                        }
                    }

                    categoryItems.forEach { item ->
                        val maskedValue = @Composable {
                            MaskedAmountText(
                                text = item.formattedValue,
                                masked = masked,
                                style = FinanceTypography.label1_strong,
                                color = if (item.cat.amountMinor >= 0) FinanceTheme.colors.successDefault
                                    else FinanceTheme.colors.textDefault,
                                blurRadius = 8.dp
                            )
                        }
                        val (iconBackground, iconForeground) = categoryIconColors(item.cat)
                        UniversalCell(
                            icon = {
                                AppIcon24(
                                    imageVector = item.catIcon?.icon ?: Icons.Rounded.Category,
                                    contentDescription = item.cat.name,
                                    tint = iconForeground
                                )
                            },
                            iconBackground = iconBackground,
                            title = item.cat.name,
                            subtitle = pluralStringResource(R.plurals.transactions_count_percent, item.cat.count, item.cat.count, item.percentage),
                            value = item.formattedValue,
                            valueColor = if (item.cat.amountMinor >= 0) FinanceTheme.colors.successDefault
                                else FinanceTheme.colors.textDefault,
                            valueContent = if (masked) maskedValue else null,
                            onClick = {
                                navController.navigate(Screen.CategoryTransactions(
                                    name = Uri.encode(item.cat.name),
                                    year = data.year,
                                    month = data.month
                                ).route) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun DashboardPreview() {
    MarleTheme {
        val navController = rememberNavController()
        DashboardContent(
            masked = false,
            monthSummaryList = listOf(
                MonthData(
                    year = 2026,
                    month = 8,
                    incomeMinor = 15_000_000L,
                    expenseMinor = 9_200_000L,
                    categories = listOf(
                        CategoryExpense(
                            name = "Продукты",
                            amountMinor = -9_200_000L,
                            colorIndex = 0,
                            iconName = "ShoppingCart",
                            count = 5
                        )
                    )
                )
            ),
            yearSummaryList = emptyList(),
            navController = navController
        )
    }
}
