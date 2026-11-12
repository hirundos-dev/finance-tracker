package com.example.marle.feature.cashback

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.R as CoreUiR

/** Чип выбора значения (проценты, фильтры): 40 dp, скругление 12. */
@Composable
internal fun WizardChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(Radius.md))
            .background(
                if (selected) FinanceTheme.colors.brandDefault else FinanceTheme.colors.backgroundSurface01
            )
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = FinanceTypography.label2_strong,
            color = FinanceTheme.colors.textDefault
        )
    }
}

/** Заголовок смыслового блока шага визарда. */
@Composable
internal fun WizardSectionTitle(text: String) {
    Text(
        text = text,
        style = FinanceTypography.h5,
        color = FinanceTheme.colors.textDefault,
        modifier = Modifier.padding(vertical = Spacing.xs)
    )
}

/**
 * Строка списка визарда: аватар, название и опциональный хвост.
 * [onLongClick] нужен категориям, где удаление живёт на долгом нажатии.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun WizardRow(
    avatar: @Composable () -> Unit,
    title: String,
    trailing: @Composable () -> Unit = {},
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null
) {
    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        Modifier.clickable(onClick = onClick)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(clickModifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        avatar()
        Text(
            text = title,
            style = FinanceTypography.label1,
            color = FinanceTheme.colors.textDefault,
            modifier = Modifier.weight(1f)
        )
        trailing()
    }
}

/** Строка «+ Добавить» под списком шага. */
@Composable
internal fun WizardAddRow(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(Radius.md))
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = "+",
            style = FinanceTypography.label1_strong,
            color = FinanceTheme.colors.brandDefault
        )
        Text(
            text = text,
            style = FinanceTypography.label1,
            color = FinanceTheme.colors.brandDefault
        )
    }
}

/** Пустое состояние поиска: иллюстрация, подсказка и кнопка добавления. */
@Composable
internal fun WizardSearchEmpty(
    title: String,
    description: String,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    EmptyState(
        modifier = modifier,
        painter = painterResource(CoreUiR.drawable.empty_state),
        title = title,
        description = description,
        buttonText = stringResource(R.string.cashback_add_button),
        onButtonClick = onAdd
    )
}
