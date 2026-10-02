package com.example.marle.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.R
import com.example.marle.ui.theme.FinanceTheme
import com.example.marle.ui.theme.MarleTheme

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
    ModalCard(
        visible = true,
        onDismiss = onGotIt,
        title = stringResource(R.string.privacy_hint_title),
        description = stringResource(R.string.privacy_hint_message),
        heroImage = {
            // Слот hero — контейнер 120.dp без выравнивания, поэтому центр задаём здесь.
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(FinanceTheme.colors.brandSoft),
                    contentAlignment = Alignment.Center
                ) {
                    AppIcon24(
                        imageVector = Icons.Default.VisibilityOff,
                        contentDescription = null,
                        tint = FinanceTheme.colors.brandDefault
                    )
                }
            }
        },
        primaryAction = ModalCardAction(
            text = stringResource(R.string.privacy_hint_got_it),
            onClick = onGotIt
        ),
        secondaryAction = ModalCardAction(
            text = stringResource(R.string.privacy_hint_never),
            onClick = onNeverAgain,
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