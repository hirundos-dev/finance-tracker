package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing
import androidx.compose.ui.tooling.preview.Preview
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme

@Composable
fun ErrorBlock(
    modifier: Modifier = Modifier,
    title: String? = null,
    message: String? = null,
    onRetry: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.lg))
            .background(FinanceTheme.colors.errorMuted)
            .padding(Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AppIcon24(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = FinanceTheme.colors.errorDefault
        )

        Spacer(modifier = Modifier.height(Spacing.sm))

        if (title != null) {
            Text(
                text = title,
                style = FinanceTypography.label1_strong,
                color = FinanceTheme.colors.errorDefault
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
        }

        if (message != null) {
            Text(
                text = message,
                style = FinanceTypography.body2,
                color = FinanceTheme.colors.textSoft
            )
        }

        if (onRetry != null) {
            Spacer(modifier = Modifier.height(Spacing.md))
            Button(
                onClick = onRetry,
                variant = ButtonVariant.SECONDARY
            ) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

@Preview
@Composable
private fun ErrorBlockPreview() {
    FinanceTrackerTheme {
        ErrorBlock(
            title = "РћС€РёР±РєР°",
            message = "РќРµ СѓРґР°Р»РѕСЃСЊ Р·Р°РіСЂСѓР·РёС‚СЊ РґР°РЅРЅС‹Рµ"
        )
    }
}

@Preview
@Composable
private fun ErrorBlockPreview_WithRetry() {
    FinanceTrackerTheme {
        ErrorBlock(
            title = "РћС€РёР±РєР° СЃРµС‚Рё",
            message = "РџСЂРѕРІРµСЂСЊС‚Рµ РїРѕРґРєР»СЋС‡РµРЅРёРµ Рє РёРЅС‚РµСЂРЅРµС‚Сѓ",
            onRetry = {}
        )
    }
}
