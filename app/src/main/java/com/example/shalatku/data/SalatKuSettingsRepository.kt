package com.example.shalatku.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class SalatKuSettingsRepository(private val context: Context) {

    val roundSize: Flow<Int> = context.dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> prefs[SalatKuPreferencesKeys.ROUND_SIZE] ?: DEFAULT_ROUND_SIZE }

    suspend fun setRoundSize(size: Int) {
        context.dataStore.edit { prefs ->
            prefs[SalatKuPreferencesKeys.ROUND_SIZE] = size
        }
    }

    companion object {
        const val DEFAULT_ROUND_SIZE = 33
    }
}
