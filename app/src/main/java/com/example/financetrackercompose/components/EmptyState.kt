package com.example.financetrackercompose.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import com.example.financetrackercompose.components.Button
import com.example.financetrackercompose.components.ButtonSize
import com.example.financetrackercompose.components.ButtonVariant
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography

@Composable
fun EmptyState(
    painter: Painter? = null,
    contentDescription: String? = null,
    title: String? = null,
    description: String? = null,
    buttonText: String? = null,
    onButtonClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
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
                .padding(24.dp)
        ) {
            if (painter != null) {
                AppImage(
                    painter = painter,
                    contentDescription = contentDescription
                )
                Spacer(modifier = Modifier.height(16.dp))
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
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = description,
                    style = FinanceTypography.label1,
                    color = FinanceTheme.colors.textSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (buttonText != null && onButtonClick != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onButtonClick,
                    size = ButtonSize.S,
                    variant = ButtonVariant.PRIMARY
                ) { Text(text = buttonText) }
            }
        }
    }
}

@Preview
@Composable
private fun EmptyStatePreview_Full() {
    FinanceTrackerTheme {
        EmptyState(
            painter = painterResource(R.drawable.empty_state),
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
    FinanceTrackerTheme {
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
    FinanceTrackerTheme {
        EmptyState(
            title = "Ничего не найдено",
            description = "Попробуйте другой запрос"
        )
    }
}
