@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.marle.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import com.example.marle.ui.CategoryVisuals
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.common.formatMoney
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.MaskedAmountText
import com.example.marle.core.ui.components.SwipeButtonLayoutBase
import com.example.marle.core.ui.components.UniversalCell
import com.example.marle.core.ui.components.rememberSwipeState
import com.example.marle.core.ui.components.SwipeState

@Composable
fun SwipeTransactionRow(
    transaction: Transaction,
    swipeState: SwipeState,
    categoryVisuals: CategoryVisuals,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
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

    val currency = LocalCurrency.current
    val formattedValue = if (transaction.type == TransactionType.INCOME)
        formatMoney(transaction.amount, showSign = true, currency = currency)
    else
        formatMoney(-transaction.amount, showSign = true, currency = currency)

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
                    AppIcon24(
                        imageVector = categoryVisuals.iconMap[transaction.category]
                            ?: com.example.marle.data.getCategoryIcon(transaction.category),
                        contentDescription = cellContentDescription,
                        tint = Color.White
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
    MarleTheme {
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
