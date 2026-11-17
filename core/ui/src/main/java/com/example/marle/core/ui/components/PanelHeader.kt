package com.example.marle.core.ui.components

import com.example.marle.core.ui.R
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.AppIcon16
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.R as CoreUiR

enum class PanelHeaderState { DEFAULT, DRAG, DOWN_POINT }

@Composable
fun PanelHeader(
    modifier: Modifier = Modifier,
    state: PanelHeaderState = PanelHeaderState.DEFAULT,
    title: (@Composable () -> Unit)? = null,
    onClose: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Figma ℹ️ fsu.panelHeader: 390×56, заголовок с 16 слева и 8 сверху,
                // крестик 48 прижат к правому краю с отступом 4 и к верху строки.
                .padding(start = Spacing.md, end = Spacing.xs, top = 0.dp, bottom = Spacing.sm),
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
                PanelHeaderState.DOWN_POINT -> AppIcon24(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = FinanceTheme.colors.textMuted
                )
                else -> Unit
            }

            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(48.dp)
                ) {
                    // Figma bs.panelHeader: круг 24 dp на neutral/muted с крестиком.
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(FinanceTheme.colors.neutralMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIcon16(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(CoreUiR.string.close),
                            tint = FinanceTheme.colors.textDefault
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun PanelHeaderPreview_Default() {
    MarleTheme {
        PanelHeader(title = { Text("Заголовок", style = FinanceTypography.h2) }, onClose = {})
    }
}