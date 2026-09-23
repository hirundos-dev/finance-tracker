package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomNavigationBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leftIcon: @Composable (() -> Unit)? = null,
    leftAvatar: @Composable (() -> Unit)? = null,
    leftAction: () -> Unit = {},
    rightIcon1: @Composable (() -> Unit)? = null,
    rightAction1: () -> Unit = {},
    rightIcon2: @Composable (() -> Unit)? = null,
    rightAction2: () -> Unit = {}
) {
    TopAppBar(
        title = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                Text(
                    text = title,
                    color = FinanceTheme.colors.textDefault,
                    style = FinanceTypography.h5,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        color = FinanceTheme.colors.textSoft,
                        style = FinanceTypography.label2,
                    )
                }
            }
        },
        navigationIcon = {
            if (leftAvatar != null) {
                IconButton(onClick = leftAction) {
                    leftAvatar()
                }
            } else if (leftIcon != null) {
                IconButton(onClick = leftAction) {
                    leftIcon()
                }
            }
        },
        actions = {
            if (rightIcon1 != null) {
                IconButton(onClick = rightAction1) {
                    rightIcon1()
                }
            }
            if (rightIcon2 != null) {
                IconButton(onClick = rightAction2) {
                    rightIcon2()
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = FinanceTheme.colors.backgroundSurface02
        ),
        modifier = modifier
    )
}

@Composable
fun BackIcon() {
    AppIcon24(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
}

@Composable
fun CloseIcon() {
    AppIcon24(Icons.Default.Close, contentDescription = stringResource(R.string.close))
}

@Composable
fun SearchIcon() {
    AppIcon24(Icons.Default.Search, contentDescription = stringResource(R.string.nav_search))
}

@Composable
fun AddIcon() {
    AppIcon24(Icons.Default.Add, contentDescription = stringResource(R.string.add))
}

@Composable
fun DeleteIcon() {
    AppIcon24(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
}

@Composable
fun EditIcon() {
    AppIcon24(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
}

@Composable
fun MenuIcon() {
    AppIcon24(Icons.Default.MoreVert, contentDescription = stringResource(R.string.menu))
}

@Composable
fun CategoryIcon() {
    AppIcon24(Icons.Default.Category, contentDescription = stringResource(R.string.categories_title))
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun CustomNavigationBarPreview_Simple() {
    FinanceTrackerTheme {
        CustomNavigationBar(
            title = "Р—Р°РіРѕР»РѕРІРѕРє",
            leftIcon = { BackIcon() },
            leftAction = {}
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun CustomNavigationBarPreview_WithSubtitle() {
    FinanceTrackerTheme {
        CustomNavigationBar(
            title = "Р—Р°РіРѕР»РѕРІРѕРє",
            subtitle = "РџРѕРґР·Р°РіРѕР»РѕРІРѕРє",
            leftIcon = { BackIcon() },
            leftAction = {},
            rightIcon1 = { SearchIcon() },
            rightAction1 = {}
        )
    }
}
