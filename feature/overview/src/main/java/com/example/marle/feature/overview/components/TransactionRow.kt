package com.example.marle.feature.overview.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.EntityAvatar
import com.example.marle.core.ui.components.MaskedAmountText

/**
 * Строка «Недавних операций» (Figma `bs.cellTable`, 296×72, r20):
 * иконка 48 (r16), заголовок 16/24, подпись 14/20, сумма 16/24 Medium.
 */
@Composable
fun TransactionRow(
    title: String,
    subtitle: String,
    amount: String,
    icon: ImageVector,
    masked: Boolean,
    onClick: () -> Unit,
    imageModel: Any? = null,
    imageRes: Int? = null,
    modifier: Modifier = Modifier,
) {
    val colors = FinanceTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(Radius.btn))
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (imageModel != null || imageRes != null) {
            EntityAvatar(
                imageModel = imageModel,
                imageRes = imageRes,
                icon = null,
                background = colors.neutralMuted,
                size = 48.dp
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.neutralMuted),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = subtitle,
                    tint = colors.textDefault,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(Modifier.width(Spacing.ms))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = FinanceTypography.label1,
                color = colors.textDefault,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = FinanceTypography.body2,
                color = colors.textSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(Spacing.sm))
        MaskedAmountText(
            text = amount,
            masked = masked,
            style = FinanceTypography.numberL_strong,
            color = colors.textDefault,
            blurRadius = 8.dp
        )
    }
}
