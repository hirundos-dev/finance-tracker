package com.example.marle.feature.categories

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.presentation.CategoriesViewModel
import com.example.marle.core.ui.VisualSelection
import com.example.marle.core.ui.availableIcons
import com.example.marle.core.ui.openVisualPicker
import com.example.marle.core.ui.rememberVisualSelectionResult
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BarBackground
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.VisualSelectionRow
import com.example.marle.data.TransactionType

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddCategoryScreen(
    categoriesViewModel: CategoriesViewModel,
    navController: NavController
) {
    AddCategoryScreenContent(
        navController = navController,
        onAddCategory = { name, keywords, iconName, colorIndex, imageUri ->
            categoriesViewModel.addCategory(
                name = name,
                type = TransactionType.EXPENSE,
                keywords = keywords,
                iconName = iconName,
                colorIndex = colorIndex,
                imageUri = imageUri
            )
        }
    )
}

/** `internal` — чтобы экранные тесты видели состояние без ViewModel и навигации. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun AddCategoryScreenContent(
    navController: NavController,
    onAddCategory: (name: String, keywords: String, iconName: String, colorIndex: Int, imageUri: Uri?) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var keywords by rememberSaveable { mutableStateOf("") }
    var selectedIconName by rememberSaveable { mutableStateOf(availableIcons.firstOrNull()?.name ?: "") }
    var selectedColorIndex by rememberSaveable { mutableIntStateOf(0) }
    var imagePath by rememberSaveable { mutableStateOf("") }
    var pickedImageUri by rememberSaveable { mutableStateOf<String?>(null) }

    val visualResult = rememberVisualSelectionResult(navController)
    LaunchedEffect(visualResult) {
        val selection = visualResult ?: return@LaunchedEffect
        selectedIconName = selection.iconName
        selectedColorIndex = selection.colorIndex
        imagePath = selection.imagePath
        pickedImageUri = selection.pickedImageUri
    }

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
                                onAddCategory(
                                    trimmed,
                                    keywords,
                                    selectedIconName,
                                    selectedColorIndex,
                                    pickedImageUri?.let(Uri::parse)
                                )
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
            VisualSelectionRow(
                iconName = selectedIconName,
                colorIndex = selectedColorIndex,
                imagePath = imagePath,
                pickedImageUri = pickedImageUri,
                onClick = {
                    navController.openVisualPicker(
                        VisualSelection(
                            iconName = selectedIconName,
                            colorIndex = selectedColorIndex,
                            imagePath = imagePath,
                            pickedImageUri = pickedImageUri
                        )
                    )
                }
            )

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
            onAddCategory = { _, _, _, _, _ -> }
        )
    }
}
