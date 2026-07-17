package com.example.financetrackercompose.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography

/**
 * Гибкая навигационная панель
 *
 * @param title - заголовок (обязательный)
 * @param subtitle - подзаголовок (опционально)
 * @param leftIcon - иконка слева (опционально)
 * @param leftAvatar - аватар слева (опционально, приоритет выше чем leftIcon)
 * @param leftAction - действие при нажатии на левый элемент
 * @param rightIcon1 - первая иконка справа (опционально)
 * @param rightAction1 - действие для первой иконки
 * @param rightIcon2 - вторая иконка справа (опционально)
 * @param rightAction2 - действие для второй иконки
 * @param modifier - модификатор
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomNavigationBar(
    title: String,
    subtitle: String? = null,
    leftIcon: @Composable (() -> Unit)? = null,
    leftAvatar: @Composable (() -> Unit)? = null,  // ← исправлено: Avatar -> @Composable (() -> Unit)?
    leftAction: () -> Unit = {},
    rightIcon1: @Composable (() -> Unit)? = null,
    rightAction1: () -> Unit = {},
    rightIcon2: @Composable (() -> Unit)? = null,
    rightAction2: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    TopAppBar(
        title = {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp)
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

// ===== УДОБНЫЕ КОМПОНЕНТЫ ДЛЯ ИКОНОК =====

@Composable
fun BackIcon() {
    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
}

@Composable
fun CloseIcon() {
    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
}

@Composable
fun SearchIcon() {
    Icon(Icons.Default.Search, contentDescription = stringResource(R.string.nav_search))
}

@Composable
fun AddIcon() {
    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add))
}

@Composable
fun DeleteIcon() {
    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
}

@Composable
fun EditIcon() {
    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
}

@Composable
fun MenuIcon() {
    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.menu))
}

@Composable
fun CategoryIcon() {
    Icon(Icons.Default.Category, contentDescription = stringResource(R.string.categories_title))
}