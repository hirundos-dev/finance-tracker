@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.marle.core.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import com.example.marle.core.ui.CategoryVisuals
import com.example.marle.core.ui.MerchantVisual
import com.example.marle.core.ui.getCategoryIcon
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.categoryColors
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.common.formatMoney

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
    horizontalPadding: Dp = 16.dp,
    merchantVisual: MerchantVisual? = null
) {
    val amountColor = valueColorOverride
        ?: if (transaction.type == TransactionType.INCOME) FinanceTheme.colors.successDefault
        else FinanceTheme.colors.textDefault

    val currency = LocalCurrency.current
    val formattedValue = if (transaction.type == TransactionType.INCOME)
        formatMoney(transaction.amountMinor, showSign = true, currency = currency)
    else
        formatMoney(-transaction.amountMinor, showSign = true, currency = currency)

    val cellSubtitle = subtitle ?: transaction.category
    val cellContentDescription = contentDescription ?: transaction.category

    val (cellBackground, cellForeground) = when {
        merchantVisual != null -> categoryColors(merchantVisual.colorIndex)
        categoryVisuals.colorMap[transaction.category] != null -> {
            val background = categoryVisuals.colorMap.getValue(transaction.category)
            background to (categoryVisuals.foregroundMap[transaction.category]
                ?: FinanceTheme.colors.staticLight)
        }
        else -> FinanceTheme.colors.brandMuted to FinanceTheme.colors.brandHard
    }

    val cellIcon: (@Composable () -> Unit)? = if (showIcon) {
        {
            AppIcon24(
                imageVector = merchantVisual?.icon
                    ?: categoryVisuals.iconMap[transaction.category]
                    ?: getCategoryIcon(transaction.category),
                contentDescription = cellContentDescription,
                tint = cellForeground
            )
        }
    } else null

    val cellImageModel = if (!showIcon) null else if (merchantVisual != null) {
        rememberVisualImageModel(merchantVisual.imagePath)
    } else {
        rememberVisualImageModel(categoryVisuals.imagePathMap[transaction.category])
    }

    SwipeButtonLayoutBase(
        swipeKey = transaction.id,
        swipeState = swipeState,
        onEdit = onEdit,
        onDelete = onDelete
    ) {
        UniversalCell(
            icon = cellIcon,
            imageModel = cellImageModel,
            imageRes = merchantVisual?.logoRes,
            iconBackground = cellBackground,
            title = if (transaction.note.isNotEmpty()) transaction.note else transaction.category,
            subtitle = cellSubtitle,
            subtitleStyle = FinanceTypography.label2,
            value = formattedValue,
            valueColor = amountColor,
            valueStyle = FinanceTypography.numberL_strong,
            valueContent = if (masked) {
                {
                    MaskedAmountText(
                        text = formattedValue,
                        masked = true,
                        style = FinanceTypography.numberL_strong,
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
                amountMinor = 125_000L,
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
