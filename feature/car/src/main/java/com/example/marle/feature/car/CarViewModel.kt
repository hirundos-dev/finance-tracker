package com.example.marle.feature.car

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.data.Car
import com.example.marle.data.CarCatalog
import com.example.marle.data.CarRecord
import com.example.marle.data.CarRecordWork
import com.example.marle.data.CarRepository
import com.example.marle.data.DueCalculator
import com.example.marle.data.DueItem
import com.example.marle.data.LastDone
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * Состояние экрана «Авто»: машина, сроки обслуживания по каталогу и журнал записей.
 *
 * @property odometerKm введённый пробег машины — единственный источник для расчёта «по км»
 * @property due работы, отсортированные калькулятором: просроченные и требующие внимания сверху
 * @property worksByRecord работы каждой записи — для журнала
 */
data class CarUiState(
    val car: Car? = null,
    val due: List<DueItem> = emptyList(),
    val records: List<CarRecord> = emptyList(),
    val worksByRecord: Map<Long, List<CarRecordWork>> = emptyMap(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CarViewModel @Inject constructor(
    private val repository: CarRepository
) : ViewModel() {

    private val carFlow: Flow<Car?> = repository.observeCar()

    private val recordsFlow: Flow<List<CarRecord>> = carFlow.flatMapLatest { car ->
        car?.let { repository.observeRecords(it.id) } ?: flowOf(emptyList())
    }

    private val worksFlow: Flow<List<CarRecordWork>> = carFlow.flatMapLatest { car ->
        car?.let { repository.observeWorks(it.id) } ?: flowOf(emptyList())
    }

    val state: StateFlow<CarUiState> = combine(carFlow, recordsFlow, worksFlow) { car, records, works ->
        CarUiState(
            car = car,
            due = if (car == null) emptyList() else computeDue(car, records, works),
            records = records,
            worksByRecord = works.groupBy { it.recordId },
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CarUiState()
    )

    /**
     * Пилотная машина: Golf V 1.4 BCA. Другие модели появятся вместе с каталогом,
     * поэтому экран предлагает создать только её.
     */
    fun createDefaultCar() {
        viewModelScope.launch {
            runCatching {
                repository.saveCar(
                    Car(
                        brand = "Volkswagen",
                        model = "Golf V",
                        engineCode = CarCatalog.GOLF5_BCA_ENGINE,
                        engineTitle = "1.4 55 кВт / 75 л.с.",
                        gearbox = CarCatalog.GOLF5_MQ200_GEARBOX,
                        odometerKm = 0
                    )
                )
            }
        }
    }

    /**
     * Пробег вводится руками и только растёт: DAO обновит строку, если новое значение больше.
     * Ошибка уже залогирована репозиторием — на экране нет отдельного канала ошибок.
     */
    fun setOdometer(km: Int) {
        val car = state.value.car ?: return
        viewModelScope.launch {
            runCatching { repository.updateOdometer(car.id, km) }
        }
    }

    private fun computeDue(
        car: Car,
        records: List<CarRecord>,
        works: List<CarRecordWork>
    ): List<DueItem> {
        if (car.engineCode != CarCatalog.GOLF5_BCA_ENGINE) return emptyList()
        val spec = CarCatalog.golf5(car.engineCode, car.gearbox)
        val recordsById = records.associateBy { it.id }
        val lastDone: Map<String, LastDone> = works
            .mapNotNull { work ->
                val key = work.workKey ?: return@mapNotNull null
                val record = recordsById[work.recordId] ?: return@mapNotNull null
                key to record
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, done) ->
                val latest = done.maxWith(compareBy({ it.dateEpochDay }, { it.id }))
                LastDone(dateEpochDay = latest.dateEpochDay, odometerKm = latest.odometerKm)
            }
        return DueCalculator.compute(
            works = spec.works,
            lastDone = lastDone,
            odometerKm = car.odometerKm,
            todayEpochDay = LocalDate.now().toEpochDay()
        )
    }
}

