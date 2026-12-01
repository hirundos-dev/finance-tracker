package com.example.marle.feature.overview.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.marle.core.common.formatMoney
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.CategoryVisuals
import com.example.marle.core.ui.MerchantVisuals
import com.example.marle.core.ui.components.AppHeaderH3
import com.example.marle.core.ui.components.rememberVisualImageModel
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.ui.getCategoryIcon
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import com.example.marle.feature.overview.R

/**
 * Карточка «Недавние операции» (Figma `Frame 2087328592`, 328×348, r24):
 * заголовок, строки операций и кнопка «Все».
 *
 * Показывать её нужно только при непустом списке — пустое состояние рисует экран.
 */
@Composable
fun RecentTransactionsCard(
    transactions: List<Transaction>,
    masked: Boolean,
    categoryVisuals: CategoryVisuals,
    merchantVisuals: MerchantVisuals?,
    onSeeAll: () -> Unit,
    onTransactionClick: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FinanceTheme.colors
    val currency = LocalCurrency.current
    val shape = RoundedCornerShape(Radius.xl)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)
            .clip(shape)
            .background(colors.backgroundElevated01)
            .padding(Spacing.md)
    ) {
        AppHeaderH3(title = stringResource(R.string.recent_operations_title))

        Spacer(Modifier.height(Spacing.ms))

        transactions.forEach { transaction ->
            val amount = if (transaction.type == TransactionType.INCOME) {
                formatMoney(transaction.amountMinor, showSign = true, currency = currency)
            } else {
                formatMoney(-transaction.amountMinor, showSign = true, currency = currency)
            }
            val visual = merchantVisuals?.visualFor(transaction.note)
            val imageModel = if (visual != null) rememberVisualImageModel(visual.imagePath) else null
            TransactionRow(
                title = transaction.note.ifEmpty { transaction.category },
                subtitle = transaction.category,
                amount = amount,
                icon = visual?.icon
                    ?: categoryVisuals.iconMap[transaction.category]
                    ?: getCategoryIcon(transaction.category),
                imageModel = imageModel,
                imageRes = visual?.logoRes,
                masked = masked,
                onClick = { onTransactionClick(transaction) }
            )
        }

        Spacer(Modifier.height(Spacing.ms))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(Radius.lg))
                .background(colors.neutralMuted)
                .clickable(role = Role.Button, onClick = onSeeAll),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.show_all),
                style = FinanceTypography.h5,
                color = colors.textDefault
            )
        }
    }
}
