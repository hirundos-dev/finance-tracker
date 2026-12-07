package com.example.marle.core.presentation

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import com.example.marle.core.common.safeLaunch
import com.example.marle.data.Merchant
import com.example.marle.data.MerchantRepository
import com.example.marle.data.VisualStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class MerchantViewModel @Inject constructor(
    private val merchantRepository: MerchantRepository,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper,
    private val visualStore: VisualStore
) : ViewModel() {

    val events: Flow<UiEvent> = eventHelper.events

    val merchants: StateFlow<List<Merchant>> = merchantRepository.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    suspend fun getById(id: Long): Merchant? = merchantRepository.getById(id)

    /** @return `true`, если сохранено; `false` при дубликате или ошибке (snackbar уже отправлен). */
    suspend fun add(
        name: String,
        keywords: String = "",
        iconName: String = "",
        colorIndex: Int = 0,
        imageUri: Uri? = null
    ): Boolean = try {
        val trimmedName = name.trim()
        val duplicate = merchantRepository.getAllOnce().any { it.name == trimmedName }
        if (duplicate) {
            eventHelper.sendEvent(
                UiEvent.ShowSnackbar(context.getString(R.string.merchant_exists), SnackbarType.WARNING)
            )
            false
        } else {
            merchantRepository.add(
                Merchant(
                    name = trimmedName,
                    keywords = normalizeKeywords(keywords),
                    iconName = iconName,
                    colorIndex = colorIndex,
                    imagePath = imageUri?.let { visualStore.save(it) }.orEmpty()
                )
            )
            eventHelper.sendEvent(
                UiEvent.ShowSnackbar(context.getString(R.string.merchant_added), SnackbarType.SUCCESS)
            )
            true
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        eventHelper.sendEvent(
            UiEvent.ShowSnackbar(context.getString(R.string.merchant_save_error), SnackbarType.ERROR)
        )
        false
    }

    /** @return `true`, если сохранено; `false` при дубликате или ошибке (snackbar уже отправлен). */
    suspend fun update(
        merchant: Merchant,
        newImageUri: Uri? = null,
        clearImage: Boolean = false
    ): Boolean = try {
        val trimmedName = merchant.name.trim()
        val duplicate = merchantRepository.getAllOnce().any {
            it.name == trimmedName && it.id != merchant.id
        }
        if (duplicate) {
            eventHelper.sendEvent(
                UiEvent.ShowSnackbar(context.getString(R.string.merchant_exists), SnackbarType.WARNING)
            )
            false
        } else {
            val previous = merchantRepository.getById(merchant.id)
            val previousPath = previous?.imagePath.orEmpty()
            val savedPath = newImageUri?.let { visualStore.save(it) }.orEmpty()
            val imagePath = when {
                savedPath.isNotEmpty() -> {
                    if (previousPath.isNotEmpty()) visualStore.delete(previousPath)
                    savedPath
                }
                clearImage -> {
                    if (previousPath.isNotEmpty()) visualStore.delete(previousPath)
                    ""
                }
                else -> previousPath.ifEmpty { merchant.imagePath }
            }
            merchantRepository.update(
                merchant.copy(
                    name = trimmedName,
                    keywords = normalizeKeywords(merchant.keywords),
                    imagePath = imagePath,
                    isCustom = merchant.isCustom || trimmedName != previous?.name
                )
            )
            eventHelper.sendEvent(
                UiEvent.ShowSnackbar(context.getString(R.string.merchant_updated), SnackbarType.SUCCESS)
            )
            true
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        eventHelper.sendEvent(
            UiEvent.ShowSnackbar(context.getString(R.string.merchant_save_error), SnackbarType.ERROR)
        )
        false
    }

    fun delete(merchant: Merchant) {
        if (!merchant.isCustom) {
            eventHelper.sendEvent(
                UiEvent.ShowSnackbar(
                    context.getString(R.string.merchant_cannot_delete_preset),
                    SnackbarType.WARNING
                )
            )
            return
        }
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.merchant_delete_error)) {
            merchantRepository.delete(merchant)
            if (merchant.imagePath.isNotEmpty()) visualStore.delete(merchant.imagePath)
            eventHelper.sendEvent(
                UiEvent.ShowSnackbar(context.getString(R.string.merchant_deleted), SnackbarType.SUCCESS)
            )
        }
    }

    private fun normalizeKeywords(raw: String): String = raw
        .split(',', ';', '\n')
        .map { it.trim().lowercase(Locale.ROOT) }
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(", ")
}
