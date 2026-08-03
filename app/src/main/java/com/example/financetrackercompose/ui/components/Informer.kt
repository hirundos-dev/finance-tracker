package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing
import androidx.compose.ui.tooling.preview.Preview
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme

enum class InformerType { INFO, SUCCESS, WARNING, ERROR }

@Composable
fun Informer(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    type: InformerType = InformerType.INFO
) {
    val (bgColor, iconTint, icon) = when (type) {
        InformerType.INFO -> Triple(FinanceTheme.colors.infoMuted, FinanceTheme.colors.infoDefault, Icons.Filled.Info)
        InformerType.SUCCESS -> Triple(FinanceTheme.colors.successMuted, FinanceTheme.colors.successDefault, Icons.Filled.CheckCircle)
        InformerType.WARNING -> Triple(FinanceTheme.colors.warningMuted, FinanceTheme.colors.warningDefault, Icons.Filled.Warning)
        InformerType.ERROR -> Triple(FinanceTheme.colors.errorMuted, FinanceTheme.colors.errorDefault, Icons.Filled.Error)
    }

    Row(
        modifier = modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .background(bgColor)
            .padding(Spacing.md),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = iconTint
        )

        Spacer(modifier = Modifier.width(Spacing.sm))

        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = FinanceTypography.label1_strong,
                color = FinanceTheme.colors.textDefault
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = message,
                style = FinanceTypography.body2,
                color = FinanceTheme.colors.textSoft
            )
        }
    }
}

@Preview
@Composable
private fun InformerPreview_Info() {
    FinanceTrackerTheme {
        Informer(title = "Информация", message = "Обновите приложение", type = InformerType.INFO)
    }
}

@Preview
@Composable
private fun InformerPreview_Success() {
    FinanceTrackerTheme {
        Informer(title = "Успех", message = "Операция выполнена", type = InformerType.SUCCESS)
    }
}

@Preview
@Composable
private fun InformerPreview_Warning() {
    FinanceTrackerTheme {
        Informer(title = "Внимание", message = "Мало места", type = InformerType.WARNING)
    }
}

@Preview
@Composable
private fun InformerPreview_Error() {
    FinanceTrackerTheme {
        Informer(title = "Ошибка", message = "Что-то пошло не так", type = InformerType.ERROR)
    }
}
