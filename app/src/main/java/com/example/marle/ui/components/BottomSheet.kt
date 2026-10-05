package com.example.marle.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.ui.theme.FinanceTheme
import com.example.marle.ui.theme.MarleTheme
import com.example.marle.ui.theme.FinanceTypography
import com.example.marle.ui.tokens.Spacing
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalBottomSheet(
    modifier: Modifier = Modifier,
    isOpen: Boolean,
    onDismiss: () -> Unit,
    skipPartiallyExpanded: Boolean = false,
    isScrollable: Boolean = true,
    fillMaxHeight: Boolean = false,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = skipPartiallyExpanded
    )
    val dismissSheet: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) {
                onDismiss()
            }
        }
    }

    if (isOpen) {
        ModalBottomSheet(
            onDismissRequest = dismissSheet,
            sheetState = sheetState,
            containerColor = FinanceTheme.colors.backgroundElevated01,
            dragHandle = { /* hidden — panelHeader предоставляет свой драг-хэндл */ },
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                if (title != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg)
                            .padding(bottom = Spacing.sm)
                    ) {
                        PanelHeader(
                            state = if (isScrollable) PanelHeaderState.DEFAULT else PanelHeaderState.DRAG,
                            onClose = dismissSheet,
                            title = {
                                Text(
                                    text = title,
                                    style = FinanceTypography.panelTitle,
                                    color = FinanceTheme.colors.textDefault,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                } else {
                    PanelHeader(
                        state = if (isScrollable) PanelHeaderState.DEFAULT else PanelHeaderState.DRAG,
                        onClose = null
                    )
                }

                // Разделитель шапки и содержимого: в Figma границу даёт top-обводка
                // #FFFFFF поверх тела #F7F7F7. Тело оставлено белым, поэтому линия
                // идёт в outlineSoft — на белом фоне белая линия не видна.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(FinanceTheme.colors.outlineSoft)
                )

                val contentModifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillMaxHeight) Modifier.fillMaxHeight() else Modifier)
                    .padding(horizontal = Spacing.lg)
                    .padding(bottom = Spacing.lg)

                if (isScrollable) {
                    Column(
                        modifier = contentModifier
                            .verticalScroll(rememberScrollState())
                    ) {
                        content()
                    }
                } else {
                    Column(modifier = contentModifier) {
                        content()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun UniversalBottomSheetPreview() {
    MarleTheme {
        UniversalBottomSheet(
            isOpen = true,
            onDismiss = {},
            title = "Детали"
        ) {
            Text(
                text = "Пример содержимого шторки",
                style = FinanceTypography.body2,
                color = FinanceTheme.colors.textSoft
            )
        }
    }
}
