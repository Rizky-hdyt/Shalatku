package com.example.shalatku.data

import com.example.shalatku.Prayer
import com.example.shalatku.samplePrayers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PrayerRepository {

    suspend fun getPrayers(): List<Prayer> = withContext(Dispatchers.IO) {
        delay(2000)
        samplePrayers
    }

    suspend fun getPrayersWithFailure(): List<Prayer> = withContext(Dispatchers.IO) {
        delay(1000)
        throw IOException("Network error: could not load prayers")
    }

    suspend fun getReminder(): String = withContext(Dispatchers.IO) {
        delay(1500)
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        "Reminder: Ashar at 15:10 (loaded at $time)"
    }
}