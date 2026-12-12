package com.example.marle.core.presentation

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.core.presentation.R
import com.example.marle.data.Bank
import com.example.marle.data.CashbackCategory
import com.example.marle.data.CashbackEntry
import com.example.marle.data.CashbackRepository
import com.example.marle.data.VisualStore
import com.example.marle.utils.CashbackGroup
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import com.example.marle.utils.buildCashbackGroups
import com.example.marle.utils.cashbackPeriod
import com.example.marle.utils.sortCategoriesWithAllFirst
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import com.example.marle.core.common.safeLaunch

/** Процент категории, который пользователь ввёл на экране добавления кешбэка. */
data class CategoryPercent(val categoryId: Long, val percent: Double)

/**
 * Общее состояние кешбэка: виджет на бета-обзоре и экран читают один инстанс
 * (activity-scoped), поэтому месяц виджета не зависит от выбранного сегмента экрана.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CashbackViewModel @Inject constructor(
    private val repository: CashbackRepository,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper,
    private val visualStore: VisualStore
) : ViewModel() {

    val events: Flow<UiEvent> = eventHelper.events

    private val _monthOffset = MutableStateFlow(0)

    /** 0 — текущий месяц, 1 — будущий. */
    val monthOffset: StateFlow<Int> = _monthOffset.asStateFlow()

    private val currentPeriod = cashbackPeriod(offset = 0)

    /** Текущий месяц: виджет всегда показывает его, что бы ни было выбрано на экране. */
    val currentGroups: StateFlow<List<CashbackGroup>?> =
        repository.observeEntries(currentPeriod.year, currentPeriod.month)
            .map(::buildCashbackGroups)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Месяц активного сегмента: экран списка категорий. */
    val selectedGroups: StateFlow<List<CashbackGroup>?> = _monthOffset
        .flatMapLatest { offset ->
            val period = cashbackPeriod(offset)
            repository.observeEntries(period.year, period.month)
        }
        .map(::buildCashbackGroups)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val banks: StateFlow<List<Bank>?> = repository.observeBanks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val categories: StateFlow<List<CashbackCategory>?> = repository.observeCategories()
        .map(::sortCategoriesWithAllFirst)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.cashback_save_error)) {
            repository.onError.collect {
                eventHelper.sendEvent(
                    UiEvent.ShowSnackbar(context.getString(R.string.cashback_save_error), SnackbarType.ERROR)
                )
            }
        }
    }

    fun selectMonth(offset: Int) {
        _monthOffset.value = offset
    }

    fun saveEntries(bankId: Long, entries: List<CategoryPercent>) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.cashback_save_error)) {
            val period = cashbackPeriod(_monthOffset.value)
            repository.saveBankMonth(
                bankId = bankId,
                year = period.year,
                month = period.month,
                entries = entries.map { entry ->
                    CashbackEntry(
                        bankId = bankId,
                        categoryId = entry.categoryId,
                        percent = entry.percent,
                        year = period.year,
                        month = period.month
                    )
                }
            )
            eventHelper.sendEvent(
                UiEvent.ShowSnackbar(context.getString(R.string.cashback_saved), SnackbarType.SUCCESS)
            )
        }
    }

    fun addCustomBank(name: String, iconName: String, colorIndex: Int, imageUri: Uri? = null) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.cashback_save_error)) {
            val imagePath = imageUri?.let { visualStore.save(it) }.orEmpty()
            val id = repository.addCustomBank(trimmed, iconName, colorIndex, imagePath)
            if (id < 0) {
                // Строка не создана — только что скопированный файл стал бы сиротой.
                if (imagePath.isNotEmpty()) visualStore.delete(imagePath)
                eventHelper.sendEvent(
                    UiEvent.ShowSnackbar(context.getString(R.string.cashback_bank_exists), SnackbarType.WARNING)
                )
            } else {
                eventHelper.sendEvent(
                    UiEvent.ShowSnackbar(context.getString(R.string.cashback_bank_added), SnackbarType.SUCCESS)
                )
            }
        }
    }

    /** Категория для формы правки: чтение из БД, а не из потока списка. */
    suspend fun getCategory(id: Long): CashbackCategory? = repository.getCategory(id)

    fun addCustomCategory(name: String, iconName: String, colorIndex: Int, imageUri: Uri? = null) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.cashback_save_error)) {
            val imagePath = imageUri?.let { visualStore.save(it) }.orEmpty()
            val id = repository.addCustomCategory(trimmed, iconName, colorIndex, imagePath)
            if (id < 0) {
                if (imagePath.isNotEmpty()) visualStore.delete(imagePath)
                eventHelper.sendEvent(
                    UiEvent.ShowSnackbar(context.getString(R.string.cashback_category_exists), SnackbarType.WARNING)
                )
            } else {
                eventHelper.sendEvent(
                    UiEvent.ShowSnackbar(context.getString(R.string.cashback_category_added), SnackbarType.SUCCESS)
                )
            }
        }
    }

    /**
     * Правка имени и оформления категории. Переименованная предустановка становится
     * своей (`isCustom = true`), но сохраняет `presetKey` — логотип и локализация
     * остаются доступными. @return `true`, если сохранено; `false` при дубликате
     * или ошибке (snackbar уже отправлен).
     */
    suspend fun updateCategory(
        category: CashbackCategory,
        newImageUri: Uri? = null,
        clearImage: Boolean = false
    ): Boolean = try {
        val trimmedName = category.name.trim()
        val duplicate = categories.value.orEmpty().any {
            it.name == trimmedName && it.id != category.id
        }
        if (duplicate) {
            eventHelper.sendEvent(
                UiEvent.ShowSnackbar(context.getString(R.string.cashback_category_exists), SnackbarType.WARNING)
            )
            false
        } else {
            val previous = repository.getCategory(category.id)
            val previousPath = previous?.imagePath.orEmpty()
            val finalPath = resolvePhotoPath(previousPath, if (clearImage) "" else null, newImageUri)
            repository.updateCategory(
                id = category.id,
                name = trimmedName,
                isCustom = category.isCustom || trimmedName != previous?.name,
                iconName = category.iconName,
                colorIndex = category.colorIndex,
                imagePath = finalPath
            )
            if (previousPath.isNotEmpty() && previousPath != finalPath) visualStore.delete(previousPath)
            eventHelper.sendEvent(
                UiEvent.ShowSnackbar(context.getString(R.string.cashback_category_updated), SnackbarType.SUCCESS)
            )
            true
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        eventHelper.sendEvent(
            UiEvent.ShowSnackbar(context.getString(R.string.cashback_save_error), SnackbarType.ERROR)
        )
        false
    }

    /**
     * Правка оформления уже существующей категории (в т.ч. преднастроенной).
     * [imagePath] = null — фото не трогаем; `""` — пользователь выбрал иконку,
     * фото снимается; [imageUri] — новое фото из пикера.
     */
    fun updateCategoryVisuals(
        id: Long,
        iconName: String,
        colorIndex: Int,
        imagePath: String? = null,
        imageUri: Uri? = null
    ) {
        if (id <= 0) return
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.cashback_save_error)) {
            val previousPath = repository.getCategory(id)?.imagePath.orEmpty()
            val finalPath = resolvePhotoPath(previousPath, imagePath, imageUri)
            repository.updateCategoryVisuals(id, iconName, colorIndex, finalPath)
            if (previousPath.isNotEmpty() && previousPath != finalPath) visualStore.delete(previousPath)
        }
    }

    fun updateBankVisuals(
        id: Long,
        iconName: String,
        colorIndex: Int,
        imagePath: String? = null,
        imageUri: Uri? = null
    ) {
        if (id <= 0) return
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.cashback_save_error)) {
            val previousPath = repository.getBank(id)?.imagePath.orEmpty()
            val finalPath = resolvePhotoPath(previousPath, imagePath, imageUri)
            repository.updateBankVisuals(id, iconName, colorIndex, finalPath)
            if (previousPath.isNotEmpty() && previousPath != finalPath) visualStore.delete(previousPath)
        }
    }

    /**
     * Итоговый путь фото: сохранённый новый файл важнее явного выбора; неудачное
     * сохранение не должно стирать прежнее фото.
     */
    private suspend fun resolvePhotoPath(
        previousPath: String,
        imagePath: String?,
        imageUri: Uri?
    ): String {
        val savedPath = imageUri?.let { visualStore.save(it) }.orEmpty()
        return when {
            savedPath.isNotEmpty() -> savedPath
            imageUri != null -> previousPath
            imagePath != null -> imagePath
            else -> previousPath
        }
    }

    fun deleteBank(id: Long) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.cashback_save_error)) {
            val imagePath = repository.getBank(id)?.imagePath.orEmpty()
            repository.deleteBank(id)
            if (imagePath.isNotEmpty()) visualStore.delete(imagePath)
            eventHelper.sendEvent(
                UiEvent.ShowSnackbar(context.getString(R.string.cashback_bank_deleted), SnackbarType.SUCCESS)
            )
        }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.cashback_save_error)) {
            val imagePath = repository.getCategory(id)?.imagePath.orEmpty()
            repository.deleteCategory(id)
            if (imagePath.isNotEmpty()) visualStore.delete(imagePath)
            eventHelper.sendEvent(
                UiEvent.ShowSnackbar(context.getString(R.string.cashback_category_deleted), SnackbarType.SUCCESS)
            )
        }
    }
}
