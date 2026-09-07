package com.example.financetrackercompose.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.compose.ui.res.painterResource
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.components.EmptyState
import com.example.financetrackercompose.ui.components.LoadingBlock
import com.example.financetrackercompose.ui.components.PrivacyHintDialog
import com.example.financetrackercompose.ui.components.rememberPrivacyHidden
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.components.SegmentedControl
import com.example.financetrackercompose.ui.components.UniversalCell
import com.example.financetrackercompose.data.CategoryExpense
import com.example.financetrackercompose.data.availableIcons
import com.example.financetrackercompose.data.availableIconsByName
import com.example.financetrackercompose.ui.theme.ElevationLevel
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.elevationShadow
import com.example.financetrackercompose.utils.formatMoney
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import com.example.financetrackercompose.viewmodels.SettingsViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Stable
import com.example.financetrackercompose.navigation.Screen
import android.net.Uri

@Stable
private data class MonthData(
    val label: String,
    val year: Int,
    val month: Int,
    val income: Double,
    val expense: Double,
    val categories: List<CategoryExpense>
)

private data class CategoryItemDisplay(
    val cat: CategoryExpense,
    val catIcon: com.example.financetrackercompose.data.IconOption?,
    val percentage: Int,
    val formattedValue: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Dashboard(
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    settingsViewModel: SettingsViewModel,
    navController: NavController
) {
    val monthSummaryList by viewModel.allMonthsData.collectAsStateWithLifecycle()
    val yearSummaryList by viewModel.allYearsData.collectAsStateWithLifecycle()
    val expenseCategories by categoriesViewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by categoriesViewModel.incomeCategories.collectAsStateWithLifecycle()
    val allCategories = remember(expenseCategories, incomeCategories) { expenseCategories.orEmpty() + incomeCategories.orEmpty() }

    val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
    val privacyHintNever by settingsViewModel.privacyHintNever.collectAsStateWithLifecycle()
    val privacyHidden = rememberPrivacyHidden(enabled = privacyHideEnabled).value
    val masked = privacyHideEnabled && privacyHidden

    var showPrivacyHint by remember { mutableStateOf(false) }
    var hintDismissedThisSession by remember { mutableStateOf(false) }
    LaunchedEffect(masked) {
        if (masked && !privacyHintNever && !hintDismissedThisSession) {
            showPrivacyHint = true
        }
    }

    val categoryColorMap = remember(allCategories) {
        allCategories.associate {
            it.name to (com.example.financetrackercompose.data.availableColors.getOrNull(it.colorIndex)
                ?.toArgb()?.toLong() ?: 0xFF9E9E9E.toLong())
        }
    }

    val expenseColorLong = FinanceTheme.colors.errorDefault.toArgb().toLong()
    val incomeColorLong = FinanceTheme.colors.successDefault.toArgb().toLong()

    val catMap = remember(allCategories) { allCategories.associateBy { it.name } }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val monthsData = remember(monthSummaryList, catMap) {
        if (monthSummaryList == null) emptyList()
        else monthSummaryList!!.map { ms ->
            val allCats = (ms.expenseCategories.map { ct ->
                val cat = catMap[ct.category]
                val col = cat?.let { categoryColorMap[ct.category] } ?: expenseColorLong
                CategoryExpense(ct.category, -ct.totalAmount, col, cat?.iconName ?: "", ct.count)
            } + ms.incomeCategories.map { ct ->
                val cat = catMap[ct.category]
                val col = cat?.let { categoryColorMap[ct.category] } ?: incomeColorLong
                CategoryExpense(ct.category, ct.totalAmount, col, cat?.iconName ?: "", ct.count)
            }).sortedByDescending { kotlin.math.abs(it.amount) }
            MonthData(ms.label, ms.year, ms.month, ms.income, ms.expense, allCats)
        }
    }

    val yearsData = remember(yearSummaryList, catMap) {
        if (yearSummaryList == null) emptyList()
        else yearSummaryList!!.map { ys ->
            val allCats = (ys.expenseCategories.map { ct ->
                val cat = catMap[ct.category]
                val col = cat?.let { categoryColorMap[ct.category] } ?: expenseColorLong
                CategoryExpense(ct.category, -ct.totalAmount, col, cat?.iconName ?: "", ct.count)
            } + ys.incomeCategories.map { ct ->
                val cat = catMap[ct.category]
                val col = cat?.let { categoryColorMap[ct.category] } ?: incomeColorLong
                CategoryExpense(ct.category, ct.totalAmount, col, cat?.iconName ?: "", ct.count)
            }).sortedByDescending { kotlin.math.abs(it.amount) }
            MonthData(ys.label, ys.year, -1, ys.income, ys.expense, allCats)
        }
    }

    val isYearMode = selectedTab == 1
    val activeData = if (isYearMode) yearsData else monthsData

    key(selectedTab) {
        val pagerState = rememberPagerState(
            initialPage = 0,
            pageCount = { activeData.size }
        )

        var autoScrolled by remember { mutableStateOf(false) }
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
                title = stringResource(R.string.nav_overview),
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (monthSummaryList == null) {
                LoadingBlock(modifier = Modifier.fillMaxSize())
            } else if (activeData.isEmpty()) {
                EmptyState(
                    painter = painterResource(R.drawable.empty_state),
                    title = stringResource(R.string.no_transactions_short),
                    description = stringResource(R.string.add_first_transaction),
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val currentData = activeData[pagerState.currentPage]
                val formattedExpense = remember(currentData.expense) { formatMoney(currentData.expense) }

                // Total expense for the month
                if (masked) {
                    val sumHiddenDescription = stringResource(R.string.privacy_sum_hidden)
                    Text(
                        text = formattedExpense,
                        style = FinanceTypography.h1,
                        color = FinanceTheme.colors.textDefault,
                        modifier = Modifier
                            .fillMaxWidth()
                            .blur(12.dp)
                            .semantics { contentDescription = sumHiddenDescription }
                    )
                } else {
                    Text(
                        text = formattedExpense,
                        style = FinanceTypography.h1,
                        color = FinanceTheme.colors.textDefault,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = stringResource(R.string.expenses_title),
                    style = FinanceTypography.label2_strong,
                    color = FinanceTheme.colors.textSoft,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Pie chart — swipeable monthly/yearly view
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    userScrollEnabled = true,
                    beyondViewportPageCount = 1
                ) { page ->
                    val data = activeData[page]
                    if (data.income > 0 || data.expense > 0) {
                        AllCategoriesPieChart(
                            label = data.label,
                            categories = data.categories,
                            total = data.income + data.expense,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                SegmentedControl(
                    options = listOf(stringResource(R.string.tab_months), stringResource(R.string.tab_years)),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Category list
                Text(
                    text = stringResource(R.string.categories_title),
                    style = FinanceTypography.h3,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                MonthCategoriesList(
                    data = currentData,
                    masked = masked,
                    navController = navController
                )
            }
        }
    }
    }

    if (showPrivacyHint) {
        PrivacyHintDialog(
            onGotIt = {
                showPrivacyHint = false
                hintDismissedThisSession = true
            },
            onNeverAgain = {
                showPrivacyHint = false
                hintDismissedThisSession = true
                settingsViewModel.setPrivacyHintNever()
            }
        )
    }
}

@Composable
private fun MonthCategoriesList(
    data: MonthData,
    masked: Boolean,
    navController: NavController
) {
    val categories = data.categories
    val hasData = data.income > 0 || data.expense > 0

    if (!hasData) {
        EmptyState(
            painter = painterResource(R.drawable.empty_state),
            title = stringResource(R.string.no_transactions_short),
            description = stringResource(R.string.add_first_transaction),
            modifier = Modifier.fillMaxWidth().padding(32.dp)
        )
    } else {
        Column {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
            ) {
                Column(Modifier.padding(vertical = 4.dp)) {
                    val totalTransactions = data.categories.sumOf { it.count }
                    val totalAmount = data.income + data.expense

                    val categoryItems = remember(data) {
                        data.categories.map { cat ->
                            val catIcon = availableIconsByName[cat.iconName]
                            val percentage = if (totalAmount > 0) (kotlin.math.abs(cat.amount) / totalAmount * 100).toInt() else 0
                            val formattedValue = formatMoney(cat.amount)
                            CategoryItemDisplay(cat, catIcon, percentage, formattedValue)
                        }
                    }

                    categoryItems.forEach { item ->
                        val maskedValue = @Composable {
                            val sumHiddenDescription = stringResource(R.string.privacy_sum_hidden)
                            Text(
                                text = item.formattedValue,
                                style = FinanceTypography.label1_strong,
                                color = if (item.cat.amount >= 0) FinanceTheme.colors.successDefault
                                    else FinanceTheme.colors.textDefault,
                                modifier = Modifier
                                    .blur(8.dp)
                                    .semantics { contentDescription = sumHiddenDescription }
                            )
                        }
                        UniversalCell(
                            icon = {
                                Icon(
                                    imageVector = item.catIcon?.icon ?: Icons.Default.Category,
                                    contentDescription = item.cat.name,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            iconBackground = Color(item.cat.color),
                            title = item.cat.name,
                            subtitle = pluralStringResource(R.plurals.transactions_count_percent, item.cat.count, item.cat.count, item.percentage),
                            value = item.formattedValue,
                            valueColor = if (item.cat.amount >= 0) FinanceTheme.colors.successDefault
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

@Composable
private fun AllCategoriesPieChart(
    label: String,
    categories: List<CategoryExpense>,
    total: Double,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(180.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(200.dp).padding(8.dp)) {
            val strokeWidth = 72f
            val diameter = size.minDimension - strokeWidth * 1.5f
            val topLeft = Offset(
                (size.width - diameter) / 2f,
                (size.height - diameter) / 2f
            )
            val gapAngle = 2f
            val nonZeroCategories = categories.filter { it.amount != 0.0 }
            val numSegments = nonZeroCategories.size
            val availableSweep = (360f - numSegments * gapAngle).coerceAtLeast(0f)
            var startAngle = -90f

            nonZeroCategories.forEach { cat ->
                val fullSweep = if (total > 0) {
                    (kotlin.math.abs(cat.amount) / total * availableSweep).toFloat()
                } else 0f

                val currentSweep = fullSweep

                if (currentSweep > 0f) {
                    drawArc(
                        color = Color(cat.color),
                        startAngle = startAngle,
                        sweepAngle = currentSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeWidth)
                    )
                }
                startAngle += fullSweep + gapAngle
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = FinanceTypography.h4,
                color = FinanceTheme.colors.textDefault
            )
        }
    }
}
