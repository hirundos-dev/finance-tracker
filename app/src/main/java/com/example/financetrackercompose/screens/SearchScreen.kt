package com.example.financetrackercompose.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.compose.ui.res.painterResource
import com.example.financetrackercompose.R
import com.example.financetrackercompose.components.EmptyState
import com.example.financetrackercompose.components.NavBarSearch
import com.example.financetrackercompose.components.SwipeButtonLayoutBase
import com.example.financetrackercompose.components.rememberSwipeState
import com.example.financetrackercompose.components.UniversalCell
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
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle


@Composable
fun SearchScreen(
    navController: NavController,
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }

    LaunchedEffect(searchQuery) {
        delay(300)
        debouncedQuery = searchQuery
    }

    val searchFlow = remember(debouncedQuery) { viewModel.searchTransactions(debouncedQuery) }
    val searchResults by searchFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val groupedResults = remember(searchResults) {
        groupTransactionsByDate(searchResults)
    }

    val expenseCategories by categoriesViewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by categoriesViewModel.incomeCategories.collectAsStateWithLifecycle()
    val categoryIconMap = remember(expenseCategories, incomeCategories) {
        (expenseCategories + incomeCategories).associate { cat ->
            cat.name to (availableIconsByName[cat.iconName]?.icon ?: Icons.Default.Category)
        }
    }
    val categoryColorMap = remember(expenseCategories, incomeCategories) {
        (expenseCategories + incomeCategories).associate { cat ->
            cat.name to (if (cat.colorIndex < availableColors.size) availableColors[cat.colorIndex] else availableColors[0])
        }
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            NavBarSearch(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onBack = { navController.popBackStack() },
                placeholder = stringResource(R.string.search_placeholder)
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
                searchResults.isEmpty() -> {
                    EmptyState(
                        painter = painterResource(R.drawable.empty_state),
                        title = stringResource(R.string.empty_no_results),
                        description = stringResource(R.string.empty_no_results_hint),
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    val swipeState = rememberSwipeState()

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Text(
                                text = stringResource(R.string.search_results_count, searchResults.size),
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
                                    modifier = Modifier.padding(vertical = 8.dp)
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
                                    Column {
                                        transactions.forEachIndexed { index, transaction ->
                                            SwipeButtonLayoutBase(
                                                swipeKey = transaction.id,
                                                swipeState = swipeState,
                                                onEdit = { navController.navigate(Screen.EditTransaction(transaction.id).route) { launchSingleTop = true } },
                                                onDelete = { viewModel.deleteTransaction(transaction) }
                                            ) {
                                                val amountColor = if (transaction.type == TransactionType.INCOME)
                                                    FinanceTheme.colors.successDefault
                                                else
                                                    FinanceTheme.colors.textDefault

                                                UniversalCell(
                                                    icon = {
                                                        Icon(
                                                            imageVector = categoryIconMap[transaction.category]
                                                                ?: com.example.financetrackercompose.data.getCategoryIcon(transaction.category),
                                                            contentDescription = transaction.category,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    },
                                                    iconBackground = categoryColorMap[transaction.category] ?: FinanceTheme.colors.brandMuted,
                                                    title = if (transaction.note.isNotEmpty()) transaction.note else transaction.category,
                                                    subtitle = transaction.category,
                                                    value = if (transaction.type == TransactionType.INCOME)
                                                        formatMoney(transaction.amount, showSign = true)
                                                    else
                                                        formatMoney(-transaction.amount, showSign = true),
                                                    valueColor = amountColor,
                                                    startPadding = 16.dp,
                                                    endPadding = 16.dp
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
    return transactions
        .groupBy { toHistoryDateLabel(it.date) }
        .toList()
        .sortedByDescending { (_, txs) -> txs.maxOf { it.date } }
}
