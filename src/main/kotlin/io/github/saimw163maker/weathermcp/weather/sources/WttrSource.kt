package io.github.saimw163maker.weathermcp.weather.sources

import io.github.saimw163maker.weathermcp.weather.GeoResult
import io.github.saimw163maker.weathermcp.weather.WeatherSource
import io.github.saimw163maker.weathermcp.weather.WttrResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

internal class WttrSource(
    private val client: HttpClient
) : WeatherSource {
    override val name = "wttr.in"
    override val requiresGeocoding = false

    override suspend fun getWeather(city: String, place: GeoResult?): String? {
        return runCatching {
            val wttr = client.get("https://wttr.in/${city}") {
                parameter("format", "j1")
            }.body<WttrResponse>()
            val current = wttr.currentCondition.firstOrNull() ?: return@runCatching null
            val description = current.weatherDesc.firstOrNull()?.value ?: "unknown"
            buildString {
                appendLine("Source: wttr.in (fallback)")
                appendLine("Location: $city")
                appendLine("Temperature: ${current.tempC}°C")
                appendLine("Feels like: ${current.feelsLikeC}°C")
                appendLine("Humidity: ${current.humidity}%")
                appendLine("Wind speed: ${current.windspeedKmph} km/h")
                append("Condition: $description")
            }
        }.getOrNull()
    }
}
