package com.example.marle.feature.transactions

import com.example.marle.core.ui.R as CoreUiR

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.BarBackground
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.ChipFlow
import com.example.marle.core.ui.components.AppHeaderH4
import com.example.marle.core.ui.components.AppTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardActions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.data.Category
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.ui.haptics.LocalHaptics
import com.example.marle.data.parseKeywords
import com.example.marle.core.presentation.CategoriesViewModel
import androidx.compose.ui.res.stringResource
import com.example.marle.core.presentation.FinanceViewModel
import com.example.marle.core.common.toMinorUnits
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import com.example.marle.core.ui.haptics.Haptics

private val tokenPattern = Regex("(\\d+\\.?\\d*|[+\\-*/])")
private val mathPattern = Regex("^[\\d\\s+\\-*/.,]+")
private val whitespaceSplitRegex = Regex("\\s+")

// Парсит математическое выражение и возвращает результат (с приоритетом * / перед + -)
fun evaluateExpression(expression: String): Double? {
    return try {
        val cleanExpr = expression.replace(" ", "").replace(",", ".")
        // Шаг 1: токенизируем
        val tokens = tokenPattern.findAll(cleanExpr).map { it.value }.toList()
        if (tokens.isEmpty()) return null

        // Шаг 2: превращаем числа в Double
        val values = mutableListOf<Double>()
        val ops = mutableListOf<Char>()

        var i = 0
        var sign = 1.0
        if (tokens[0] == "+" || tokens[0] == "-") {
            if (tokens[0] == "-") sign = -1.0
            i = 1
        }

        while (i < tokens.size) {
            val token = tokens[i]
            when {
                token[0].isDigit() || token[0] == '.' -> {
                    values.add(token.toDouble() * sign)
                    sign = 1.0
                }
                token in listOf("+", "-", "*", "/") -> ops.add(token[0])
            }
            i++
        }

        // Шаг 3: сначала * и /
        val finalValues = mutableListOf(values[0])
        val finalOps = mutableListOf<Char>()

        for (j in ops.indices) {
            when (ops[j]) {
                '*' -> finalValues[finalValues.lastIndex] = finalValues.last() * values[j + 1]
                '/' -> {
                    if (values[j + 1] == 0.0) return null
                    finalValues[finalValues.lastIndex] = finalValues.last() / values[j + 1]
                }
                else -> {
                    finalOps.add(ops[j])
                    finalValues.add(values[j + 1])
                }
            }
        }

        // Шаг 4: затем + и -
        var result = finalValues[0]
        for (j in finalOps.indices) {
            when (finalOps[j]) {
                '+' -> result += finalValues[j + 1]
                '-' -> result -= finalValues[j + 1]
            }
        }

        result
    } catch (e: Exception) {
        null
    }
}

// Парсит полный ввод
fun parseInputWithMath(input: String): Pair<Double?, String> {
    val mathPart = mathPattern.find(input)?.value ?: return Pair(null, input)
    val result = evaluateExpression(mathPart)
    val comment = input.substring(mathPart.length).trim()
    return Pair(result, comment)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransaction(
    financeViewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    onAddCategory: () -> Unit,
    onSaved: () -> Unit
) {
    val expenseCategories by categoriesViewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by categoriesViewModel.incomeCategories.collectAsStateWithLifecycle()

    AddTransactionContent(
        expenseCategories = expenseCategories.orEmpty(),
        incomeCategories = incomeCategories.orEmpty(),
        onAddTransaction = financeViewModel::addTransaction,
        onAddCategory = onAddCategory,
        onSaved = onSaved
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTransactionContent(
    expenseCategories: List<Category>,
    incomeCategories: List<Category>,
    onAddTransaction: (Transaction) -> Unit,
    onAddCategory: () -> Unit,
    onSaved: () -> Unit
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("") }
    var userPickedCategory by rememberSaveable { mutableStateOf(false) }
    var showError by rememberSaveable { mutableStateOf(false) }

    val haptics = LocalHaptics.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Открываем символьную клавиатуру при запуске экрана
    LaunchedEffect(Unit) {
        delay(100.milliseconds)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val incomeCategoryNames = remember(incomeCategories) { incomeCategories.map { it.name }.toSet() }

    val categories = remember(incomeCategories, expenseCategories) {
        incomeCategories.map { it.name } + expenseCategories.map { it.name }
    }

    val expenseKeywordIndex = remember(expenseCategories) {
        buildKeywordIndex(expenseCategories)
    }
    val incomeKeywordIndex = remember(incomeCategories) {
        buildKeywordIndex(incomeCategories)
    }

    val autoDetectedCategory = remember(inputText, expenseKeywordIndex, incomeKeywordIndex) {
        detectCategoryFromIndex(inputText, expenseKeywordIndex)
            ?: detectCategoryFromIndex(inputText, incomeKeywordIndex)
    }

    LaunchedEffect(autoDetectedCategory?.name) {
        delay(500.milliseconds)
        if (!userPickedCategory) {
            selectedCategory = autoDetectedCategory?.name.orEmpty()
        }
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.transaction_new),
                leftIcon = { BackIcon() },
                leftAction = {
                    keyboardController?.hide()
                    onSaved()
                }
            )
        },
        bottomBar = {
            ButtonBar(
                modifier = Modifier,
                background = BarBackground.SEMI_TRANSPARENT,
                primaryButton = {
                    Button(
                        onClick = {
                            val effectiveCategory = selectedCategory.ifEmpty { autoDetectedCategory?.name.orEmpty() }

                            if (inputText.isNotEmpty() && effectiveCategory.isNotEmpty()) {
                                val (calculatedAmount, description) = parseInputWithMath(inputText)
                                val calculatedMinor = runCatching { calculatedAmount?.toMinorUnits() }.getOrNull()

                                if (calculatedMinor != null && calculatedMinor > 0) {
                                    val transactionType = if (effectiveCategory in incomeCategoryNames) {
                                        TransactionType.INCOME
                                    } else {
                                        TransactionType.EXPENSE
                                    }

                                    val transaction = Transaction(
                                        amountMinor = calculatedMinor,
                                        category = effectiveCategory,
                                        type = transactionType,
                                        date = System.currentTimeMillis(),
                                        note = description
                                    )
                                    onAddTransaction(transaction)
                                    keyboardController?.hide()
                                    onSaved()
                                    haptics.confirm()
                                } else {
                                    val parts = inputText.trim().split(whitespaceSplitRegex, limit = 2)
                                    val amountValue = parts[0].replace(",", ".").toDoubleOrNull()
                                    val amountMinor = runCatching { amountValue?.toMinorUnits() }.getOrNull()

                                    if (amountMinor != null && amountMinor > 0) {
                                        val description = if (parts.size > 1) parts[1] else ""

                                        val transactionType = if (effectiveCategory in incomeCategoryNames) {
                                            TransactionType.INCOME
                                        } else {
                                            TransactionType.EXPENSE
                                        }

                                        val transaction = Transaction(
                                            amountMinor = amountMinor,
                                            category = effectiveCategory,
                                            type = transactionType,
                                            date = System.currentTimeMillis(),
                                            note = description
                                        )
                                        onAddTransaction(transaction)
                                        keyboardController?.hide()
                                        onSaved()
                                        haptics.confirm()
                                    } else {
                                        showError = true
                                        haptics.error()
                                    }
                                }
                            } else {
                                showError = true
                                haptics.error()
                            }
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY
                    ) { Text(stringResource(CoreUiR.string.save)) }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppTextField(
                value = inputText,
                onValueChange = {
                    inputText = it
                    showError = false
                },
                label = stringResource(R.string.transaction_amount_label),
                placeholder = stringResource(R.string.transaction_amount_placeholder),
                supportingText = if (showError) stringResource(R.string.transaction_validation_error) else null,
                isError = showError,
                singleLine = false,
                isClearable = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { keyboardController?.hide() }
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            AppHeaderH4(title = stringResource(R.string.transaction_category_label))

            Spacer(modifier = Modifier.height(8.dp))

            ChipFlow(
                items = categories,
                selectedItem = selectedCategory,
                onItemClick = {
                    userPickedCategory = true
                    selectedCategory = it
                },
                trailingContent = { AddCategoryChip(onClick = onAddCategory) }
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun AddCategoryChip(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(Radius.md))
            .background(FinanceTheme.colors.neutralMuted)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AppIcon24(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(CoreUiR.string.add),
            tint = FinanceTheme.colors.textDefault
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun AddTransactionPreview() {
    MarleTheme {
        AddTransactionContent(
            expenseCategories = listOf(
                Category(id = 1, name = "Продукты", keywords = "еда продукты", type = TransactionType.EXPENSE),
                Category(id = 2, name = "Транспорт", type = TransactionType.EXPENSE)
            ),
            incomeCategories = listOf(
                Category(id = 3, name = "Зарплата", type = TransactionType.INCOME)
            ),
            onAddTransaction = {},
            onAddCategory = {},
            onSaved = {}
        )
    }
}

private fun buildKeywordIndex(categories: List<Category>): List<Pair<Category, List<String>>> =
    categories.map { category ->
        category to parseKeywords(category.keywords).map { it.lowercase() }
    }

private fun detectCategoryFromIndex(
    input: String,
    index: List<Pair<Category, List<String>>>
): Category? {
    val normalizedInput = input.lowercase()
    if (normalizedInput.isBlank()) return null

    val matches = index.filter { (_, keywords) ->
        keywords.any { normalizedInput.contains(it) }
    }

    return if (matches.size == 1) matches.first().first else null
}