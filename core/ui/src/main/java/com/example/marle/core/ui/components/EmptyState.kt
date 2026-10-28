package com.example.marle.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import androidx.compose.ui.res.painterResource
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant

@Composable
fun EmptyState(
    modifier: Modifier = Modifier,
    painter: Painter? = null,
    contentDescription: String? = null,
    title: String? = null,
    description: String? = null,
    buttonText: String? = null,
    onButtonClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.xl)
        ) {
            if (painter != null) {
                AppImage(
                    painter = painter,
                    contentDescription = contentDescription
                )
                Spacer(modifier = Modifier.height(Spacing.lg))
            }

            if (title != null) {
                Text(
                    text = title,
                    style = FinanceTypography.h2,
                    color = FinanceTheme.colors.textDefault,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (description != null) {
                Spacer(modifier = Modifier.height(Spacing.sm))
                Text(
                    text = description,
                    style = FinanceTypography.label1,
                    color = FinanceTheme.colors.textSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (buttonText != null && onButtonClick != null) {
                Spacer(modifier = Modifier.height(Spacing.lg))
                Button(
                    onClick = onButtonClick,
                    size = ButtonSize.M,
                    variant = ButtonVariant.PRIMARY
                ) { Text(text = buttonText) }
            }
        }
    }
}

@Preview
@Composable
private fun EmptyStatePreview_Full() {
    MarleTheme {
        EmptyState(
            painter = painterResource(com.example.marle.core.ui.R.drawable.empty_state),
            title = "Нет транзакций",
            description = "Добавьте первую транзакцию",
            buttonText = "Создать",
            onButtonClick = {}
        )
    }
}

@Preview
@Composable
private fun EmptyStatePreview_NoImage() {
    MarleTheme {
        EmptyState(
            title = "Ошибка загрузки",
            description = "Что-то пошло не так",
            buttonText = "Повторить",
            onButtonClick = {}
        )
    }
}

@Preview
@Composable
private fun EmptyStatePreview_TextOnly() {
    MarleTheme {
        EmptyState(
            title = "Ничего не найдено",
            description = "Попробуйте другой запрос"
        )
    }
}
