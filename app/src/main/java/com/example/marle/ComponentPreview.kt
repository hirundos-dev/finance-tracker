package com.example.marle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.ui.components.*
import com.example.marle.core.ui.components.*
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.Bar
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.AddIcon
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.SearchIcon
import com.example.marle.core.ui.components.Avatar
import com.example.marle.core.ui.components.Chip

// ===== ПРЕВЬЮ ВСЕХ СОСТОЯНИЙ КОМПОНЕНТА =====

@Preview(name = "Navigation Bar - Simple", showBackground = true)
@Composable
fun PreviewNavBarSimple() {
    MarleTheme {
        CustomNavigationBar(
            title = "Простой заголовок",
            leftIcon = { BackIcon() },
            leftAction = {}
        )
    }
}

@Preview(name = "Navigation Bar - With Subtitle", showBackground = true)
@Composable
fun PreviewNavBarWithSubtitle() {
    MarleTheme {
        CustomNavigationBar(
            title = "История операций",
            subtitle = "Март 2024",
            rightIcon1 = { SearchIcon() },
            rightAction1 = {}
        )
    }
}

@Preview(name = "Navigation Bar - Two Icons", showBackground = true)
@Composable
fun PreviewNavBarTwoIcons() {
    MarleTheme {
        CustomNavigationBar(
            title = "Управление",
            subtitle = "Категории",
            rightIcon1 = { SearchIcon() },
            rightAction1 = {},
            rightIcon2 = { AddIcon() },
            rightAction2 = {}
        )
    }
}



@Preview(name = "Avatar", showBackground = true)
@Composable
fun PreviewAvatar() {
    MarleTheme {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(text = "A")
            Avatar(text = "JD")
            Avatar(text = "Петр")
        }
    }
}
@Preview(name = "Navigation Bar - Max", showBackground = true)
@Composable
fun PreviewNavBarMax() {
    MarleTheme {
        CustomNavigationBar(
            title = "Максимум",
            subtitle = "Подзаголовок",
            leftAvatar = {
                Avatar(
                    text = "U",
                    size = 40
                )
            },
            leftAction = {},
            rightIcon1 = { SearchIcon() },
            rightAction1 = {},
            rightIcon2 = { AddIcon() },
            rightAction2 = {}
        )
    }
}



@Preview(name = "Filter Chips", showBackground = true)
@Composable
fun PreviewFilterChips() {
    MarleTheme {
        var selected by remember { mutableStateOf("Все") }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Chip(
                text = "Все",
                selected = selected == "Все",
                onClick = { selected = "Все" }
            )
            Chip(
                text = "Доходы",
                selected = selected == "Доходы",
                onClick = { selected = "Доходы" }
            )
            Chip(
                text = "Расходы",
                selected = selected == "Расходы",
                onClick = { selected = "Расходы" }
            )
        }
    }
}