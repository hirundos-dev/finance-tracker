package com.example.marle.feature.categories

import com.example.marle.core.ui.R as CoreUiR

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BarBackground
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.ColorPicker
import com.example.marle.core.ui.components.IconPicker
import com.example.marle.data.TransactionType
import com.example.marle.core.ui.availableIcons
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.presentation.CategoriesViewModel

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddCategoryScreen(
    categoriesViewModel: CategoriesViewModel,
    navController: NavController
) {
    AddCategoryScreenContent(
        navController = navController,
        onAddCategory = { name, keywords, iconName, colorIndex ->
            categoriesViewModel.addCategory(name, TransactionType.EXPENSE, keywords, iconName, colorIndex)
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AddCategoryScreenContent(
    navController: NavController,
    onAddCategory: (name: String, keywords: String, iconName: String, colorIndex: Int) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var keywords by rememberSaveable { mutableStateOf("") }
    var selectedIconName by rememberSaveable { mutableStateOf(availableIcons.firstOrNull()?.name ?: "") }
    var selectedColorIndex by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.category_new),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        },
        bottomBar = {
            ButtonBar(
                background = BarBackground.SEMI_TRANSPARENT,
                primaryButton = {
                    Button(
                        onClick = {
                            val trimmed = name.trim()
                            if (trimmed.isNotBlank()) {
                                onAddCategory(trimmed, keywords, selectedIconName, selectedColorIndex)
                                navController.popBackStack()
                            }
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY,
                        enabled = name.isNotBlank()
                    ) { Text(stringResource(R.string.category_add_button)) }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.category_name_label),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))
            IconPicker(selectedIconName, onSelect = { selectedIconName = it })

            Spacer(modifier = Modifier.height(12.dp))
            ColorPicker(selectedColorIndex, onSelect = { selectedColorIndex = it })

            Spacer(modifier = Modifier.height(12.dp))
            AppTextField(
                value = keywords,
                onValueChange = { keywords = it },
                label = stringResource(R.string.category_keywords_label),
                placeholder = stringResource(R.string.category_keywords_placeholder),
                modifier = Modifier.fillMaxWidth(),
                singleLine = false
            )

        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun AddCategoryScreenPreview() {
    MarleTheme {
        AddCategoryScreenContent(
            navController = rememberNavController(),
            onAddCategory = { _, _, _, _ -> }
        )
    }
}
