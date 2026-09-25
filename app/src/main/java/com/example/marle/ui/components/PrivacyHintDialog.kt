package com.example.marle.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.marle.R
import com.example.marle.ui.theme.FinanceTheme
import com.example.marle.ui.theme.MarleTheme

@Composable
fun PrivacyHintDialog(
    onGotIt: () -> Unit,
    onNeverAgain: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onGotIt,
        icon = {
            AppIcon24(
                imageVector = Icons.Default.VisibilityOff,
                contentDescription = null,
                tint = FinanceTheme.colors.brandDefault
            )
        },
        title = {
            Text(text = stringResource(R.string.privacy_hint_title))
        },
        text = {
            Text(text = stringResource(R.string.privacy_hint_message))
        },
        confirmButton = {
            TextButton(onClick = onGotIt) {
                Text(text = stringResource(R.string.privacy_hint_got_it))
            }
        },
        dismissButton = {
            TextButton(onClick = onNeverAgain) {
                Text(text = stringResource(R.string.privacy_hint_never))
            }
        }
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