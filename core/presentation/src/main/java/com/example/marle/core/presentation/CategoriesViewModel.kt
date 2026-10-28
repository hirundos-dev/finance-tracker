package com.example.marle.core.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import com.example.marle.core.presentation.R
import com.example.marle.data.Category
import com.example.marle.data.CategoryRepository
import com.example.marle.data.TransactionRepository
import com.example.marle.data.TransactionType
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import com.example.marle.core.common.safeLaunch
import com.example.marle.core.ui.R as CoreUiR

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper
) : ViewModel() {

    val events: Flow<UiEvent> = eventHelper.events

    init {
        viewModelScope.safeLaunch(eventHelper, context.getString(CoreUiR.string.error_load)) {
            categoryRepository.onError.collect {
                eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(CoreUiR.string.error_load), SnackbarType.ERROR))
            }
        }
    }

    val expenseCategories: StateFlow<List<Category>?> = categoryRepository.getExpenseCategories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val incomeCategories: StateFlow<List<Category>?> = categoryRepository.getIncomeCategories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    suspend fun getCategoryById(id: Long) = categoryRepository.getCategoryById(id)

    fun addCategory(name: String, type: TransactionType, keywords: String = "", iconName: String = "", colorIndex: Int = 0) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.category_save_error)) {
            val trimmedName = name.trim()
            val duplicate = categoryRepository.getAllOnce().any { it.name == trimmedName }
            if (duplicate) {
                eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.category_exists), SnackbarType.WARNING))
                return@safeLaunch
            }
            val category = Category(
                name = trimmedName,
                keywords = normalizeKeywords(keywords),
                type = type,
                isDefault = false,
                iconName = iconName,
                colorIndex = colorIndex
            )
            categoryRepository.addCategory(category)
            eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.category_added), SnackbarType.SUCCESS))
        }
    }

    fun updateCategory(category: Category, oldName: String) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.category_save_error)) {
            val newName = category.name.trim()
            val duplicate = categoryRepository.getAllOnce().any { it.name == newName && it.id != category.id }
            if (duplicate) {
                eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.category_exists), SnackbarType.WARNING))
                return@safeLaunch
            }
            transactionRepository.updateTransactionCategory(oldName, newName)
            categoryRepository.updateCategory(
                category.copy(
                    name = newName,
                    keywords = normalizeKeywords(category.keywords)
                )
            )
            eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.category_updated), SnackbarType.SUCCESS))
        }
    }

    fun deleteCategory(category: Category) {
        if (category.isDefault) {
            eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.category_cannot_delete_base), SnackbarType.WARNING))
            return
        }
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.category_delete_error)) {
            transactionRepository.clearTransactionCategory(category.name)
            categoryRepository.deleteCategory(category)
            eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.category_deleted), SnackbarType.SUCCESS))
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