package com.example.financetrackercompose.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.components.AppTextField
import com.example.financetrackercompose.ui.components.BackIcon
import com.example.financetrackercompose.ui.components.BarBackground
import com.example.financetrackercompose.ui.components.BarOrientation
import com.example.financetrackercompose.ui.components.Button
import com.example.financetrackercompose.ui.components.ButtonBar
import com.example.financetrackercompose.ui.components.ButtonSize
import com.example.financetrackercompose.ui.components.ButtonVariant
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.components.ModalCard
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.availableColors
import com.example.financetrackercompose.data.availableIcons
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.viewmodels.CategoriesViewModel

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditCategoryScreen(
    categoryId: Long,
    categoriesViewModel: CategoriesViewModel,
    navController: NavController
) {
    var name by rememberSaveable { mutableStateOf("") }
    var keywords by rememberSaveable { mutableStateOf("") }
    var selectedIconName by rememberSaveable { mutableStateOf("") }
    var selectedColorIndex by rememberSaveable { mutableStateOf(0) }
    var currentCategory by remember { mutableStateOf<Category?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(categoryId) {
        val cat = categoriesViewModel.getCategoryById(categoryId)
        if (cat != null) {
            currentCategory = cat
            name = cat.name
            keywords = cat.keywords
            selectedIconName = cat.iconName
            selectedColorIndex = cat.colorIndex
        }
        loaded = true
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            val cat = currentCategory
            CustomNavigationBar(
                title = stringResource(R.string.category_edit),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() },
                rightIcon1 = if (cat != null && !cat.isDefault) {
                    {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete),
                            tint = FinanceTheme.colors.errorDefault
                        )
                    }
                } else {
                    null
                },
                rightAction1 = { showDeleteDialog = true }
            )
        },
        bottomBar = {
            ButtonBar(
                background = BarBackground.SEMI_TRANSPARENT,
                primaryButton = {
                    Button(
                        onClick = {
                            val trimmedName = name.trim()
                            if (trimmedName.isNotBlank()) {
                                val cat = (categoriesViewModel.expenseCategories.value.orEmpty() + categoriesViewModel.incomeCategories.value.orEmpty()).find { it.id == categoryId }
                                if (cat != null) {
                                    categoriesViewModel.updateCategory(
                                        cat.copy(name = trimmedName, keywords = keywords, iconName = selectedIconName, colorIndex = selectedColorIndex),
                                        oldName = cat.name
                                    )
                                }
                                navController.popBackStack()
                            }
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY,
                        enabled = name.isNotBlank()
                    ) { Text(stringResource(R.string.save)) }
                },
                secondaryButton = {
                    Button(
                        onClick = { navController.popBackStack() },
                        size = ButtonSize.L,
                        variant = ButtonVariant.SECONDARY
                    ) { Text(stringResource(R.string.cancel)) }
                }
            )
        }
    ) { paddingValues ->
        if (!loaded) return@Scaffold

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
            Text(stringResource(R.string.category_icon_label), style = FinanceTypography.label1, color = FinanceTheme.colors.textSoft)
            Spacer(modifier = Modifier.height(4.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                availableIcons.forEach { iconOption ->
                    val isSelected = selectedIconName == iconOption.name
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) FinanceTheme.colors.brandDefault
                                else FinanceTheme.colors.backgroundSurface03
                            )
                            .then(
                                if (isSelected) Modifier.border(2.dp, Color.White, CircleShape)
                                else Modifier
                            )
                            .clickable { selectedIconName = iconOption.name },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            iconOption.icon,
                            contentDescription = iconOption.name,
                            tint = if (isSelected) Color.White else FinanceTheme.colors.textDefault,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(stringResource(R.string.category_color_label), style = FinanceTypography.label1, color = FinanceTheme.colors.textSoft)
            Spacer(modifier = Modifier.height(4.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                availableColors.forEachIndexed { idx, color ->
                    val isSelected = selectedColorIndex == idx
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(color)
                            .then(
                                if (isSelected) Modifier.border(2.dp, Color.White, CircleShape)
                                else Modifier
                            )
                            .clickable { selectedColorIndex = idx }
                    )
                }
            }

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

    if (showDeleteDialog) {
        ModalCard(
            isVisible = showDeleteDialog,
            onDismiss = { showDeleteDialog = false },
            title = stringResource(R.string.category_delete_dialog_title)
        ) {
            Text(stringResource(R.string.category_delete_dialog_message))
            ButtonBar(
                orientation = BarOrientation.VERTICAL,
                primaryButton = {
                    Button(
                        onClick = {
                            showDeleteDialog = false
                            val cat = currentCategory
                            if (cat != null) {
                                categoriesViewModel.deleteCategory(cat)
                            }
                            navController.popBackStack()
                        },
                        size = ButtonSize.M,
                        variant = ButtonVariant.PRIMARY
                    ) { Text(stringResource(R.string.delete)) }
                },
                secondaryButton = {
                    Button(
                        onClick = { showDeleteDialog = false },
                        size = ButtonSize.M,
                        variant = ButtonVariant.SECONDARY
                    ) { Text(stringResource(R.string.cancel)) }
                }
            )
        }
    }
}
