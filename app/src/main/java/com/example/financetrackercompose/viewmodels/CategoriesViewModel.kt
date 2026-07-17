package com.example.financetrackercompose.viewmodels

import androidx.lifecycle.viewModelScope
import android.content.Context
import com.example.financetrackercompose.R
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.CategoryRepository
import com.example.financetrackercompose.data.TransactionRepository
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.utils.UiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository,
    @ApplicationContext private val context: Context
) : BaseViewModel() {

    val expenseCategories: StateFlow<List<Category>> = categoryRepository.getExpenseCategories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val incomeCategories: StateFlow<List<Category>> = categoryRepository.getIncomeCategories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    suspend fun getCategoryById(id: Long) = categoryRepository.getCategoryById(id)

    fun addCategory(name: String, type: TransactionType, keywords: String = "", iconName: String = "", colorIndex: Int = 0) {
        viewModelScope.launch {
            try {
                val category = Category(
                    name = name.trim(),
                    keywords = normalizeKeywords(keywords),
                    type = type,
                    isDefault = false,
                    iconName = iconName,
                    colorIndex = colorIndex
                )
                categoryRepository.addCategory(category)
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.category_added), com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
            } catch (e: Exception) {
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.category_save_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            }
        }
    }

    fun updateCategory(category: Category, oldName: String) {
        viewModelScope.launch {
            try {
                val newName = category.name.trim()
                transactionRepository.updateTransactionCategory(oldName, newName)
                categoryRepository.updateCategory(
                    category.copy(
                        name = newName,
                        keywords = normalizeKeywords(category.keywords)
                    )
                )
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.category_updated), com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
            } catch (e: Exception) {
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.category_save_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            }
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            if (category.isDefault) {
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.category_cannot_delete_base), com.example.financetrackercompose.utils.SnackbarType.WARNING))
                return@launch
            }
            try {
                transactionRepository.clearTransactionCategory(category.name)
                categoryRepository.deleteCategory(category)
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.category_deleted), com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
            } catch (e: Exception) {
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.category_delete_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            }
        }
    }

    private fun normalizeKeywords(raw: String): String {
        return raw
            .split(',', ';', '\n')
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
    }
}