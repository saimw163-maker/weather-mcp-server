package io.github.saimw163maker.weathermcp.weather.sources

import io.github.saimw163maker.weathermcp.weather.GeoResult
import io.github.saimw163maker.weathermcp.weather.MetNoResponse
import io.github.saimw163maker.weathermcp.weather.WeatherSource
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter

internal class MetNoSource(
    private val client: HttpClient
) : WeatherSource {
    override val name = "met.no"
    override val requiresGeocoding = true

    override suspend fun getWeather(city: String, place: GeoResult?): String? {
        val p = place ?: return null
        return runCatching {
            val response = client.get("https://api.met.no/weatherapi/locationforecast/2.0/compact") {
                header("User-Agent", "weather-mcp-server/1.0 (https://local.mcp)")
                parameter("lat", p.latitude)
                parameter("lon", p.longitude)
                parameter("timezone", p.timezone.takeIf(String::isNotBlank) ?: "UTC")
            }.body<MetNoResponse>()
            val point = response.properties.timeseries.firstOrNull()
                ?: error("met.no returned no timeseries")
            val details = point.data.instant.details
            val symbol = point.data.next1h?.summary?.symbolCode ?: "unknown"
            buildString {
                appendLine("Source: met.no (fallback)")
                appendLine("Location: ${p.name}, ${p.country}")
                appendLine("Time: ${point.time}")
                appendLine("Temperature: ${details.airTemperature}°C")
                appendLine("Humidity: ${details.relativeHumidity}%")
                appendLine("Wind speed: ${details.windSpeed} m/s")
                append("Condition: $symbol")
            }
        }.getOrNull()
    }
}
