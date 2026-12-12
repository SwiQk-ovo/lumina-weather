package com.lumina.weather.core.util

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.math.cos
import kotlin.math.PI

data class MoonPhaseInfo(
    val ageDays: Double,
    val illumination: Double,
    val name: String
)

fun moonPhase(date: LocalDate): MoonPhaseInfo {
    val knownNewMoon = LocalDateTime.of(2000, 1, 6, 18, 14).toInstant(ZoneOffset.UTC)
    val noon = date.atTime(12, 0).toInstant(ZoneOffset.UTC)
    val days = Duration.between(knownNewMoon, noon).toMinutes() / 1440.0
    val synodic = 29.530588853
    val age = ((days % synodic) + synodic) % synodic
    val fraction = age / synodic
    val illumination = ((1.0 - cos(2.0 * PI * fraction)) / 2.0).coerceIn(0.0, 1.0)
    val name = when {
        age < 1.85 -> "新月"
        age < 7.38 -> "娥眉月"
        age < 9.22 -> "上弦月"
        age < 14.77 -> "盈凸月"
        age < 16.61 -> "满月"
        age < 22.15 -> "亏凸月"
        age < 23.99 -> "下弦月"
        else -> "残月"
    }
    return MoonPhaseInfo(age, illumination, name)
}
