package com.example.timer

data class Medication(
    val id: Long = 0,
    val name: String,
    val dose: String,
    val daily: Boolean,
    val dateMillis: Long?,
    val timeText: String?,
    val frequencyHours: Int?,
    val nextMillis: Long
)

data class UserPreferences(
    val name: String,
    val favoriteColor: String
)
