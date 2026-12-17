package io.github.saimw163maker.weathermcp.weather.sources

import io.github.saimw163maker.weathermcp.config.AppConfig
import io.github.saimw163maker.weathermcp.weather.DailyWeather
import io.github.saimw163maker.weathermcp.weather.ForecastResponse
import io.github.saimw163maker.weathermcp.weather.HourlyWeather
import io.github.saimw163maker.weathermcp.weather.ForecastSource
import io.github.saimw163maker.weathermcp.weather.GeoResult
import io.github.saimw163maker.weathermcp.weather.WeatherSource
import io.github.saimw163maker.weathermcp.util.retry
import io.github.saimw163maker.weathermcp.weather.weatherCodeDescription
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal class OpenMeteoSource(
    private val config: AppConfig,
    private val client: HttpClient
) : WeatherSource, ForecastSource {
    override val name = "Open-Meteo"
    override val requiresGeocoding = true

    override suspend fun getWeather(city: String, place: GeoResult?): String? {
        val p = place ?: return null
        return runCatching {
            val weather = retry(config.retryTimes, config.retryDelayMs) {
                client.get("https://api.open-meteo.com/v1/forecast") {
                    parameter("latitude", p.latitude)
                    parameter("longitude", p.longitude)
                    parameter("current", "temperature_2m,relative_humidity_2m,apparent_temperature,wind_speed_10m,weather_code")
                    parameter("timezone", p.timezone.takeIf(String::isNotBlank) ?: "auto")
                }.body<ForecastResponse>()
            }
            val current = weather.current ?: error("No current weather data")
            val localTime = current.time.toLocalTime(p.timezone)
            buildString {
                appendLine("Source: Open-Meteo")
                appendLine("Location: ${p.name}, ${p.country}")
                appendLine("Time: $localTime")
                appendLine("Temperature: ${current.temperature2m}°C")
                appendLine("Feels like: ${current.apparentTemperature}°C")
                appendLine("Humidity: ${current.relativeHumidity2m}%")
                appendLine("Wind speed: ${current.windSpeed10m} km/h")
                val desc = weatherCodeDescription(current.weatherCode)
                append("Condition: $desc (code ${current.weatherCode})")
            }
        }.getOrNull()
    }

    override suspend fun getForecast(city: String, place: GeoResult, days: Int): String? {
        val p = place
        return runCatching {
            val weather = retry(config.retryTimes, config.retryDelayMs) {
                client.get("https://api.open-meteo.com/v1/forecast") {
                    parameter("latitude", p.latitude)
                    parameter("longitude", p.longitude)
                    parameter("daily", "temperature_2m_max,temperature_2m_min,relative_humidity_2m_max,wind_speed_10m_max,weather_code")
                    parameter("timezone", p.timezone.takeIf(String::isNotBlank) ?: "auto")
                    parameter("forecast_days", days)
                }.body<ForecastResponse>()
            }
            val daily = weather.daily ?: error("No daily forecast data")
            buildString {
                appendLine("Source: Open-Meteo (forecast $days days)")
                appendLine("Location: ${p.name}, ${p.country}")
                for (i in daily.dates.indices) {
                    val date = daily.dates[i]
                    val desc = weatherCodeDescription(daily.codes[i])
                    appendLine("Date: $date")
                    appendLine("  Temp: ${daily.tempMin[i]}°C ... ${daily.tempMax[i]}°C")
                    appendLine("  Humidity: ${daily.humidityMax[i]}%")
                    appendLine("  Wind: ${daily.windMax[i]} km/h")
                    append("  Condition: $desc (code ${daily.codes[i]})")
                    if (i < daily.dates.lastIndex) append("\n")
                }
            }
        }.getOrNull()
    }

    override suspend fun getHourlyForecast(city: String, place: GeoResult, timezone: String): String? {
        val p = place
        return runCatching {
            val weather = retry(config.retryTimes, config.retryDelayMs) {
                client.get("https://api.open-meteo.com/v1/forecast") {
                    parameter("latitude", p.latitude)
                    parameter("longitude", p.longitude)
                    parameter("hourly", "temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code")
                    parameter("timezone", timezone.takeIf(String::isNotBlank) ?: "auto")
                    parameter("forecast_days", 1)
                }.body<ForecastResponse>()
            }
            val hourly = weather.hourly ?: error("No hourly forecast data")
            buildString {
                appendLine("Source: Open-Meteo (hourly forecast)")
                appendLine("Location: ${p.name}, ${p.country}")
                for (i in hourly.times.indices) {
                    val time = hourly.times[i].toLocalTime(timezone)
                    val desc = weatherCodeDescription(hourly.codes[i])
                    append("  $time — ${hourly.temperatures[i]}°C, ${hourly.humidities[i]}%, Wind: ${hourly.winds[i]} km/h — $desc")
                    if (i < hourly.times.lastIndex) append("\n")
                }
            }
        }.getOrNull()
    }

    private fun String.toLocalTime(timezone: String): String {
        val iso = if (endsWith("Z")) substring(0, length - 1) else this
        val local = runCatching { LocalDateTime.parse(iso) }.getOrNull() ?: return this
        val explicitTz = timezone.takeIf { it.isNotBlank() && it != "auto" }
            ?.let { runCatching { ZoneId.of(it) }.getOrNull() }
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        return if (explicitTz != null) {
            local.format(formatter)
        } else {
            local.atZone(java.time.ZoneOffset.UTC)
                .withZoneSameInstant(ZoneId.systemDefault())
                .format(formatter)
        }
    }
}
