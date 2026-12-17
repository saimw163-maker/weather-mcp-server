package io.github.saimw163maker.weathermcp.weather.sources

import io.github.saimw163maker.weathermcp.weather.GeoResult
import io.github.saimw163maker.weathermcp.weather.Timer7Response
import io.github.saimw163maker.weathermcp.weather.WeatherSource
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

internal class Timer7Source(
    private val client: HttpClient
) : WeatherSource {
    override val name = "7Timer!"
    override val requiresGeocoding = true

    override suspend fun getWeather(city: String, place: GeoResult?): String? {
        val p = place ?: return null
        return runCatching {
            val response = client.get("https://www.7timer.info/bin/api.pl") {
                parameter("lon", p.longitude)
                parameter("lat", p.latitude)
                parameter("product", "civil")
                parameter("output", "json")
            }.body<Timer7Response>()
            val point = response.dataseries.firstOrNull()
                ?: error("7Timer! returned no data")
            val tz = p.timezone.takeIf(String::isNotBlank)?.let { ZoneId.of(it) } ?: ZoneId.systemDefault()
            val displayTime = point.timepoint.toZonedDateTime(response.init, tz)
            buildString {
                appendLine("Source: 7Timer! (fallback)")
                appendLine("Location: ${p.name}, ${p.country}")
                appendLine("Time: $displayTime")
                appendLine("Temperature: ${point.temp2m}°C")
                appendLine("Humidity: ${point.rh2m}%")
                appendLine("Wind speed: ${point.wind10m.speed} m/s (${point.wind10m.direction})")
                appendLine("Precipitation: ${point.precType}")
                append("Cloud cover: ${describeCloudCover(point.cloudcover)}")
            }
        }.getOrNull()
    }

    private fun Int.toZonedDateTime(init: String, tz: ZoneId): String {
        val initDate = init.takeIf(String::isNotBlank)
            ?.let {
                val datePart = if (it.length >= MIN_INIT_LENGTH) it.substring(0, DATE_PART_LENGTH) else it
                java.time.LocalDate.parse(datePart, DateTimeFormatter.BASIC_ISO_DATE)
            }
            ?: java.time.LocalDate.now()
        val zdt = initDate.atTime(0, 0).atZone(java.time.ZoneOffset.UTC)
            .plusHours(this.toLong())
            .withZoneSameInstant(tz)
        return zdt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    }

    private fun describeCloudCover(code: Int): String = CLOUD_COVER[code] ?: "Unknown"
}

private const val MIN_INIT_LENGTH = 10
private const val DATE_PART_LENGTH = 8

private val CLOUD_COVER = mapOf(
    1 to "Clear (0-6%)",
    2 to "Mostly clear (6-19%)",
    3 to "Partly cloudy (19-31%)",
    4 to "Mostly cloudy (31-44%)",
    5 to "Cloudy (44-56%)",
    6 to "Very cloudy (56-69%)",
    7 to "Overcast (69-81%)",
    8 to "Very overcast (81-94%)",
    9 to "Fully overcast (94-100%)",
)
