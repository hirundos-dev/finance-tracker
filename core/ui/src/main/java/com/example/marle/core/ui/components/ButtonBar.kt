package com.example.marle.core.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.example.marle.core.designsystem.tokens.Spacing
import androidx.compose.material3.Text
import androidx.compose.ui.tooling.preview.Preview
import com.example.marle.core.designsystem.theme.MarleTheme

enum class BarOrientation { VERTICAL, HORIZONTAL }

/** Нижний отступ бара: в шторке его гасит собственный padding контента. */
val LocalButtonBarBottomPadding = staticCompositionLocalOf { Spacing.sm }

/**
 * Системный жест-бар бар учитывает сам (Figma `buttonBar` → слой `navigation-bar`).
 * В [UniversalBottomSheet] инсет уже применил `ModalBottomSheet`, иначе отступ удвоится.
 */
val LocalButtonBarAppliesNavigationInset = staticCompositionLocalOf { true }

/**
 * Нижний бар экрана по Figma `buttonBar` (`6966:25389`): группа кнопок +
 * отступ от системной навигации. Собственной заливки у бара нет — макет его
 * прозрачным, поэтому фон компонент не рисует: он живёт в `Scaffold(bottomBar)`,
 * где высоту резервирует `Scaffold` и контент под бар не проезжает.
 */
@Composable
fun ButtonBar(
    modifier: Modifier = Modifier,
    orientation: BarOrientation = BarOrientation.VERTICAL,
    primaryButton: @Composable () -> Unit,
    secondaryButton: @Composable (() -> Unit)? = null
) {
    val navInsetMod =
        if (LocalButtonBarAppliesNavigationInset.current) Modifier.navigationBarsPadding() else Modifier

    when (orientation) {
        BarOrientation.VERTICAL -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    // Системный жест-бар: контент бар не должен заезжать под него.
                    .then(navInsetMod)
                    // Figma `buttonBar` → `wrapperContent` 8 сверху/снизу + `fsu.buttonGroup`
                    // 16 по горизонтали; зазор между кнопками — 8.
                    .padding(
                        start = Spacing.md,
                        end = Spacing.md,
                        top = Spacing.sm,
                        bottom = LocalButtonBarBottomPadding.current
                    ),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Box(Modifier.fillMaxWidth()) { primaryButton() }
                if (secondaryButton != null) {
                    Box(Modifier.fillMaxWidth()) { secondaryButton() }
                }
            }
        }
        BarOrientation.HORIZONTAL -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .then(navInsetMod)
                    .padding(
                        start = Spacing.md,
                        end = Spacing.md,
                        top = Spacing.sm,
                        bottom = LocalButtonBarBottomPadding.current
                    ),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                // Figma `fsu.buttonGroup` (vertical=no): вторичная кнопка слева, основная справа.
                if (secondaryButton != null) {
                    Box(Modifier.weight(1f)) { secondaryButton() }
                }
                Box(Modifier.weight(1f)) { primaryButton() }
            }
        }
    }
}

@Preview
@Composable
private fun ButtonBarPreview_Vertical() {
    MarleTheme {
        ButtonBar(
            primaryButton = { Button(onClick = {}) { Text("Сохранить") } },
            secondaryButton = { Button(onClick = {}, variant = ButtonVariant.SECONDARY) { Text("Отмена") } }
        )
    }
}
