package com.example.marle.feature.transactions

import com.example.marle.utils.MonthNames
import com.example.marle.utils.PeriodLabelMode
import com.example.marle.utils.periodLabel
import com.example.marle.utils.startOfCurrentMonth
import com.example.marle.utils.endOfCurrentMonth
import com.example.marle.utils.startOfToday
import com.example.marle.utils.endOfToday
import com.example.marle.utils.startOfDaysAgo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.core.ui.components.*
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.SwipeTransactionRow
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.RadioButton
import com.example.marle.core.ui.availableIconsByName
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import com.example.marle.core.ui.CategoryVisuals
import com.example.marle.core.ui.MerchantVisuals
import com.example.marle.core.ui.rememberCategoryVisuals
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.presentation.CategoriesViewModel
import com.example.marle.core.presentation.FinanceViewModel
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.marle.core.ui.components.BarOrientation
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.LoadingBlock
import com.example.marle.core.ui.components.PullToRefresh
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.CategoryIcon
import com.example.marle.core.ui.components.AppSearchField
import com.example.marle.core.ui.components.Chip
import com.example.marle.core.ui.components.ChipSelect
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.ErrorBlock
import com.example.marle.core.ui.components.rememberSwipeState
import com.example.marle.core.ui.R as CoreUiR
import com.example.marle.core.ui.components.SearchBounds
import com.example.marle.core.ui.components.SwipeState

private val transactionTypeSaver = Saver<TransactionType?, String>(
    save = { it?.name },
    restore = { TransactionType.valueOf(it) }
)

private const val SEARCH_DEBOUNCE_MS = 300L

/**
 * Показывать ли индикатор дергания внизу списка.
 *
 * Требуется одновременно: Paging реально грузит (`refresh is Loading`) и список уже не пуст.
 * Первичная загрузка пустого списка отсекается по `itemCount == 0` — её рисует LoadingBlock,
 * а с пустым содержимым тянуть нечего, показывать нечего.
 */
internal fun shouldShowRefreshIndicator(
    isRefreshLoading: Boolean,
    itemCount: Int
): Boolean = isRefreshLoading && itemCount > 0

/**
 * Границы выборки для пагинированного потока истории.
 *
 * [Long.MIN_VALUE]/[Long.MAX_VALUE] проходят через существующий `date BETWEEN` в DAO
 * как «вся история» — новые запросы и изменения схемы не нужны.
 */
internal data class SearchScope(val start: Long, val end: Long)

/**
 * Идёт ли поиск без ограничения по периоду.
 *
 * Истина только когда запрос непустой и фильтры стоят в дефолте. Стоит выбрать
 * период или тип — и поиск идёт в рамках фильтра.
 */
internal fun isSearchGlobal(query: String, filtersAreDefault: Boolean): Boolean =
    query.isNotBlank() && filtersAreDefault

/**
 * Фильтры не заданы: период — текущий месяц, выбранный способом «текущий месяц»,
 * тип — «все».
 *
 * Режим периода входит в проверку намеренно: если пользователь сам открыл пикер и
 * применил диапазон, совпавший с текущим месяцем, это явный выбор, а не дефолт.
 */
internal fun isFiltersDefault(
    periodMode: PeriodLabelMode,
    periodStart: Long,
    periodEnd: Long,
    currentMonthStart: Long,
    currentMonthEnd: Long,
    type: TransactionType?
): Boolean =
    periodMode == PeriodLabelMode.CURRENT_MONTH &&
        periodStart == currentMonthStart &&
        periodEnd == currentMonthEnd &&
        type == null

/**
 * Период для выборки: при поиске без границ — вся история, иначе выбранный период.
 *
 * Пустой запрос расширять нельзя: без него показывается обычный отфильтрованный
 * список, и «дефолтный фильтр» там означает ровно то, что написано на чипе.
 */
internal fun resolveSearchScope(
    periodStart: Long,
    periodEnd: Long,
    query: String,
    filtersAreDefault: Boolean
): SearchScope =
    if (isSearchGlobal(query, filtersAreDefault)) {
        SearchScope(Long.MIN_VALUE, Long.MAX_VALUE)
    } else {
        SearchScope(periodStart, periodEnd)
    }

/**
 * Снимать ли фокус по тапу.
 *
 * Перетаскивание отсекается: иначе скролл списка и жест дергания отправляли бы
 * клавиатуру при каждом движении пальца. Границы поля включаются: пиксель на кромке
 * ещё принадлежит полю.
 */
internal fun shouldClearFocusOnTap(
    dragged: Boolean,
    searchBounds: SearchBounds?,
    tapX: Float,
    tapY: Float
): Boolean {
    if (dragged) return false
    if (searchBounds == null) return true
    return !(tapX in searchBounds.left..searchBounds.right && tapY in searchBounds.top..searchBounds.bottom)
}

private class GroupCache {
    var count: Int = 0
    var groups: List<DayGroup> = emptyList()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: FinanceViewModel,
    navController: NavController,
    categoriesViewModel: CategoriesViewModel,
    privacyHideEnabled: Boolean,
    privacyHidden: Boolean
) {
    val masked = privacyHideEnabled && privacyHidden

    val dbExpenseCategories by categoriesViewModel.expenseCategories.collectAsStateWithLifecycle()
    val dbIncomeCategories by categoriesViewModel.incomeCategories.collectAsStateWithLifecycle()
    val visuals = rememberCategoryVisuals(dbExpenseCategories, dbIncomeCategories)
    val merchantVisuals by viewModel.merchantVisuals.collectAsStateWithLifecycle()

    HistoryScreenContent(
        masked = masked,
        visuals = visuals,
        merchantVisuals = merchantVisuals,
        onDeleteTransaction = viewModel::deleteTransaction,
        pagedFlowFactory = viewModel::getTransactionsSearchPaged,
        navController = navController
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryScreenContent(
    masked: Boolean,
    visuals: CategoryVisuals,
    merchantVisuals: MerchantVisuals?,
    onDeleteTransaction: (Transaction) -> Unit,
    pagedFlowFactory: (startDate: Long, endDate: Long, type: TransactionType?, query: String) -> Flow<PagingData<Transaction>>,
    navController: NavController
) {
    val colors = FinanceTheme.colors

    val scope = rememberCoroutineScope()

    val focusManager = LocalFocusManager.current
    val softwareKeyboardController = LocalSoftwareKeyboardController.current

    // Названия месяцев берём из ресурсов языка приложения, а не из локали системы.
    val context = LocalContext.current
    val monthNames = remember(context) { MonthNames.from(context.resources) }

    // Границы поля поиска: их отдаёт сам компонент, знающий про крестик очистки.
    var searchBounds by remember { mutableStateOf<SearchBounds?>(null) }

    // ===== СОСТОЯНИЯ ФИЛЬТРОВ =====
    var selectedType by rememberSaveable(stateSaver = transactionTypeSaver) { mutableStateOf<TransactionType?>(null) }
    var selectedPeriodMode by rememberSaveable { mutableStateOf(PeriodLabelMode.CURRENT_MONTH) }
    var selectedStartDate by rememberSaveable { mutableLongStateOf(startOfCurrentMonth()) }
    var selectedEndDate by rememberSaveable { mutableLongStateOf(endOfCurrentMonth()) }
    var showPeriodPicker by rememberSaveable { mutableStateOf(false) }
    var showTypePicker by rememberSaveable { mutableStateOf(false) }

    // ===== ПОИСК =====
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        if (searchQuery == debouncedQuery) return@LaunchedEffect
        delay(SEARCH_DEBOUNCE_MS)
        debouncedQuery = searchQuery
    }

    val selectedPeriodLabel = remember(selectedPeriodMode, selectedStartDate, selectedEndDate, monthNames) {
        periodLabel(selectedPeriodMode, selectedStartDate, selectedEndDate, monthNames)
    }

    val isPeriodDefault by remember {
        derivedStateOf {
            selectedStartDate == startOfCurrentMonth() && selectedEndDate == endOfCurrentMonth()
        }
    }

    // Дефолтные фильтры — период текущего месяца, выбранный как дефолт, и тип «все».
    // При них введённый запрос ищет по всей истории: иначе поиск молча остаётся внутри
    // месяца, и это главная причина, по которой его перестают находить.
    val filtersAreDefault by remember {
        derivedStateOf {
            isFiltersDefault(
                periodMode = selectedPeriodMode,
                periodStart = selectedStartDate,
                periodEnd = selectedEndDate,
                currentMonthStart = startOfCurrentMonth(),
                currentMonthEnd = endOfCurrentMonth(),
                type = selectedType
            )
        }
    }

    val searchIsGlobal = isSearchGlobal(debouncedQuery, filtersAreDefault)

    val searchScope = remember(selectedStartDate, selectedEndDate, debouncedQuery, filtersAreDefault) {
        resolveSearchScope(
            periodStart = selectedStartDate,
            periodEnd = selectedEndDate,
            query = debouncedQuery,
            filtersAreDefault = filtersAreDefault
        )
    }

    val pagedTransactions = remember(searchScope, selectedType, debouncedQuery) {
        pagedFlowFactory(searchScope.start, searchScope.end, selectedType, debouncedQuery)
    }.collectAsLazyPagingItems()

    // Индикатор дергания берётся из реального состояния Paging, а не из ручного флага:
    // refresh() сам переводит loadState.refresh в Loading и возвращает его обратно.
    // Первичная загрузка (itemCount == 0) исключена — её показывает LoadingBlock,
    // иначе при каждом открытии экрана мигал бы индикатор дергания вместо заставки.
    val isRefreshing = shouldShowRefreshIndicator(
        isRefreshLoading = pagedTransactions.loadState.refresh is LoadState.Loading,
        itemCount = pagedTransactions.itemCount
    )

    Scaffold(
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top),
        topBar = {
            // Заголовка в баре нет — он вынесен в контент крупным, как в макете.
            // Иконка поиска тоже убрана: поиск теперь инлайн, под фильтрами.
            CustomNavigationBar(
                title = null,
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() },
                rightIcon1 = { CategoryIcon() },
                rightAction1 = { navController.navigate(Screen.Categories.route) { launchSingleTop = true } }
            )
        },
        containerColor = colors.backgroundSurface02
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                // Тап мимо поля поиска снимает фокус и прячет клавиатуру.
                //
                // Детектор висит на ПРЕДКЕ контента и слушает PointerEventPass.Initial,
                // а не на слое под контентом: список перехватывает событие в своей
                // области (включая пустое место под последней карточкой), и сосед под ним
                // такой тап вообще не увидит. Initial проходит до детей, поэтому тап
                // виден всегда — и в шапке, и в списке.
                //
                // Перетаскивание отсекается по touch slop, иначе скролл списка и жест
                // дергания отправляли бы клавиатуру при каждом движении пальца.
                //
                // pointerInput, а не clickable: clickable добавил бы фокусируемый узел
                // без подписи, и TalkBack увидел бы безымянную полноэкранную кнопку.
                .pointerInput(searchBounds) {
                    val slop = viewConfiguration.touchSlop
                    val bounds = searchBounds
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            var dragged = false
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!dragged && (change.position - down.position).getDistance() > slop) {
                                    dragged = true
                                }
                                val lifted = change.changedToUpIgnoreConsumed()
                                if (lifted || !change.pressed) {
                                    if (shouldClearFocusOnTap(dragged, bounds, change.position.x, change.position.y)) {
                                        focusManager.clearFocus()
                                        softwareKeyboardController?.hide()
                                    }
                                    break
                                }
                            }
                        }
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 16.dp
                    )
            ) {
                // ===== КРУПНЫЙ ЗАГОЛОВОК =====
                // Обновление — только жестом дергания: он и так бьёт в тот же
                // refresh(), а индикатор выводится из loadState (см. isRefreshing).
                AppHeaderH1(
                    title = stringResource(R.string.nav_history),
                    modifier = Modifier.padding(top = Spacing.xs)
                )

                // ===== ЧИПСЫ ФИЛЬТРОВ =====
                ChipsBar(
                    scrollable = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = 16.dp,
                            bottom = 16.dp
                        )
                ) {
                    // Чипс периода
                    // Пока идёт поиск без границ, чип неактивен и подписан «Период»:
                    // период выдачу не ограничивает, показывать на нём название месяца
                    // значило бы показывать неверное значение. Сброс запроса возвращает
                    // чип в выбранное состояние сам — здесь отдельного кода не нужно.
                    ChipSelect(
                        text = if (searchIsGlobal) stringResource(R.string.period_all) else selectedPeriodLabel,
                        selected = !searchIsGlobal,
                        onClick = { showPeriodPicker = true },
                        onReset = {
                            selectedStartDate = startOfCurrentMonth()
                            selectedEndDate = endOfCurrentMonth()
                            selectedPeriodMode = PeriodLabelMode.CURRENT_MONTH
                        },
                        showResetIcon = !isPeriodDefault
                    )

                    // Чипс типа операций
                    val typeLabel = when (selectedType) {
                        null -> stringResource(R.string.filter_type_all)
                        TransactionType.INCOME -> stringResource(R.string.filter_income)
                        TransactionType.EXPENSE -> stringResource(R.string.filter_expense)
                    }

                    ChipSelect(
                        text = typeLabel,
                        selected = selectedType != null,
                        onClick = { showTypePicker = true },
                        onReset = { selectedType = null },
                        showResetIcon = selectedType != null
                    )
                }

                // ===== ПОИСК =====
                AppSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = stringResource(R.string.search_placeholder),
                    onBoundsChanged = { searchBounds = it },
                    modifier = Modifier.padding(bottom = Spacing.md)
                )

                when {
                    pagedTransactions.loadState.refresh is LoadState.Loading && pagedTransactions.itemCount == 0 -> {
                        LoadingBlock(modifier = Modifier.fillMaxSize())
                    }

                    pagedTransactions.loadState.refresh is LoadState.Error -> {
                        ErrorBlock(
                            title = stringResource(CoreUiR.string.error_load),
                            onRetry = { pagedTransactions.retry() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    pagedTransactions.itemCount == 0 && pagedTransactions.loadState.refresh !is LoadState.Loading -> {
                        // Пусто по-разному звучит для пустого периода и для запроса, который ничего не нашёл
                        val isSearching = debouncedQuery.isNotBlank()
                        EmptyState(
                            painter = painterResource(CoreUiR.drawable.empty_state),
                            title = stringResource(
                                if (isSearching) R.string.empty_no_results else R.string.empty_no_transactions_period
                            ),
                            description = stringResource(
                                if (isSearching) R.string.empty_no_results_hint else R.string.empty_advise
                            ),
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    else -> {
                        val cache = remember(selectedStartDate, selectedEndDate, selectedType, debouncedQuery) {
                            GroupCache()
                        }
                        val dayGroups = remember(pagedTransactions.itemCount, pagedTransactions.loadState.refresh, monthNames) {
                            val snapshot = pagedTransactions.itemSnapshotList
                            val now = java.time.LocalDate.now()
                            val groups = when {
                                snapshot.size <= cache.count -> buildDayGroups(
                                    snapshot.mapNotNull { it },
                                    now,
                                    monthNames
                                )
                                cache.count == 0 || cache.groups.isEmpty() -> buildDayGroups(
                                    snapshot.mapNotNull { it },
                                    now,
                                    monthNames
                                )
                                else -> appendDayGroups(
                                    prev = cache.groups,
                                    newTransactions = (cache.count until snapshot.size)
                                        .map { snapshot[it]!! },
                                    now = now,
                                    names = monthNames
                                )
                            }
                            cache.count = snapshot.size
                            cache.groups = groups
                            groups
                        }

                        val swipeState = rememberSwipeState()

                        PullToRefresh(
                            modifier = Modifier.fillMaxSize(),
                            isRefreshing = isRefreshing,
                            onRefresh = { scope.launch { pagedTransactions.refresh() } }
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    top = Spacing.lg,
                                    bottom = Spacing.lg
                                ),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                dayGroups.forEachIndexed { index, group ->
                                    item(key = "day_${group.transactions.first().id}") {
                                        val lastAccessibleIndex = pagedTransactions.itemCount - 1
                                        if (group.firstIndex <= lastAccessibleIndex) {
                                            for (i in group.firstIndex..minOf(group.lastIndex, lastAccessibleIndex)) {
                                                pagedTransactions[i]
                                            }
                                        }

                                        Text(
                                            text = group.label,
                                            style = FinanceTypography.h4,
                                            color = colors.textDefault,
                                            modifier = Modifier.padding(top = if (index == 0) 0.dp else 24.dp, bottom = 8.dp)
                                        )
                                    }

                                    item(key = "card_${group.transactions.first().id}") {
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .figmaShadow(
                                                    shape = RoundedCornerShape(Radius.xl),
                                                    style = FigmaShadowStyle.SHADOW_1
                                                ),
                                            shape = RoundedCornerShape(24.dp),
                                            colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
                                        ) {
                                            Column(Modifier.padding(vertical = 4.dp)) {
                                                group.transactions.forEach { transaction ->
                                                    SwipeTransactionRow(
                                                        transaction = transaction,
                                                        swipeState = swipeState,
                                                        categoryVisuals = visuals,
                                                        onEdit = { navController.navigate(Screen.EditTransaction(transaction.id).route) { launchSingleTop = true } },
                                                        onDelete = { onDeleteTransaction(transaction) },
                                                        masked = masked,
                                                        merchantVisual = merchantVisuals?.visualFor(transaction.note)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }

                                if (pagedTransactions.loadState.append is LoadState.Loading) {
                                    item {
                                        LoadingBlock(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
                                    }
                                }
                            }
                        }
                    }
            }
        }
        }
    }

    // ===== BOTTOM SHEET ДЛЯ ВЫБОРА ПЕРИОДА =====
    UniversalBottomSheet(
        isOpen = showPeriodPicker,
        onDismiss = { showPeriodPicker = false },
        skipPartiallyExpanded = true,
        isScrollable = false,
        fillMaxHeight = true,
        title = stringResource(R.string.select_period)
    ) {
        val dateRangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = selectedStartDate,
            initialSelectedEndDateMillis = selectedEndDate
        )

        ChipsBar(
            modifier = Modifier.fillMaxWidth()
        ) {
            Chip(
                text = stringResource(R.string.period_today),
                selected = false,
                onClick = {
                    selectedStartDate = startOfToday()
                    selectedEndDate = endOfToday()
                    selectedPeriodMode = PeriodLabelMode.SHORT
                    showPeriodPicker = false
                }
            )
            Chip(
                text = stringResource(R.string.period_week),
                selected = false,
                onClick = {
                    selectedStartDate = startOfDaysAgo(6)
                    selectedEndDate = endOfToday()
                    selectedPeriodMode = PeriodLabelMode.SHORT
                    showPeriodPicker = false
                }
            )
            Chip(
                text = stringResource(R.string.period_month),
                selected = false,
                onClick = {
                    selectedStartDate = startOfDaysAgo(29)
                    selectedEndDate = endOfToday()
                    selectedPeriodMode = PeriodLabelMode.SHORT
                    showPeriodPicker = false
                }
            )
            Chip(
                text = stringResource(R.string.period_half_year),
                selected = false,
                onClick = {
                    selectedStartDate = startOfDaysAgo(179)
                    selectedEndDate = endOfToday()
                    selectedPeriodMode = PeriodLabelMode.SHORT
                    showPeriodPicker = false
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        DateRangePicker(
            state = dateRangeState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            title = null,
            headline = null,
            showModeToggle = false
        )

        Spacer(modifier = Modifier.height(16.dp))

        ButtonBar(
            orientation = BarOrientation.HORIZONTAL,
            primaryButton = {
                Button(
                    onClick = {
                        val start = dateRangeState.selectedStartDateMillis
                        val end = dateRangeState.selectedEndDateMillis
                        if (start != null && end != null) {
                            selectedStartDate = start
                            selectedEndDate = end
                            selectedPeriodMode = PeriodLabelMode.CUSTOM
                        }
                        showPeriodPicker = false
                    },
                    size = ButtonSize.L,
                    variant = ButtonVariant.PRIMARY
                ) { Text(stringResource(R.string.apply)) }
            },
            secondaryButton = {
                Button(
                    onClick = { showPeriodPicker = false },
                    size = ButtonSize.L,
                    variant = ButtonVariant.SECONDARY
                ) { Text(stringResource(CoreUiR.string.cancel)) }
            }
        )
    }

    // ===== BOTTOM SHEET ДЛЯ ВЫБОРА ТИПА =====
    UniversalBottomSheet(
        isOpen = showTypePicker,
        onDismiss = { showTypePicker = false },
        isScrollable = false,
        title = stringResource(R.string.select_type)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    selectedType = TransactionType.INCOME
                    showTypePicker = false
                }
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${stringResource(R.string.filter_income)}",
                style = if (selectedType == TransactionType.INCOME) FinanceTypography.label1_strong else FinanceTypography.label1,
            )
            RadioButton(
                selected = selectedType == TransactionType.INCOME,
                onClick = {
                    selectedType = TransactionType.INCOME
                    showTypePicker = false
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    selectedType = TransactionType.EXPENSE
                    showTypePicker = false
                }
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${stringResource(R.string.filter_expense)}",
                style = if (selectedType == TransactionType.EXPENSE) FinanceTypography.label1_strong else FinanceTypography.label1,
            )
            RadioButton(
                selected = selectedType == TransactionType.EXPENSE,
                onClick = {
                    selectedType = TransactionType.EXPENSE
                    showTypePicker = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun HistoryScreenPreview() {
    MarleTheme {
        HistoryScreenContent(
            masked = false,
            visuals = CategoryVisuals(emptyMap(), emptyMap()),
            merchantVisuals = null,
            onDeleteTransaction = {},
            pagedFlowFactory = { _, _, _, _ ->
                MutableStateFlow(PagingData.empty<Transaction>()).asStateFlow()
            },
            navController = rememberNavController()
        )
    }
}
