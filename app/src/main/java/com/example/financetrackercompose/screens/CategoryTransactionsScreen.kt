@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.financetrackercompose.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.example.financetrackercompose.components.BackIcon
import com.example.financetrackercompose.components.CustomNavigationBar
import com.example.financetrackercompose.components.EmptyState
import com.example.financetrackercompose.components.SwipeButtonLayoutBase
import com.example.financetrackercompose.components.rememberSwipeState
import com.example.financetrackercompose.components.UniversalCell
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.data.availableIconsByName
import com.example.financetrackercompose.ui.theme.ElevationLevel
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.elevationShadow
import com.example.financetrackercompose.utils.formatMoney
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import com.example.financetrackercompose.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.utils.formatDateTime

@Composable
fun CategoryTransactionsScreen(
    categoryName: String,
    categoryColor: Long,
    year: Int,
    month: Int,
    iconName: String = "",
    viewModel: FinanceViewModel,
    navController: NavController
) {
    val txFlow = remember(categoryName, year, month) { viewModel.getTransactionsByCategoryAndDate(categoryName, year, month) }
    val transactions by txFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val total = remember(transactions) {
        val expenseSum = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val incomeSum = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        incomeSum - expenseSum
    }

    val catIcon = remember(iconName) {
        availableIconsByName[iconName]?.icon ?: Icons.Default.Category
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = categoryName,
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
            // Category header — стиль как в History
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(categoryColor).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = catIcon,
                        contentDescription = categoryName,
                        tint = Color(categoryColor),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = categoryName,
                        style = FinanceTypography.h4,
                        color = FinanceTheme.colors.textDefault
                    )
                    Text(
                        text = stringResource(R.string.category_total, formatMoney(total)),
                        style = FinanceTypography.label1_strong,
                        color = if (total >= 0) FinanceTheme.colors.successDefault else FinanceTheme.colors.errorDefault
                    )
                }
            }

            if (transactions.isEmpty()) {
                EmptyState(
                    painter = painterResource(R.drawable.empty_state),
                    title = stringResource(R.string.empty_no_category_transactions),
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val swipeState = rememberSwipeState()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    items(transactions, key = { it.id }, contentType = { "transaction" }) { transaction ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
                        ) {
                            SwipeButtonLayoutBase(
                                swipeKey = transaction.id,
                                swipeState = swipeState,
                                onEdit = { navController.navigate(Screen.EditTransaction(transaction.id).route) { launchSingleTop = true } },
                                onDelete = { viewModel.deleteTransaction(transaction) }
                            ) {
                                UniversalCell(
                                    icon = {
                                        Icon(
                                            imageVector = catIcon,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    },
                                    iconBackground = Color(categoryColor),
                                    title = if (transaction.note.isNotEmpty()) transaction.note else transaction.category,
                                    subtitle = formatDateTime(transaction.date),
                                    value = if (transaction.type == TransactionType.INCOME)
                                        formatMoney(transaction.amount, showSign = true)
                                    else
                                        formatMoney(-transaction.amount, showSign = true),
                                    valueColor = FinanceTheme.colors.textDefault,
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
