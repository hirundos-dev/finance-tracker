package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.tokens.Spacing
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
    header: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = skipPartiallyExpanded
    )

    if (isOpen) {
        ModalBottomSheet(
            onDismissRequest = {
                scope.launch { sheetState.hide() }.invokeOnCompletion {
                    if (!sheetState.isVisible) {
                        onDismiss()
                    }
                }
            },
            sheetState = sheetState,
            containerColor = FinanceTheme.colors.backgroundElevated01,
            dragHandle = { /* hidden — panelHeader предоставляет свой драг-хэндл */ },
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                PanelHeader(
                    state = if (isScrollable) PanelHeaderState.DEFAULT else PanelHeaderState.DRAG,
                    onClose = if (header == null) {
                        {
                            scope.launch { sheetState.hide() }.invokeOnCompletion {
                                if (!sheetState.isVisible) onDismiss()
                            }
                        }
                    } else null
                )

                header?.let {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg)
                            .padding(bottom = Spacing.sm)
                    ) {
                        it()
                    }
                }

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
