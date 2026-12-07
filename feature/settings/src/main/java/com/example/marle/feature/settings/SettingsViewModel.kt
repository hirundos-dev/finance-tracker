package com.example.marle.feature.settings

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.feature.settings.R
import com.example.marle.data.CashbackRepository
import com.example.marle.data.CategoryRepository
import com.example.marle.data.MerchantRepository
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.core.common.FaceDownToggleGate
import com.example.marle.core.common.Currency
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.LanguageMode
import com.example.marle.core.common.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import com.example.marle.core.common.safeLaunch
import com.example.marle.core.ui.R as CoreUiR

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val categoryRepository: CategoryRepository,
    private val merchantRepository: MerchantRepository,
    private val cashbackRepository: CashbackRepository,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = userPreferencesRepository.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ThemeMode.SYSTEM
    )

    val languageMode: StateFlow<LanguageMode> = userPreferencesRepository.languageMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LanguageMode.SYSTEM
    )

    val lastBackupAtEpochDay: StateFlow<Long> = userPreferencesRepository.lastBackupAtEpochDay.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = -1L
    )

    val categoriesCount: StateFlow<Int> = combine(
        categoryRepository.getExpenseCategories(),
        categoryRepository.getIncomeCategories()
    ) { expense, income -> expense.size + income.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val merchantsCount: StateFlow<Int> = merchantRepository.observeAll()
        .map { it.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val cashbackCategoriesCount: StateFlow<Int> = cashbackRepository.observeCategories()
        .map { it.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    /** Версия приложения для подписи «О приложении», без хардкода в строковых ресурсах. */
    val appVersion: String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }.getOrDefault("")

    val privacyHideEnabled: StateFlow<Boolean> = userPreferencesRepository.privacyHideEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val privacyHintNever: StateFlow<Boolean> = userPreferencesRepository.privacyHintNever.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val currency: StateFlow<Currency> = userPreferencesRepository.currency.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Currency.DEFAULT
    )

    private val _privacyHidden = MutableStateFlow(false)
    val privacyHidden: StateFlow<Boolean> = _privacyHidden.asStateFlow()

    private val gate = FaceDownToggleGate()
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private var privacyListener: SensorEventListener? = null

    // Единственный источник истины «приложение на переднем плане». Сенсор
    // регистрируется по двум событиям (изменение настройки и lifecycle), и без
    // этого флага эмиссия DataStore, пришедшая уже после ON_STOP, включала бы
    // сенсор в фоне (переворот телефона в кармане скрывал бы суммы).
    private var isForegrounded = false

    init {
        // Чтение настроек из DataStore может упасть (повреждённый файл): без
        // safeLaunch исключение в viewModelScope роняло процесс.
        viewModelScope.safeLaunch(eventHelper, context.getString(CoreUiR.string.settings_save_error)) {
            privacyHideEnabled.collect { enabled ->
                if (enabled) {
                    registerSensor()
                } else {
                    unregisterSensor()
                    gate.reset()
                    _privacyHidden.value = false
                }
            }
        }
    }

    private fun registerSensor() {
        if (!isForegrounded) return
        val gravitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: return
        if (privacyListener != null) return
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (gate.onGravity(event.values[2])) {
                    // Тактильный отклик убран в UI-слой: MarleApp реагирует на
                    // privacyHidden через Haptics (LocalHapticFeedback), который
                    // уважает системную настройку вибрации. ViewModel не должен
                    // ни дёргать вибромотор, ни знать о физике.
                    _privacyHidden.value = !_privacyHidden.value
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        privacyListener = listener
        sensorManager.registerListener(listener, gravitySensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    private fun unregisterSensor() {
        privacyListener?.let { sensorManager?.unregisterListener(it) }
        privacyListener = null
    }

    fun onAppBackgrounded() {
        isForegrounded = false
        unregisterSensor()
        gate.reset()
    }

    fun onAppForegrounded() {
        isForegrounded = true
        if (privacyHideEnabled.value) registerSensor()
    }

    override fun onCleared() {
        unregisterSensor()
    }

    fun setPrivacyHideEnabled(enabled: Boolean) {
        viewModelScope.safeLaunch(eventHelper, context.getString(CoreUiR.string.settings_save_error)) {
            userPreferencesRepository.setPrivacyHideEnabled(enabled)
        }
    }

    fun setPrivacyHintNever() {
        viewModelScope.safeLaunch(eventHelper, context.getString(CoreUiR.string.settings_save_error)) {
            userPreferencesRepository.setPrivacyHintNever()
        }
    }

    fun setCurrency(currency: Currency) {
        viewModelScope.safeLaunch(eventHelper, context.getString(CoreUiR.string.settings_save_error)) {
            userPreferencesRepository.setCurrency(currency)
        }
    }
}