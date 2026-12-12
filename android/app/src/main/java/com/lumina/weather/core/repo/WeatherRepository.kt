package com.lumina.weather.core.repo

import android.content.Context
import com.lumina.weather.core.model.AirPoint
import com.lumina.weather.core.model.AirQuality
import com.lumina.weather.core.model.AirQualityResponse
import com.lumina.weather.core.model.CachedWeather
import com.lumina.weather.core.model.CurrentWeather
import com.lumina.weather.core.model.DailyPoint
import com.lumina.weather.core.model.ForecastResponse
import com.lumina.weather.core.model.HourlyPoint
import com.lumina.weather.core.model.MinutelyPoint
import com.lumina.weather.core.model.Place
import com.lumina.weather.core.model.WeatherBundle
import com.lumina.weather.core.network.OpenMeteoApi
import com.lumina.weather.core.network.WeatherApiException
import com.lumina.weather.core.util.ChinaAqi
import com.lumina.weather.core.util.aqiAdvice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale
import kotlin.math.roundToInt

class WeatherRepository(
    context: Context,
    private val api: OpenMeteoApi = OpenMeteoApi()
) {
    private val cacheDir = File(context.filesDir, "weather-cache")
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    suspend fun cached(place: Place): WeatherBundle? = withContext(Dispatchers.IO) {
        val file = cacheFile(place)
        if (!file.exists()) return@withContext null
        runCatching {
            val cached = json.decodeFromString<CachedWeather>(file.readText())
            if (System.currentTimeMillis() - cached.fetchedAt > 24 * 60 * 60 * 1000L) return@runCatching null
            val forecast = json.decodeFromString<ForecastResponse>(cached.forecastJson)
            val air = cached.airJson?.let { json.decodeFromString<AirQualityResponse>(it) }
            buildBundle(cached.place, forecast, air, cached.fetchedAt)
        }.getOrNull()
    }

    suspend fun fetch(place: Place): WeatherBundle = withContext(Dispatchers.IO) {
        val forecast = api.forecast(place.latitude, place.longitude)
        val air = runCatching { api.airQuality(place.latitude, place.longitude) }.getOrNull()
        val resolvedPlace = place.copy(
            timezone = forecast.timezone.ifBlank { place.timezone }
        )
        val bundle = buildBundle(resolvedPlace, forecast, air, System.currentTimeMillis())
        saveCache(bundle, forecast, air)
        bundle
    }

    suspend fun search(query: String): List<Place> = withContext(Dispatchers.IO) {
        api.searchPlaces(query)
    }

    private fun buildBundle(
        place: Place,
        forecast: ForecastResponse,
        air: AirQualityResponse?,
        fetchedAt: Long
    ): WeatherBundle {
        val currentDto = forecast.current
            ?: throw WeatherApiException("当前天气数据缺失")
        val timezone = forecast.timezone.ifBlank { place.timezone ?: "UTC" }
        val current = CurrentWeather(
            time = parseTime(currentDto.time),
            temperature = currentDto.temperature_2m ?: 0.0,
            apparent = currentDto.apparent_temperature ?: currentDto.temperature_2m ?: 0.0,
            humidity = currentDto.relative_humidity_2m?.roundToInt(),
            weatherCode = currentDto.weather_code?.roundToInt() ?: 0,
            isDay = (currentDto.is_day ?: 1.0) >= 0.5,
            precipitation = currentDto.precipitation ?: 0.0,
            cloudCover = currentDto.cloud_cover?.roundToInt(),
            pressure = currentDto.pressure_msl ?: currentDto.surface_pressure,
            windSpeed = currentDto.wind_speed_10m,
            windDirection = currentDto.wind_direction_10m?.roundToInt(),
            windGust = currentDto.wind_gusts_10m
        )

        val hourlyDto = forecast.hourly
        val hourly = if (hourlyDto == null) emptyList() else hourlyDto.time.mapIndexedNotNull { i, value ->
            val time = parseTime(value) ?: return@mapIndexedNotNull null
            HourlyPoint(
                time = time,
                temperature = hourlyDto.temperature_2m.getOrNull(i),
                apparent = hourlyDto.apparent_temperature.getOrNull(i),
                precipProbability = hourlyDto.precipitation_probability.getOrNull(i)?.roundToInt(),
                precipitation = hourlyDto.precipitation.getOrNull(i),
                weatherCode = hourlyDto.weather_code.getOrNull(i)?.roundToInt() ?: 0,
                windSpeed = hourlyDto.wind_speed_10m.getOrNull(i),
                windDirection = hourlyDto.wind_direction_10m.getOrNull(i)?.roundToInt(),
                windGust = hourlyDto.wind_gusts_10m.getOrNull(i),
                humidity = hourlyDto.relative_humidity_2m.getOrNull(i)?.roundToInt(),
                uvIndex = hourlyDto.uv_index.getOrNull(i),
                visibility = hourlyDto.visibility.getOrNull(i),
                dewPoint = hourlyDto.dew_point_2m.getOrNull(i)
            )
        }

        val minutelyDto = forecast.minutely15
        val minutely = if (minutelyDto == null) emptyList() else minutelyDto.time.mapIndexedNotNull { i, value ->
            val time = parseTime(value) ?: return@mapIndexedNotNull null
            MinutelyPoint(
                time = time,
                precipitation = minutelyDto.precipitation.getOrNull(i) ?: 0.0,
                rain = minutelyDto.rain.getOrNull(i) ?: 0.0,
                snow = minutelyDto.snowfall.getOrNull(i) ?: 0.0,
                weatherCode = minutelyDto.weather_code.getOrNull(i)?.roundToInt() ?: 0
            )
        }

        val dailyDto = forecast.daily
        val daily = if (dailyDto == null) emptyList() else dailyDto.time.mapIndexedNotNull { i, value ->
            val date = parseDate(value) ?: return@mapIndexedNotNull null
            DailyPoint(
                date = date,
                weatherCode = dailyDto.weather_code.getOrNull(i)?.roundToInt() ?: 0,
                max = dailyDto.temperature_2m_max.getOrNull(i),
                min = dailyDto.temperature_2m_min.getOrNull(i),
                apparentMax = dailyDto.apparent_temperature_max.getOrNull(i),
                apparentMin = dailyDto.apparent_temperature_min.getOrNull(i),
                sunrise = parseTime(dailyDto.sunrise.getOrNull(i)),
                sunset = parseTime(dailyDto.sunset.getOrNull(i)),
                daylightSeconds = dailyDto.daylight_duration.getOrNull(i)?.roundToInt(),
                uvMax = dailyDto.uv_index_max.getOrNull(i),
                precipSum = dailyDto.precipitation_sum.getOrNull(i),
                rainSum = dailyDto.rain_sum.getOrNull(i),
                snowSum = dailyDto.snowfall_sum.getOrNull(i),
                precipHours = dailyDto.precipitation_hours.getOrNull(i),
                precipProbabilityMax = dailyDto.precipitation_probability_max.getOrNull(i)?.roundToInt(),
                windMax = dailyDto.wind_speed_10m_max.getOrNull(i),
                windGustMax = dailyDto.wind_gusts_10m_max.getOrNull(i),
                windDirection = dailyDto.wind_direction_10m_dominant.getOrNull(i)?.roundToInt()
            )
        }

        return WeatherBundle(
            place = place.copy(timezone = timezone),
            current = current,
            hourly = hourly,
            minutely = minutely,
            daily = daily,
            air = mapAir(air),
            fetchedAt = fetchedAt,
            timezone = timezone,
            utcOffsetSeconds = forecast.utc_offset_seconds
        )
    }

    private fun mapAir(response: AirQualityResponse?): AirQuality? {
        val current = response?.current ?: return null
        val cn = ChinaAqi.calculate(
            pm25 = current.pm2_5,
            pm10 = current.pm10,
            so2 = current.sulphur_dioxide,
            no2 = current.nitrogen_dioxide,
            coUg = current.carbon_monoxide,
            o3 = current.ozone
        )
        val fallbackAqi = current.us_aqi?.roundToInt() ?: current.european_aqi?.roundToInt()
        val aqi = cn?.aqi ?: fallbackAqi ?: return null
        val category = cn?.category ?: when {
            aqi <= 50 -> "优"
            aqi <= 100 -> "良"
            aqi <= 150 -> "轻度污染"
            aqi <= 200 -> "中度污染"
            aqi <= 300 -> "重度污染"
            else -> "严重污染"
        }
        val hourly = response.hourly?.let { h ->
            h.time.mapIndexedNotNull { i, value ->
                val time = parseTime(value) ?: return@mapIndexedNotNull null
                AirPoint(
                    time = time,
                    pm25 = h.pm2_5.getOrNull(i),
                    pm10 = h.pm10.getOrNull(i),
                    aqi = h.european_aqi.getOrNull(i)?.roundToInt()
                        ?: h.us_aqi.getOrNull(i)?.roundToInt()
                )
            }
        }.orEmpty()
        return AirQuality(
            aqi = aqi,
            category = category,
            primary = cn?.primary,
            advice = cn?.advice ?: aqiAdvice(category),
            pm25 = current.pm2_5,
            pm10 = current.pm10,
            o3 = current.ozone,
            no2 = current.nitrogen_dioxide,
            so2 = current.sulphur_dioxide,
            co = current.carbon_monoxide,
            europeanAqi = current.european_aqi?.roundToInt(),
            usAqi = current.us_aqi?.roundToInt(),
            hourly = hourly
        )
    }

    private fun saveCache(
        bundle: WeatherBundle,
        forecast: ForecastResponse,
        air: AirQualityResponse?
    ) {
        runCatching {
            cacheDir.mkdirs()
            val cached = CachedWeather(
                place = bundle.place,
                forecastJson = json.encodeToString(ForecastResponse.serializer(), forecast),
                airJson = air?.let { json.encodeToString(AirQualityResponse.serializer(), it) },
                fetchedAt = bundle.fetchedAt
            )
            cacheFile(bundle.place).writeText(json.encodeToString(CachedWeather.serializer(), cached))
        }
    }

    private fun cacheFile(place: Place): File {
        val lat = String.format(Locale.US, "%.3f", place.latitude)
        val lon = String.format(Locale.US, "%.3f", place.longitude)
        return File(cacheDir, "weather_${lat}_${lon}.json")
    }

    private fun parseTime(value: String?): LocalDateTime? =
        value?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }

    private fun parseDate(value: String?): LocalDate? =
        value?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
}
