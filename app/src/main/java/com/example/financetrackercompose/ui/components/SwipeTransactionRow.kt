@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.ui.CategoryVisuals
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.utils.formatMoney

@Composable
fun SwipeTransactionRow(
    transaction: Transaction,
    swipeState: SwipeState,
    categoryVisuals: CategoryVisuals,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    iconSize: Dp = 24.dp,
    subtitle: String? = null,
    valueColorOverride: Color? = null,
    contentDescription: String? = null,
    masked: Boolean = false,
    showIcon: Boolean = true,
    horizontalPadding: Dp = 16.dp
) {
    val amountColor = valueColorOverride
        ?: if (transaction.type == TransactionType.INCOME) FinanceTheme.colors.successDefault
        else FinanceTheme.colors.textDefault

    val formattedValue = if (transaction.type == TransactionType.INCOME)
        formatMoney(transaction.amount, showSign = true)
    else
        formatMoney(-transaction.amount, showSign = true)

    val cellSubtitle = subtitle ?: transaction.category
    val cellContentDescription = contentDescription ?: transaction.category

    SwipeButtonLayoutBase(
        swipeKey = transaction.id,
        swipeState = swipeState,
        onEdit = onEdit,
        onDelete = onDelete
    ) {
        UniversalCell(
            icon = if (showIcon) {
                {
                    Icon(
                        imageVector = categoryVisuals.iconMap[transaction.category]
                            ?: com.example.financetrackercompose.data.getCategoryIcon(transaction.category),
                        contentDescription = cellContentDescription,
                        tint = Color.White,
                        modifier = Modifier.size(iconSize)
                    )
                }
            } else null,
            iconBackground = categoryVisuals.colorMap[transaction.category]
                ?: FinanceTheme.colors.brandMuted,
            title = if (transaction.note.isNotEmpty()) transaction.note else transaction.category,
            subtitle = cellSubtitle,
            value = formattedValue,
            valueColor = amountColor,
            valueContent = if (masked) {
                {
                    MaskedAmountText(
                        text = formattedValue,
                        masked = true,
                        style = FinanceTypography.label1_strong,
                        color = amountColor,
                        blurRadius = 8.dp
                    )
                }
            } else null,
            startPadding = horizontalPadding,
            endPadding = horizontalPadding
        )
    }
}

@Preview
@Composable
private fun SwipeTransactionRowPreview() {
    FinanceTrackerTheme {
        val swipeState = rememberSwipeState()
        SwipeTransactionRow(
            transaction = Transaction(
                id = 1,
                amount = 1250.0,
                category = "Продукты",
                type = TransactionType.EXPENSE,
                date = 1_752_000_000_000L,
                note = "Магнит"
            ),
            swipeState = swipeState,
            categoryVisuals = CategoryVisuals(
                iconMap = emptyMap(),
                colorMap = emptyMap()
            ),
            onEdit = {},
            onDelete = {}
        )
    }
}
