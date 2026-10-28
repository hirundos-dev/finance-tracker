package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.marle.core.ui.R
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.designsystem.theme.ElevationLevel
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.elevationShadow
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.haptics.LocalHaptics
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.haptics.Haptics
import com.example.marle.core.ui.R as CoreUiR

data class TabItem(
    val label: String,
    val icon: ImageVector
)

private val NavigationBarHeight = 56.dp
private val NavigationBarBottomSpacing = 28.dp
private val AddButtonSize = 48.dp

fun tabIndexForRoute(currentRoute: String?, screens: List<Screen>): Int {
    if (currentRoute == null) return -1
    return screens.indexOfFirst { it.route == currentRoute }
}

@Composable
fun FloatingTabBar(
    items: List<TabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceTheme.colors
    val capsuleShape = RoundedCornerShape(percent = 50)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val capsuleBackground =
        if (isDark) colors.backgroundSurface03 else colors.backgroundSurface01

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md)
            .padding(bottom = NavigationBarBottomSpacing)
            .height(NavigationBarHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(capsuleShape)
                .background(capsuleBackground)
                .border(1.dp, colors.outlineSoft, capsuleShape)
                .elevationShadow(ElevationLevel.LARGE, capsuleShape)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                items.forEachIndexed { index, item ->
                    TabSlot(
                        item = item,
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(Spacing.sm))
        AddSlot(
            onAddClick = onAddClick,
            modifier = Modifier
                .size(AddButtonSize)
                .elevationShadow(ElevationLevel.LARGE, CircleShape)
        )
    }
}

@Composable
private fun RowScope.TabSlot(
    item: TabItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = FinanceTheme.colors
    val contentColor = if (selected) colors.textDefault else colors.textMuted
    val haptics = LocalHaptics.current
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(
                if (selected) colors.neutralDefault.copy(alpha = 0.08f) else Color.Transparent
            )
            // Вкладка: роль + состояние selected, текст — единый фокус-таргет
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = {
                    // Отклик только при смене вкладки: повторный тап по активной
                    // ничего не меняет, тикать не о чем.
                    if (!selected) haptics.select()
                    onClick()
                }
            )
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = contentColor
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.label,
            style = FinanceTypography.caption,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun AddSlot(
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceTheme.colors
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.brandDefault)
            .clickable(onClick = onAddClick),
        contentAlignment = Alignment.Center
    ) {
        AppIcon24(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(CoreUiR.string.add),
            tint = colors.brandOnDefault
        )
    }
}

private val bottomNavItems = listOf(
    Screen.Overview,
    Screen.Settings
)

@Composable
fun MainNavigationBar(
    navController: NavController,
    onAddClick: () -> Unit
) {
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val selectedIndex = tabIndexForRoute(currentRoute, bottomNavItems)
    val items = bottomNavItems.map { screen ->
        TabItem(label = navigationTitle(screen), icon = screen.icon ?: Icons.Rounded.Add)
    }
    FloatingTabBar(
        items = items,
        selectedIndex = selectedIndex,
        onSelect = { index ->
            val screen = bottomNavItems[index]
            navController.navigate(screen.route) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
        onAddClick = onAddClick
    )
}

@Composable
private fun navigationTitle(screen: Screen): String = when (screen) {
    Screen.Overview -> stringResource(R.string.nav_overview)
    Screen.Settings -> stringResource(CoreUiR.string.nav_settings)
    else -> ""
}

private val previewItems = listOf(
    TabItem("Финансы", Icons.Rounded.Home),
    TabItem("Настройки", Icons.Rounded.Settings)
)

@Preview
@Composable
private fun FloatingTabBarPreviewLight() {
    MarleTheme {
        FloatingTabBar(
            items = previewItems,
            selectedIndex = 0,
            onSelect = {},
            onAddClick = {}
        )
    }
}

@Preview
@Composable
private fun FloatingTabBarPreviewDark() {
    MarleTheme(darkTheme = true) {
        FloatingTabBar(
            items = previewItems,
            selectedIndex = 1,
            onSelect = {},
            onAddClick = {}
        )
    }
}