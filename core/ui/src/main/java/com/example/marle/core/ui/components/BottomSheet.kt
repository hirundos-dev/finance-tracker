package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import kotlinx.coroutines.launch

/**
 * Шторка на всю высоту обязана открываться сразу полностью: на якоре
 * `PartiallyExpanded` видна только половина контента, поэтому нижний
 * [ButtonBar] оказывается за границей экрана.
 */
internal fun sheetSkipsPartialExpansion(
    skipPartiallyExpanded: Boolean,
    fillMaxHeight: Boolean
): Boolean = skipPartiallyExpanded || fillMaxHeight

/**
 * Универсальная модальная нижняя шторка (ModalBottomSheet).
 *
 * @param isOpen управляет видимостью шторки. Изменение с `true` на `false` извне
 *   убирает шторку из композиции без анимации скрытия — для анимированного
 *   закрытия используйте пути, идущие через [onDismiss] (кнопка закрытия, свайп).
 * @param onDismiss вызывается после того, как шторка полностью скрыта.
 * @param skipPartiallyExpanded пропускает полураскрытое состояние — шторка
 *   открывается сразу полностью.
 * @param isScrollable оборачивает контент в [verticalScroll]. При этом
 *   `Modifier.weight(...)` внутри [content] работать не будет — используйте
 *   `isScrollable = false`, если нужен вес.
 * @param fillMaxHeight заставляет контент заполнить высоту шторки. Внутри
 *   [ModalBottomSheet] применять осторожно: максимум ограничения шторки может
 *   не совпадать с высотой экрана. Шторка на всю высоту не имеет смысла
 *   в полураскрытом состоянии (якорь `PartiallyExpanded` оставляет видимой
 *   половину контента, и нижние кнопки уезжают за границу экрана), поэтому
 *   при `true` полураскрытие отключается принудительно.
 * @param title опциональный заголовок. При `null` отображается только драг-хэндл.
 * @param content содержимое шторки. Receiver — [ColumnScope].
 */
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
        skipPartiallyExpanded = sheetSkipsPartialExpansion(skipPartiallyExpanded, fillMaxHeight)
    )

    // Анимированное скрытие + вызов onDismiss после завершения анимации.
    // Используется как для кнопки закрытия, так и для onDismissRequest.
    val hideAndDismiss: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) {
                onDismiss()
            }
        }
    }

    if (isOpen) {
        val sheetShape = RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp,
            bottomStart = 0.dp,
            bottomEnd = 0.dp
        )
        ModalBottomSheet(
            onDismissRequest = hideAndDismiss,
            sheetState = sheetState,
            // Figma bs.bottomSheet: тело — background/surface/01.
            containerColor = FinanceTheme.colors.backgroundSurface01,
            // Figma bs.bottomSheet: скругление только сверху 24dp, снизу 0.
            shape = sheetShape,
            // Хэндл рисуем сами по Figma bs.bottomSheet, а не средствами Material.
            dragHandle = { },
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // Figma bs.bottomSheet: обводка 1 dp overlay/static-light/mute.
                    .border(
                        width = 1.dp,
                        color = FinanceTheme.colors.alphaWhiteMuted,
                        shape = sheetShape
                    )
            ) {
                // Figma bs.handle: полоса 20 dp с плашкой 32×4 на neutral/muted.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(Radius.full))
                            .background(FinanceTheme.colors.neutralMuted)
                    )
                }

                val headerState =
                    if (isScrollable) PanelHeaderState.DEFAULT else PanelHeaderState.DRAG

                if (title != null) {
                    PanelHeader(
                        state = headerState,
                        onClose = hideAndDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        title = {
                            Text(
                                text = title,
                                style = FinanceTypography.h2,
                                color = FinanceTheme.colors.textDefault,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                } else {
                    PanelHeader(
                        state = headerState,
                        onClose = null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val contentModifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillMaxHeight) Modifier.fillMaxHeight() else Modifier)
                    .padding(start = Spacing.md, end = Spacing.md, bottom = Spacing.lg)

                // В шторке нижний отступ уже задан контентом: гасим собственный отступ ButtonBar.
                // Системный инсет навигации тоже уже применил ModalBottomSheet.
                CompositionLocalProvider(
                    LocalButtonBarBottomPadding provides 0.dp,
                    LocalButtonBarAppliesNavigationInset provides false
                ) {
                    if (isScrollable) {
                        Column(
                            modifier = contentModifier.verticalScroll(rememberScrollState())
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