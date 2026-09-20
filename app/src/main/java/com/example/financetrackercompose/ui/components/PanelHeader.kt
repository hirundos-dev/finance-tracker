package com.example.financetrackercompose.ui.components

import com.example.financetrackercompose.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing

enum class PanelHeaderState { DEFAULT, DRAG, DOWN_POINT }

@Composable
fun PanelHeader(
    modifier: Modifier = Modifier,
    state: PanelHeaderState = PanelHeaderState.DEFAULT,
    title: (@Composable () -> Unit)? = null,
    onClose: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(FinanceTheme.colors.backgroundElevated01)
    ) {
        // Полоса драг-хэндла: 16dp, центральный пил по центру (Material-стандарт)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(Radius.full))
                    .background(
                        when (state) {
                            PanelHeaderState.DRAG -> FinanceTheme.colors.brandDefault
                            else -> FinanceTheme.colors.outlineSoft
                        }
                    )
            )
        }

        // Сам header 56dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = Spacing.lg, end = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (title != null) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    title()
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            when (state) {
                PanelHeaderState.DOWN_POINT -> Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = FinanceTheme.colors.textMuted,
                    modifier = Modifier.size(24.dp)
                )
                else -> Unit
            }

            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = FinanceTheme.colors.textMuted
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PanelHeaderPreview_Default() {
    FinanceTrackerTheme {
        PanelHeader(title = { Text("Заголовок", style = FinanceTypography.label1_strong) }, onClose = {})
    }
}