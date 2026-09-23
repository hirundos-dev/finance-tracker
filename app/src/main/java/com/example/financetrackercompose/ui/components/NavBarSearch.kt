package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavBarSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    focusRequester: FocusRequester? = null
) {
    TopAppBar(
        title = {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = if (focusRequester != null) {
                    Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                } else {
                    Modifier.fillMaxWidth()
                },
                singleLine = true,
                textStyle = FinanceTypography.h5.copy(color = FinanceTheme.colors.textDefault),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                decorationBox = { innerTextField ->
                    Box {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = FinanceTheme.colors.textSoft,
                                style = FinanceTypography.h5
                            )
                        }
                        innerTextField()
                    }
                }
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                AppIcon24(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = FinanceTheme.colors.textDefault
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = FinanceTheme.colors.backgroundSurface02
        ),
        modifier = modifier,
        windowInsets = TopAppBarDefaults.windowInsets
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun NavBarSearchPreview() {
    FinanceTrackerTheme {
        NavBarSearch(
            query = "",
            onQueryChange = {},
            onBack = {},
            placeholder = "РџРѕРёСЃРє..."
        )
    }
}
