package com.example.shalatku

import com.example.shalatku.data.SalatKuSettingsRepository

data class SalatKuUiState(
    val prayers: List<Prayer> = placeholderPrayers,
    val donePrayers: List<String> = emptyList(),
    val selectedDay: Int = 0,
    val tasbihCount: Int = 0,
    val completedRounds: Int = 0,
    val roundSize: Int = SalatKuSettingsRepository.DEFAULT_ROUND_SIZE,
    val prayerTimes: PrayerTimesUiState = PrayerTimesUiState.Success(placeholderPrayers),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val reminder: String? = null,
    val qiblaDirection: Double? = null,
    val isQiblaLoading: Boolean = false,
    val qiblaError: String? = null
) {
    val doneCount: Int get() = donePrayers.size
}
