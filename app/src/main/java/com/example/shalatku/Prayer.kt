package com.example.shalatku

data class Prayer(val name: String, val time: String)

val placeholderPrayers = listOf(
    Prayer("Subuh", "--:--"),
    Prayer("Dzuhur", "--:--"),
    Prayer("Ashar", "--:--"),
    Prayer("Maghrib", "--:--"),
    Prayer("Isya", "--:--"),
)
