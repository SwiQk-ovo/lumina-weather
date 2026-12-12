package com.lumina.weather.core.network

import com.lumina.weather.core.model.AirQualityResponse
import com.lumina.weather.core.model.ForecastResponse
import com.lumina.weather.core.model.GeocodingResponse
import com.lumina.weather.core.model.Place
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class WeatherApiException(message: String, cause: Throwable? = null) : IOException(message, cause)

class OpenMeteoApi(
    private val client: OkHttpClient = defaultClient
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    fun forecast(latitude: Double, longitude: Double): ForecastResponse {
        val url = "https://api.open-meteo.com/v1/forecast".toHttpUrl().newBuilder()
            .addQueryParameter("latitude", latitude.toString())
            .addQueryParameter("longitude", longitude.toString())
            .addQueryParameter(
                "current",
                "temperature_2m,relative_humidity_2m,apparent_temperature,is_day," +
                    "precipitation,weather_code,cloud_cover,pressure_msl,surface_pressure," +
                    "wind_speed_10m,wind_direction_10m,wind_gusts_10m"
            )
            .addQueryParameter(
                "hourly",
                "temperature_2m,relative_humidity_2m,apparent_temperature," +
                    "precipitation_probability,precipitation,weather_code,cloud_cover," +
                    "wind_speed_10m,wind_direction_10m,wind_gusts_10m,uv_index," +
                    "visibility,dew_point_2m"
            )
            .addQueryParameter("minutely_15", "precipitation,rain,snowfall,weather_code")
            .addQueryParameter(
                "daily",
                "weather_code,temperature_2m_max,temperature_2m_min," +
                    "apparent_temperature_max,apparent_temperature_min,sunrise,sunset," +
                    "daylight_duration,uv_index_max,precipitation_sum,rain_sum,snowfall_sum," +
                    "precipitation_hours,precipitation_probability_max,wind_speed_10m_max," +
                    "wind_gusts_10m_max,wind_direction_10m_dominant"
            )
            .addQueryParameter("timezone", "auto")
            .addQueryParameter("forecast_days", "10")
            .addQueryParameter("forecast_minutely_15", "8")
            .addQueryParameter("models", "best_match")
            .build()
        return json.decodeFromString(request(url.toString()))
    }

    fun airQuality(latitude: Double, longitude: Double): AirQualityResponse {
        val url = "https://air-quality-api.open-meteo.com/v1/air-quality".toHttpUrl().newBuilder()
            .addQueryParameter("latitude", latitude.toString())
            .addQueryParameter("longitude", longitude.toString())
            .addQueryParameter(
                "current",
                "european_aqi,us_aqi,pm10,pm2_5,carbon_monoxide," +
                    "nitrogen_dioxide,sulphur_dioxide,ozone"
            )
            .addQueryParameter("hourly", "pm2_5,pm10,european_aqi,us_aqi")
            .addQueryParameter("timezone", "auto")
            .addQueryParameter("forecast_days", "2")
            .build()
        return json.decodeFromString(request(url.toString()))
    }

    fun searchPlaces(query: String): List<Place> {
        if (query.isBlank()) return emptyList()
        val url = "https://geocoding-api.open-meteo.com/v1/search".toHttpUrl().newBuilder()
            .addQueryParameter("name", query.trim())
            .addQueryParameter("count", "10")
            .addQueryParameter("language", "zh")
            .addQueryParameter("format", "json")
            .build()
        val response = json.decodeFromString<GeocodingResponse>(request(url.toString()))
        return response.results.orEmpty()
            .asSequence()
            .filter { it.latitude != 0.0 && it.longitude != 0.0 }
            .sortedWith(compareByDescending<com.lumina.weather.core.model.GeoResult> { it.population ?: 0L }
                .thenBy { it.name })
            .map {
                Place(
                    id = it.id,
                    name = it.name,
                    admin1 = it.admin1 ?: it.admin2,
                    country = it.country,
                    latitude = it.latitude,
                    longitude = it.longitude,
                    timezone = it.timezone
                )
            }
            .distinctBy { "${it.name}|${it.admin1}|${it.country}" }
            .take(8)
            .toList()
    }

    private fun request(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "LuminaWeather/1.0 (Android; +https://github.com/lumina-weather)")
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string()
            if (!response.isSuccessful) {
                throw WeatherApiException("天气服务返回 ${response.code}，请稍后再试")
            }
            if (body.isNullOrBlank()) {
                throw WeatherApiException("天气服务返回了空数据")
            }
            return body
        }
    }

    companion object {
        private val defaultClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(18, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
        }
    }
}
