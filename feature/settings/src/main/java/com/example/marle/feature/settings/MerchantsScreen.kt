package com.example.marle.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.categoryColors
import com.example.marle.core.presentation.MerchantViewModel
import com.example.marle.core.ui.availableIconsByName
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.AppSearchField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.EntityAvatar
import com.example.marle.core.ui.components.EntityRow
import com.example.marle.core.ui.components.ModalCard
import com.example.marle.core.ui.components.ModalCardAction
import com.example.marle.core.ui.components.ModalHero
import com.example.marle.core.ui.components.merchantLogoResOrNull
import com.example.marle.core.ui.components.rememberVisualImageModel
import com.example.marle.core.ui.haptics.LocalHaptics
import com.example.marle.core.ui.merchantLabel
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.data.Merchant
import com.example.marle.core.ui.R as CoreUiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MerchantsScreen(
    merchantViewModel: MerchantViewModel,
    navController: NavController
) {
    val merchants by merchantViewModel.merchants.collectAsStateWithLifecycle()
    MerchantsScreenContent(
        merchants = merchants,
        navController = navController,
        onDelete = { merchantViewModel.delete(it) }
    )
}

@Composable
private fun merchantLabels(merchants: List<Merchant>): List<Pair<Merchant, String>> {
    val labeled = ArrayList<Pair<Merchant, String>>(merchants.size)
    for (merchant in merchants) labeled += merchant to merchantLabel(merchant)
    return labeled
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MerchantsScreenContent(
    merchants: List<Merchant>,
    navController: NavController,
    onDelete: (Merchant) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var pendingDeleteId by rememberSaveable { mutableLongStateOf(-1L) }
    val pendingDelete = merchants.firstOrNull { it.id == pendingDeleteId }

    // `merchantLabel` — @Composable, поэтому локализованные подписи собираются
    // в composable-контексте, а фильтр по ним уже чистый (без composable-лямбд).
    val labeled = merchantLabels(merchants)
    val visible = labeled.filter { it.second.contains(query, ignoreCase = true) }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.merchants_screen_title),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            AppSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.merchants_search_placeholder)
            )

            if (visible.isEmpty()) {
                EmptyState(
                    painter = painterResource(CoreUiR.drawable.empty_state),
                    title = stringResource(R.string.merchants_empty_title),
                    description = stringResource(R.string.merchants_empty_hint),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visible, key = { it.first.id }) { (merchant, label) ->
                        EntityRow(
                            avatar = {
                                val (background, foreground) = categoryColors(merchant.colorIndex)
                                EntityAvatar(
                                    imageModel = rememberVisualImageModel(merchant.imagePath),
                                    imageRes = merchantLogoResOrNull(merchant.presetKey),
                                    icon = availableIconsByName[merchant.iconName]?.icon
                                        ?: Icons.Rounded.Category,
                                    background = background,
                                    size = 40.dp,
                                    tint = foreground,
                                    contentDescription = label
                                )
                            },
                            title = label,
                            trailing = if (merchant.isCustom) {
                                {
                                    IconButton(onClick = { pendingDeleteId = merchant.id }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = stringResource(CoreUiR.string.delete),
                                            tint = FinanceTheme.colors.errorDefault
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            onClick = {
                                navController.navigate(Screen.EditMerchant(merchant.id).route) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }
            }

            ButtonBar(
                primaryButton = {
                    Button(
                        onClick = {
                            navController.navigate(Screen.AddMerchant.route) { launchSingleTop = true }
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY,
                        icon = {
                            AppIcon24(
                                Icons.Rounded.Add,
                                contentDescription = stringResource(CoreUiR.string.add)
                            )
                        }
                    ) { Text(stringResource(R.string.merchants_add_button)) }
                }
            )
        }
    }

    if (pendingDelete != null) {
        val haptics = LocalHaptics.current
        ModalCard(
            visible = true,
            onDismiss = { pendingDeleteId = -1L },
            title = stringResource(R.string.merchant_form_delete_title),
            description = stringResource(R.string.merchant_form_delete_message),
            heroImage = {
                ModalHero(
                    imageVector = Icons.Rounded.Delete,
                    backgroundColor = FinanceTheme.colors.errorSoft,
                    tint = FinanceTheme.colors.errorDefault
                )
            },
            primaryAction = ModalCardAction(
                text = stringResource(CoreUiR.string.delete),
                onClick = {
                    haptics.confirm()
                    pendingDeleteId = -1L
                    onDelete(pendingDelete)
                }
            ),
            secondaryAction = ModalCardAction(
                text = stringResource(CoreUiR.string.cancel),
                onClick = { pendingDeleteId = -1L }
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun MerchantsScreenPreview() {
    MarleTheme {
        MerchantsScreenContent(
            merchants = listOf(
                Merchant(id = 1, name = "pyaterochka", presetKey = "pyaterochka", isCustom = false),
                Merchant(id = 2, name = "Кофейня", keywords = "кофе", isCustom = true)
            ),
            navController = rememberNavController(),
            onDelete = {}
        )
    }
}
