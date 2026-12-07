package com.example.marle.core.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.marle.core.ui.R
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.AppIcon24

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomNavigationBar(
    title: String?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleAlpha: Float = 1f,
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
            // null — экран сам рисует крупный заголовок в контенте (см. History)
            if (title != null || subtitle != null) {
                Column(
                    modifier = Modifier.alpha(titleAlpha),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    if (title != null) {
                        Text(
                            text = title,
                            color = FinanceTheme.colors.textDefault,
                            style = FinanceTypography.h5,
                        )
                    }
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            color = FinanceTheme.colors.textSoft,
                            style = FinanceTypography.label2,
                        )
                    }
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
    AppIcon24(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
}

@Composable
fun CloseIcon() {
    AppIcon24(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
}

@Composable
fun SearchIcon() {
    AppIcon24(Icons.Rounded.Search, contentDescription = stringResource(R.string.nav_search))
}

@Composable
fun AddIcon() {
    AppIcon24(Icons.Rounded.Add, contentDescription = stringResource(R.string.add))
}

@Composable
fun DeleteIcon() {
    AppIcon24(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete))
}

@Composable
fun EditIcon() {
    AppIcon24(Icons.Rounded.Edit, contentDescription = stringResource(R.string.edit))
}

@Composable
fun MenuIcon() {
    AppIcon24(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.menu))
}

@Composable
fun CategoryIcon() {
    AppIcon24(Icons.Rounded.Category, contentDescription = stringResource(R.string.categories_title))
}

@Composable
fun HistoryIcon() {
    AppIcon24(Icons.AutoMirrored.Rounded.List, contentDescription = stringResource(R.string.tab_history))
}

@Composable
fun GoalsIcon() {
    AppIcon24(Icons.Rounded.AccountBalance, contentDescription = stringResource(R.string.goals_title))
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun CustomNavigationBarPreview_Simple() {
    MarleTheme {
        CustomNavigationBar(
            title = "Заголовок",
            leftIcon = { BackIcon() },
            leftAction = {}
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun CustomNavigationBarPreview_WithSubtitle() {
    MarleTheme {
        CustomNavigationBar(
            title = "Заголовок",
            subtitle = "Подзаголовок",
            leftIcon = { BackIcon() },
            leftAction = {},
            rightIcon1 = { SearchIcon() },
            rightAction1 = {}
        )
    }
}
