package com.example.shalatku

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shalatku.data.PrayerRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

class SalatKuViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SalatKuUiState())
    val uiState: StateFlow<SalatKuUiState> = _uiState.asStateFlow()

    private val repository = PrayerRepository()
    private var loadJob: Job? = null
    private var loadCount = 0

    fun togglePrayer(name: String) {
        _uiState.update { state ->
            val done = if (name in state.donePrayers) {
                state.donePrayers - name
            } else {
                state.donePrayers + name
            }
            state.copy(donePrayers = done)
        }
    }

    fun clearPrayers() {
        _uiState.update { it.copy(donePrayers = emptyList()) }
    }

    fun selectDay(index: Int) {
        _uiState.update { it.copy(selectedDay = index) }
    }

    fun loadPrayerTimes() {
        viewModelScope.launch {
            _uiState.update { it.copy(prayerTimes = PrayerTimesUiState.Loading) }
            delay(1500)
            loadCount++
            if (loadCount % 2 == 0) {
                _uiState.update {
                    it.copy(prayerTimes = PrayerTimesUiState.Error("Failed to load prayer times."))
                }
            } else {
                _uiState.update {
                    it.copy(prayerTimes = PrayerTimesUiState.Success(samplePrayers))
                }
            }
        }
    }

    fun loadPrayers(fail: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val (prayers, reminder) = coroutineScope {
                    val prayersDeferred = async {
                        if (fail) repository.getPrayersWithFailure()
                        else repository.getPrayers()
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
    }
}