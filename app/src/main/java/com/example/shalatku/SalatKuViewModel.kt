package com.example.shalatku

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.shalatku.data.DatabaseProvider
import com.example.shalatku.data.LocationProvider
import com.example.shalatku.data.PrayerLogDao
import com.example.shalatku.data.PrayerLogEntry
import com.example.shalatku.data.PrayerRepository
import com.example.shalatku.data.SalatKuSettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SalatKuViewModel(
    private val dao: PrayerLogDao,
    private val settingsRepository: SalatKuSettingsRepository,
    private val locationProvider: LocationProvider,
    private val repository: PrayerRepository = PrayerRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SalatKuUiState())
    val uiState: StateFlow<SalatKuUiState> = _uiState.asStateFlow()

    private val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private var loadJob: Job? = null
    private var qiblaJob: Job? = null

    init {
        viewModelScope.launch {
            dao.observeByDate(today).collect { entries ->
                val done = entries.filter { it.isDone }.map { it.prayerName }
                _uiState.update { it.copy(donePrayers = done) }
            }
        }
        viewModelScope.launch {
            settingsRepository.roundSize.collect { size ->
                _uiState.update { it.copy(roundSize = size) }
            }
        }
    }

    fun togglePrayer(name: String) {
        val isDone = name in _uiState.value.donePrayers
        viewModelScope.launch {
            dao.upsert(PrayerLogEntry(prayerName = name, date = today, isDone = !isDone))
        }
    }

    fun clearPrayers() {
        viewModelScope.launch { dao.clearDate(today) }
    }

    fun selectDay(index: Int) {
        _uiState.update { it.copy(selectedDay = index) }
    }

    fun loadPrayerTimes() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    prayerTimes = PrayerTimesUiState.Loading,
                    isLoading = false,
                    errorMessage = null
                )
            }
            try {
                val prayers = fetchPrayers()
                _uiState.update {
                    it.copy(prayers = prayers, prayerTimes = PrayerTimesUiState.Success(prayers))
                }
            } catch (e: IOException) {
                _uiState.update {
                    it.copy(
                        prayerTimes = PrayerTimesUiState.Error(
                            e.message ?: "Failed to load prayer times."
                        )
                    )
                }
            }
        }
    }

    fun loadPrayers(fail: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    prayerTimes = PrayerTimesUiState.Success(it.prayers)
                )
            }
            try {
                val (prayers, reminder) = coroutineScope {
                    val prayersDeferred = async {
                        if (fail) repository.getPrayersWithFailure() else fetchPrayers()
                    }
                    val reminderDeferred = async { repository.getReminder() }
                    prayersDeferred.await() to reminderDeferred.await()
                }
                _uiState.update {
                    it.copy(
                        prayers = prayers,
                        prayerTimes = PrayerTimesUiState.Success(prayers),
                        reminder = reminder,
                        isLoading = false
                    )
                }
            } catch (e: IOException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Failed to load prayers."
                    )
                }
            }
        }
    }

    fun cancelLoading() {
        loadJob?.cancel()
        loadJob = null
        _uiState.update { it.copy(isLoading = false) }
    }

    fun loadQibla() {
        qiblaJob?.cancel()
        qiblaJob = viewModelScope.launch {
            _uiState.update { it.copy(isQiblaLoading = true, qiblaError = null) }
            try {
                val (latitude, longitude) = currentLocation()
                val direction = repository.getQiblaDirection(latitude, longitude)
                _uiState.update { it.copy(qiblaDirection = direction, isQiblaLoading = false) }
            } catch (e: IOException) {
                _uiState.update {
                    it.copy(
                        isQiblaLoading = false,
                        qiblaError = e.message ?: "Failed to load the Qibla direction."
                    )
                }
            }
        }
    }

    private suspend fun fetchPrayers(): List<Prayer> {
        val (latitude, longitude) = currentLocation()
        return repository.getPrayersFromApi(latitude, longitude)
    }

    private suspend fun currentLocation(): Pair<Double, Double> =
        locationProvider.getLastLocation() ?: DEFAULT_LOCATION

    fun incrementTasbih() {
        _uiState.update { state ->
            val next = state.tasbihCount + 1
            if (next == state.roundSize) {
                state.copy(tasbihCount = 0, completedRounds = state.completedRounds + 1)
            } else {
                state.copy(tasbihCount = next)
            }
        }
    }

    fun resetTasbih() {
        _uiState.update { it.copy(tasbihCount = 0, completedRounds = 0) }
    }

    fun setRoundSize(size: Int) {
        _uiState.update { it.copy(roundSize = size, tasbihCount = 0) }
        viewModelScope.launch { settingsRepository.setRoundSize(size) }
    }

    companion object {
        private val DEFAULT_LOCATION = -7.7956 to 110.3695

        val Factory = viewModelFactory {
            initializer {
                val context = checkNotNull(this[APPLICATION_KEY])
                SalatKuViewModel(
                    dao = DatabaseProvider.getDatabase(context).prayerLogDao(),
                    settingsRepository = SalatKuSettingsRepository(context),
                    locationProvider = LocationProvider(context)
                )
            }
        }
    }
}
