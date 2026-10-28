package com.example.marle.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.marle.core.ui.R
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.ui.haptics.LocalHaptics
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.haptics.Haptics
import com.example.marle.core.ui.components.ModalHero

/**
 * Подсказка о скрытии сумм.
 *
 * Раньше была на Material3 `AlertDialog` — единственный чужеродный диалог в
 * приложении (TextButton вместо нашей [Button], центрированная компоновка,
 * голая иконка в шапке). Переведена на [ModalCard], чтобы структура оверлеев
 * была одна. Вызов в `MarleApp` не меняется: сигнатура та же.
 */
@Composable
fun PrivacyHintDialog(
    onGotIt: () -> Unit,
    onNeverAgain: () -> Unit
) {
    val haptics = LocalHaptics.current
    ModalCard(
        visible = true,
        onDismiss = onGotIt,
        title = stringResource(R.string.privacy_hint_title),
        description = stringResource(R.string.privacy_hint_message),
        heroImage = {
            ModalHero(imageVector = Icons.Rounded.VisibilityOff)
        },
        primaryAction = ModalCardAction(
            text = stringResource(R.string.privacy_hint_got_it),
            onClick = {
                haptics.confirm()
                onGotIt()
            }
        ),
        secondaryAction = ModalCardAction(
            text = stringResource(R.string.privacy_hint_never),
            onClick = {
                haptics.confirm()
                onNeverAgain()
            },
            type = ModalCardActionType.SECONDARY
        )
    )
}

@Preview
@Composable
private fun PrivacyHintDialogPreview() {
    MarleTheme {
        PrivacyHintDialog(
            onGotIt = {},
            onNeverAgain = {}
        )
    }
}