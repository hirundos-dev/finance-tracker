package com.example.financetrackercompose.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.financetrackercompose.ui.components.BarBackground
import com.example.financetrackercompose.ui.components.Button
import com.example.financetrackercompose.ui.components.ButtonBar
import com.example.financetrackercompose.ui.components.ButtonSize
import com.example.financetrackercompose.ui.components.ButtonVariant
import com.example.financetrackercompose.ui.components.ChipFlow
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetrackercompose.ui.components.BackIcon
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import androidx.compose.ui.res.stringResource
import com.example.financetrackercompose.R
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

// Парсит математическое выражение и возвращает результат (с приоритетом * / перед + -)
fun evaluateExpression(expression: String): Double? {
    return try {
        val cleanExpr = expression.replace(" ", "").replace(",", ".")
        // Шаг 1: токенизируем
        val tokenPattern = Regex("(\\d+\\.?\\d*|[+\\-*/])")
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
    val mathPattern = Regex("^[\\d\\s+\\-*/.,]+")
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
    onSaved: () -> Unit
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("") }
    var userPickedCategory by rememberSaveable { mutableStateOf(false) }
    var showError by rememberSaveable { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Открываем символьную клавиатуру при запуске экрана
    LaunchedEffect(Unit) {
        delay(100.milliseconds)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val expenseCategories by categoriesViewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by categoriesViewModel.incomeCategories.collectAsStateWithLifecycle()
    val incomeCategoryNames = remember(incomeCategories) { incomeCategories.orEmpty().map { it.name }.toSet() }

    val categories = remember(incomeCategories, expenseCategories) {
        incomeCategories.orEmpty().map { it.name } + expenseCategories.orEmpty().map { it.name }
    }

    val autoDetectedCategory = remember(inputText, expenseCategories, incomeCategories) {
        detectCategoryFromKeywords(inputText, expenseCategories.orEmpty()) ?: detectCategoryFromKeywords(inputText, incomeCategories.orEmpty())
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

                                if (calculatedAmount != null && calculatedAmount > 0) {
                                    val transactionType = if (effectiveCategory in incomeCategoryNames) {
                                        TransactionType.INCOME
                                    } else {
                                        TransactionType.EXPENSE
                                    }

                                    val transaction = Transaction(
                                        amount = calculatedAmount,
                                        category = effectiveCategory,
                                        type = transactionType,
                                        date = System.currentTimeMillis(),
                                        note = description
                                    )
                                    financeViewModel.addTransaction(transaction)
                                    keyboardController?.hide()
                                    onSaved()
                                } else {
                                    val parts = inputText.trim().split(Regex("\\s+"), limit = 2)
                                    val amountValue = parts[0].replace(",", ".").toDoubleOrNull()

                                    if (amountValue != null && amountValue > 0) {
                                        val description = if (parts.size > 1) parts[1] else ""

                                        val transactionType = if (effectiveCategory in incomeCategoryNames) {
                                            TransactionType.INCOME
                                        } else {
                                            TransactionType.EXPENSE
                                        }

                                        val transaction = Transaction(
                                            amount = amountValue,
                                            category = effectiveCategory,
                                            type = transactionType,
                                            date = System.currentTimeMillis(),
                                            note = description
                                        )
                                        financeViewModel.addTransaction(transaction)
                                        keyboardController?.hide()
                                        onSaved()
                                    } else {
                                        showError = true
                                    }
                                }
                            } else {
                                showError = true
                            }
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY
                    ) { Text(stringResource(R.string.save)) }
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
            OutlinedTextField(
                value = inputText,
                onValueChange = {
                    inputText = it
                    showError = false
                },
                label = { Text(stringResource(R.string.transaction_amount_label)) },
                placeholder = { Text(stringResource(R.string.transaction_amount_placeholder)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                isError = showError,
                singleLine = false,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text, // ← Символьная клавиатура (буквы + цифры)
                    imeAction = ImeAction.Done
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onDone = { keyboardController?.hide() }
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.transaction_category_label),
                style = FinanceTypography.h4,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            ChipFlow(
                items = categories,
                selectedItem = selectedCategory,
                onItemClick = {
                    userPickedCategory = true
                    selectedCategory = it
                }
            )

            Spacer(modifier = Modifier.height(32.dp))

            if (showError) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.transaction_validation_error),
                    color = FinanceTheme.colors.errorDefault,
                    fontSize = 12.sp
                )
            }
        }
    }
}

private fun detectCategoryFromKeywords(
    input: String,
    categories: List<Category>
): Category? {
    val normalizedInput = input.lowercase()
    if (normalizedInput.isBlank()) return null

    val matches = categories.filter { category ->
        category.keywords
            .split(',', ';', '\n')
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .any { keyword -> normalizedInput.contains(keyword) }
    }

    return if (matches.size == 1) matches.first() else null
}