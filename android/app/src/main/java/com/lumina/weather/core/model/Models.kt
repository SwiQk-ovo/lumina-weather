package com.lumina.weather.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalDateTime

@Serializable
data class Place(
    val id: Long = 0L,
    val name: String,
    val admin1: String? = null,
    val country: String? = null,
    val latitude: Double,
    val longitude: Double,
    val timezone: String? = null,
    val isCurrent: Boolean = false
) {
    val displayName: String
        get() = buildList {
            add(name)
            admin1?.takeIf { it.isNotBlank() && it != name }?.let(::add)
            country?.takeIf { it.isNotBlank() && it != "中国" && it != name }?.let(::add)
        }.joinToString(" · ")
}

val DefaultPlace = Place(
    id = 1L,
    name = "北京",
    admin1 = "北京市",
    country = "中国",
    latitude = 39.9042,
    longitude = 116.4074,
    timezone = "Asia/Shanghai"
)

data class CurrentWeather(
    val time: LocalDateTime?,
    val temperature: Double,
    val apparent: Double,
    val humidity: Int?,
    val weatherCode: Int,
    val isDay: Boolean,
    val precipitation: Double,
    val cloudCover: Int?,
    val pressure: Double?,
    val windSpeed: Double?,
    val windDirection: Int?,
    val windGust: Double?
)

data class HourlyPoint(
    val time: LocalDateTime,
    val temperature: Double?,
    val apparent: Double?,
    val precipProbability: Int?,
    val precipitation: Double?,
    val weatherCode: Int,
    val windSpeed: Double?,
    val windDirection: Int?,
    val windGust: Double?,
    val humidity: Int?,
    val uvIndex: Double?,
    val visibility: Double?,
    val dewPoint: Double?
)

data class MinutelyPoint(
    val time: LocalDateTime,
    val precipitation: Double,
    val rain: Double,
    val snow: Double,
    val weatherCode: Int
)

data class DailyPoint(
    val date: LocalDate,
    val weatherCode: Int,
    val max: Double?,
    val min: Double?,
    val apparentMax: Double?,
    val apparentMin: Double?,
    val sunrise: LocalDateTime?,
    val sunset: LocalDateTime?,
    val daylightSeconds: Int?,
    val uvMax: Double?,
    val precipSum: Double?,
    val rainSum: Double?,
    val snowSum: Double?,
    val precipHours: Double?,
    val precipProbabilityMax: Int?,
    val windMax: Double?,
    val windGustMax: Double?,
    val windDirection: Int?
)

data class AirPoint(
    val time: LocalDateTime,
    val pm25: Double?,
    val pm10: Double?,
    val aqi: Int?
)

data class AirQuality(
    val aqi: Int?,
    val category: String,
    val primary: String?,
    val advice: String,
    val pm25: Double?,
    val pm10: Double?,
    val o3: Double?,
    val no2: Double?,
    val so2: Double?,
    val co: Double?,
    val europeanAqi: Int?,
    val usAqi: Int?,
    val hourly: List<AirPoint>
)

data class WeatherBundle(
    val place: Place,
    val current: CurrentWeather,
    val hourly: List<HourlyPoint>,
    val minutely: List<MinutelyPoint>,
    val daily: List<DailyPoint>,
    val air: AirQuality?,
    val fetchedAt: Long,
    val timezone: String,
    val utcOffsetSeconds: Int
) {
    val today: DailyPoint? get() = daily.firstOrNull()
}

// ---------------------------------------------------------------------------
// Open-Meteo DTOs. 数值数组使用 Double? 以兼容 JSON 中的整数与 null。
// ---------------------------------------------------------------------------

@Serializable
data class ForecastResponse(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timezone: String = "UTC",
    val utc_offset_seconds: Int = 0,
    val current: CurrentDto? = null,
    val hourly: HourlyDto? = null,
    val daily: DailyDto? = null,
    @SerialName("minutely_15") val minutely15: MinutelyDto? = null
)

@Serializable
data class CurrentDto(
    val time: String? = null,
    val temperature_2m: Double? = null,
    val relative_humidity_2m: Double? = null,
    val apparent_temperature: Double? = null,
    val is_day: Double? = null,
    val precipitation: Double? = null,
    val weather_code: Double? = null,
    val cloud_cover: Double? = null,
    val pressure_msl: Double? = null,
    val surface_pressure: Double? = null,
    val wind_speed_10m: Double? = null,
    val wind_direction_10m: Double? = null,
    val wind_gusts_10m: Double? = null
)

@Serializable
data class HourlyDto(
    val time: List<String> = emptyList(),
    val temperature_2m: List<Double?> = emptyList(),
    val relative_humidity_2m: List<Double?> = emptyList(),
    val apparent_temperature: List<Double?> = emptyList(),
    val precipitation_probability: List<Double?> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
    val weather_code: List<Double?> = emptyList(),
    val cloud_cover: List<Double?> = emptyList(),
    val wind_speed_10m: List<Double?> = emptyList(),
    val wind_direction_10m: List<Double?> = emptyList(),
    val wind_gusts_10m: List<Double?> = emptyList(),
    val uv_index: List<Double?> = emptyList(),
    val visibility: List<Double?> = emptyList(),
    val dew_point_2m: List<Double?> = emptyList()
)

@Serializable
data class MinutelyDto(
    val time: List<String> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
    val rain: List<Double?> = emptyList(),
    val snowfall: List<Double?> = emptyList(),
    val weather_code: List<Double?> = emptyList()
)

@Serializable
data class DailyDto(
    val time: List<String> = emptyList(),
    val weather_code: List<Double?> = emptyList(),
    val temperature_2m_max: List<Double?> = emptyList(),
    val temperature_2m_min: List<Double?> = emptyList(),
    val apparent_temperature_max: List<Double?> = emptyList(),
    val apparent_temperature_min: List<Double?> = emptyList(),
    val sunrise: List<String> = emptyList(),
    val sunset: List<String> = emptyList(),
    val daylight_duration: List<Double?> = emptyList(),
    val uv_index_max: List<Double?> = emptyList(),
    val precipitation_sum: List<Double?> = emptyList(),
    val rain_sum: List<Double?> = emptyList(),
    val snowfall_sum: List<Double?> = emptyList(),
    val precipitation_hours: List<Double?> = emptyList(),
    val precipitation_probability_max: List<Double?> = emptyList(),
    val wind_speed_10m_max: List<Double?> = emptyList(),
    val wind_gusts_10m_max: List<Double?> = emptyList(),
    val wind_direction_10m_dominant: List<Double?> = emptyList()
)

@Serializable
data class AirQualityResponse(
    val timezone: String = "UTC",
    val current: AirCurrentDto? = null,
    val hourly: AirHourlyDto? = null
)

@Serializable
data class AirCurrentDto(
    val time: String? = null,
    val european_aqi: Double? = null,
    val us_aqi: Double? = null,
    val pm10: Double? = null,
    val pm2_5: Double? = null,
    val carbon_monoxide: Double? = null,
    val nitrogen_dioxide: Double? = null,
    val sulphur_dioxide: Double? = null,
    val ozone: Double? = null
)

@Serializable
data class AirHourlyDto(
    val time: List<String> = emptyList(),
    val pm2_5: List<Double?> = emptyList(),
    val pm10: List<Double?> = emptyList(),
    val european_aqi: List<Double?> = emptyList(),
    val us_aqi: List<Double?> = emptyList()
)

@Serializable
data class GeocodingResponse(
    val results: List<GeoResult>? = null
)

@Serializable
data class GeoResult(
    val id: Long = 0L,
    val name: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val country_code: String? = null,
    val country: String? = null,
    val admin1: String? = null,
    val admin2: String? = null,
    val timezone: String? = null,
    val population: Long? = null,
    val feature_code: String? = null
)

@Serializable
data class CachedWeather(
    val place: Place,
    val forecastJson: String,
    val airJson: String? = null,
    val fetchedAt: Long = 0L,
    val schemaVersion: Int = 1
)

@Serializable
data class UpdateManifest(
    val versionCode: Int = 0,
    val versionName: String = "",
    val apkUrl: String = "",
    val sha256: String = "",
    val size: Long = 0L,
    val updateLog: String = "",
    val forceUpdate: Boolean = false,
    val minVersionCode: Int = 0,
    val publishedAt: String = ""
)

@Serializable
data class ThemePack(
    val name: String = "Lumina",
    val version: Int = 1,
    val accent: String? = null,
    val glassAlpha: Double? = null,
    val blurRadius: Double? = null,
    val motionScale: Double? = null,
    val greeting: String? = null,
    val footer: String? = null,
    val showMinutely: Boolean? = null,
    val showLifeIndex: Boolean? = null,
    val minAppVersion: Int = 0,
    val updatedAt: String = ""
)
