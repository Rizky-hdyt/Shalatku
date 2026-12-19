package com.example.shalatku.data

import com.example.shalatku.Prayer
import com.google.gson.JsonParseException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PrayerRepository {

    suspend fun getPrayersFromApi(latitude: Double, longitude: Double): List<Prayer> = apiCall {
        val today = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())
        val timings = AladhanClient.api.getTimings(today, latitude, longitude).data.timings
        listOf(
            Prayer("Subuh", timings["Fajr"] ?: UNKNOWN_TIME),
            Prayer("Dzuhur", timings["Dhuhr"] ?: UNKNOWN_TIME),
            Prayer("Ashar", timings["Asr"] ?: UNKNOWN_TIME),
            Prayer("Maghrib", timings["Maghrib"] ?: UNKNOWN_TIME),
            Prayer("Isya", timings["Isha"] ?: UNKNOWN_TIME),
        )
    }

    suspend fun getPrayersWithFailure(): List<Prayer> = withContext(Dispatchers.IO) {
        delay(1000)
        throw IOException("Network error: could not load prayers")
    }

    suspend fun getReminder(): String = apiCall {
        RetrofitClient.api.getReminder(1).title
    }

    suspend fun getQiblaDirection(latitude: Double, longitude: Double): Double = apiCall {
        AladhanClient.api.getQibla(latitude, longitude).data.direction
    }

    private suspend fun <T> apiCall(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: IOException) {
            throw IOException("Network error: check your internet connection.", e)
        } catch (e: HttpException) {
            throw IOException("Server error (${e.code()}). Please try again.", e)
        } catch (e: JsonParseException) {
            throw IOException("Unexpected response from the server.", e)
        }
    }

    private companion object {
        const val UNKNOWN_TIME = "--:--"
    }
}
