package com.example.marle.feature.car

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.data.CarCatalog
import com.example.marle.data.CarRecord
import com.example.marle.data.CarRecordWork
import com.example.marle.data.CarRepository
import com.example.marle.data.CarWorkKind
import com.example.marle.data.CarWorkSpec
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import javax.inject.Inject

/**
 * Состояние формы записи: что сделали, когда и при каком пробеге.
 *
 * @property works работы регламента — пользователь отмечает те, что выполнил
 * @property selectedKeys ключи отмеченных работ каталога
 * @property customTitle своя работа, если её нет в регламенте
 * @property dateText дата записи в формате дд.мм.гггг, по умолчанию сегодня
 */
data class CarRecordUiState(
    val works: List<CarWorkSpec> = emptyList(),
    val selectedKeys: Set<String> = emptySet(),
    val customTitle: String = "",
    val dateText: String = LocalDate.now().format(DATE_PATTERN),
    val odometerText: String = "",
    val note: String = "",
    val worksError: Boolean = false,
    val odometerError: Boolean = false,
    val dateError: Boolean = false,
    val isSaved: Boolean = false
)

private val DATE_PATTERN: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

@HiltViewModel
class CarRecordViewModel @Inject constructor(
    private val repository: CarRepository
) : ViewModel() {

    private val workSpecs: List<CarWorkSpec> = CarCatalog.golf5().works
    private val _state = MutableStateFlow(CarRecordUiState(works = workSpecs))
    val state: StateFlow<CarRecordUiState> = _state.asStateFlow()

    fun toggleWork(key: String) {
        _state.update { current ->
            val next = if (key in current.selectedKeys) {
                current.selectedKeys - key
            } else {
                current.selectedKeys + key
            }
            current.copy(selectedKeys = next, worksError = false)
        }
    }

    fun setCustomTitle(value: String) {
        _state.update { it.copy(customTitle = value, worksError = false) }
    }

    fun setDate(value: String) {
        _state.update { it.copy(dateText = value, dateError = false) }
    }

    fun setOdometer(value: String) {
        _state.update { it.copy(odometerText = value.filter(Char::isDigit), odometerError = false) }
    }

    fun setNote(value: String) {
        _state.update { it.copy(note = value) }
    }

    /** Сохраняет запись и отмеченные работы; пробег записи поднимает одометр машины. */
    fun save(carId: Long) {
        val current = _state.value
        val date = parseDate(current.dateText)
        val odometer = current.odometerText.toIntOrNull()
        val custom = current.customTitle.trim()
        val hasWorks = current.selectedKeys.isNotEmpty() || custom.isNotEmpty()

        if (date == null || odometer == null || !hasWorks) {
            _state.update {
                it.copy(
                    dateError = date == null,
                    odometerError = odometer == null,
                    worksError = !hasWorks
                )
            }
            return
        }

        val works = current.selectedKeys
            .mapNotNull { key -> workSpecs.firstOrNull { it.key == key } }
            .map { spec ->
                CarRecordWork(
                    recordId = 0,
                    workKey = spec.key,
                    title = spec.title,
                    kind = spec.kind,
                    intervalKm = spec.intervalKm,
                    intervalMonths = spec.intervalMonths,
                    officialKm = spec.officialKm,
                    officialMonths = spec.officialMonths
                )
            }
            .toMutableList()
        if (custom.isNotEmpty()) {
            works += CarRecordWork(
                recordId = 0,
                workKey = null,
                title = custom,
                kind = CarWorkKind.CUSTOM
            )
        }

        viewModelScope.launch {
            runCatching {
                repository.addRecord(
                    record = CarRecord(
                        carId = carId,
                        dateEpochDay = date.toEpochDay(),
                        odometerKm = odometer,
                        note = current.note.takeIf(String::isNotBlank)
                    ),
                    works = works
                )
            }.onSuccess {
                _state.update { it.copy(isSaved = true) }
            }
        }
    }

    private fun parseDate(text: String): LocalDate? = try {
        LocalDate.parse(text.trim(), DATE_PATTERN)
    } catch (e: DateTimeParseException) {
        null
    }
}

