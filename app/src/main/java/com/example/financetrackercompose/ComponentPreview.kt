package com.example.financetrackercompose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.components.*
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme

// ===== ПРЕВЬЮ ВСЕХ СОСТОЯНИЙ КОМПОНЕНТА =====

@Preview(name = "Navigation Bar - Simple", showBackground = true)
@Composable
fun PreviewNavBarSimple() {
    FinanceTrackerTheme {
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
    FinanceTrackerTheme {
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
    FinanceTrackerTheme {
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
    FinanceTrackerTheme {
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
    FinanceTrackerTheme {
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
    FinanceTrackerTheme {
        var selected by remember { mutableStateOf("Все") }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selected == "Все",
                onClick = { selected = "Все" },
                label = { Text("Все") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = selected == "Доходы",
                onClick = { selected = "Доходы" },
                label = { Text("Доходы") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = selected == "Расходы",
                onClick = { selected = "Расходы" },
                label = { Text("Расходы") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}