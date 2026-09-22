package com.example.financetrackercompose.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.CategoryVisuals
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.components.EmptyState
import com.example.financetrackercompose.ui.components.LoadingBlock
import com.example.financetrackercompose.ui.components.PullToRefresh
import com.example.financetrackercompose.ui.components.NavBarSearch
import com.example.financetrackercompose.ui.components.SwipeTransactionRow
import com.example.financetrackercompose.ui.components.rememberSwipeState
import com.example.financetrackercompose.ui.components.UniversalCell
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.data.availableColors
import com.example.financetrackercompose.data.availableIconsByName
import com.example.financetrackercompose.ui.theme.ElevationLevel
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.elevationShadow
import com.example.financetrackercompose.utils.formatMoney
import com.example.financetrackercompose.utils.toHistoryDateLabel
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import com.example.financetrackercompose.viewmodels.SettingsViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle


@Composable
fun SearchScreen(
    navController: NavController,
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    settingsViewModel: SettingsViewModel
) {
    val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
    val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
    val masked = privacyHideEnabled && privacyHidden

    val expenseCategories by categoriesViewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by categoriesViewModel.incomeCategories.collectAsStateWithLifecycle()
    val visuals = com.example.financetrackercompose.ui.rememberCategoryVisuals(expenseCategories, incomeCategories)

    SearchScreenContent(
        masked = masked,
        visuals = visuals,
        searchFactory = viewModel::searchTransactions,
        onDeleteTransaction = viewModel::deleteTransaction,
        navController = navController
    )
}

@Composable
private fun SearchScreenContent(
    masked: Boolean,
    visuals: CategoryVisuals,
    searchFactory: (query: String) -> Flow<List<Transaction>>,
    onDeleteTransaction: (Transaction) -> Unit,
    navController: NavController
) {
    var isRefreshing by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(150)
        searchFocusRequester.requestFocus()
    }

    LaunchedEffect(searchQuery) {
        delay(300.milliseconds)
        debouncedQuery = searchQuery
    }

    val searchFlow = remember(debouncedQuery) { searchFactory(debouncedQuery) }
    val searchResults by searchFlow.collectAsStateWithLifecycle(initialValue = null as List<Transaction>?)

    var resultsQuery by remember { mutableStateOf("") }
    LaunchedEffect(searchResults) {
        if (searchResults != null) resultsQuery = debouncedQuery
    }
    val currentResults = if (searchResults != null && resultsQuery == debouncedQuery) searchResults else null

    val groupedResults = remember(searchResults) {
        if (searchResults != null) groupTransactionsByDate(searchResults!!) else emptyList()
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            NavBarSearch(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onBack = { navController.popBackStack() },
                placeholder = stringResource(R.string.search_placeholder),
                focusRequester = searchFocusRequester
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {

            when {
                searchQuery.isBlank() -> {
                    EmptyState(
                        painter = painterResource(R.drawable.empty_state),
                        title = stringResource(R.string.empty_search_prompt),
                        description = stringResource(R.string.empty_search_hint),
                        modifier = Modifier.fillMaxSize()
                    )
                }
                currentResults == null || searchQuery != debouncedQuery -> {
                    LoadingBlock(modifier = Modifier.fillMaxSize())
                }
                currentResults.isEmpty() -> {
                    EmptyState(
                        painter = painterResource(R.drawable.empty_state),
                        title = stringResource(R.string.empty_no_results),
                        description = stringResource(R.string.empty_no_results_hint),
                        modifier = Modifier.fillMaxSize()
                    )
                }
else -> {
                    val swipeState = rememberSwipeState()

                    PullToRefresh(
                        modifier = Modifier.fillMaxSize(),
                        isRefreshing = isRefreshing,
                        onRefresh = { scope.launch { isRefreshing = true; delay(600); isRefreshing = false } }
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                Text(
                                    text = stringResource(R.string.search_results_count, currentResults.size),
                                    style = FinanceTypography.label1_strong,
                                    color = FinanceTheme.colors.brandDefault,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }

                            groupedResults.forEach { (date, transactions) ->
                                item(key = "header_$date") {
                                    Text(
                                        text = date,
                                        style = FinanceTypography.h3,
                                        color = FinanceTheme.colors.textDefault,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(FinanceTheme.colors.backgroundSurface02)
                                            .padding(vertical = 8.dp)
                                    )
                                }
                                item(key = "card_$date") {
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
                                        shape = RoundedCornerShape(24.dp),
                                        colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
                                    ) {
                                        Column(Modifier.padding(vertical = 4.dp)) {
                                            transactions.forEach { transaction ->
                                                SwipeTransactionRow(
                                                    transaction = transaction,
                                                    swipeState = swipeState,
                                                    categoryVisuals = visuals,
                                                    iconSize = 22.dp,
                                                    masked = masked,
                                                    onEdit = { navController.navigate(Screen.EditTransaction(transaction.id).route) { launchSingleTop = true } },
                                                    onDelete = { onDeleteTransaction(transaction) }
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
    }


}

private fun groupTransactionsByDate(transactions: List<Transaction>): List<Pair<String, List<Transaction>>> {
    val now = java.time.LocalDate.now()
    return transactions
        .groupBy { toHistoryDateLabel(it.date, now) }
        .toList()
        .sortedByDescending { (_, txs) -> txs.maxOf { it.date } }
}

@Preview
@Composable
private fun SearchScreenPreview() {
    FinanceTrackerTheme {
        val navController = rememberNavController()
        SearchScreenContent(
            masked = false,
            visuals = CategoryVisuals(iconMap = emptyMap(), colorMap = emptyMap()),
            searchFactory = { query -> MutableStateFlow(emptyList<Transaction>()).asStateFlow() },
            onDeleteTransaction = {},
            navController = navController
        )
    }
}
