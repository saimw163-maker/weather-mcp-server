package io.github.saimw163maker.weathermcp.weather

import io.github.saimw163maker.weathermcp.config.AppConfig
import io.github.saimw163maker.weathermcp.util.TtlCache
import io.github.saimw163maker.weathermcp.util.sharedJson
import io.github.saimw163maker.weathermcp.weather.sources.MetNoSource
import io.github.saimw163maker.weathermcp.weather.sources.OpenMeteoSource
import io.github.saimw163maker.weathermcp.weather.sources.Timer7Source
import io.github.saimw163maker.weathermcp.weather.sources.WttrSource
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.slf4j.LoggerFactory

internal class WeatherService(
    private val config: AppConfig,
    private val client: HttpClient = HttpClient(CIO) {
        install(HttpTimeout) {
            requestTimeoutMillis = config.httpTimeoutMillis
            connectTimeoutMillis = config.connectTimeoutMillis
            socketTimeoutMillis = config.socketTimeoutMillis
        }
        install(ContentNegotiation) {
            json(sharedJson)
        }
    }
) : WeatherProvider {
    private val log = LoggerFactory.getLogger(WeatherService::class.java)

    private val geocodeCache = TtlCache<Pair<String, String>, GeoResult>(3600_000L)
    private val weatherCache = TtlCache<Pair<String, String>, String>(300_000L)

    private val sources: List<WeatherSource> = listOf(
        OpenMeteoSource(config, client),
        WttrSource(client),
        MetNoSource(client),
        Timer7Source(client),
    )

    override suspend fun getCurrentWeather(city: String, language: String?): String {
        val lang = language ?: "en"
        val cacheKey = city to lang

        weatherCache.get(cacheKey)?.let { return it }

        val place = runCatching { geocodeCity(city, lang) }.getOrNull()
        if (place == null) log.warn("Geocoding failed for city={}", city)

        val result = sources.asSequence()
            .filter { place != null || !it.requiresGeocoding }
            .firstNotNullOfOrNull { source ->
                runCatching { source.getWeather(city, place) }
                    .onSuccess { log.info("Source '{}' succeeded for city={}", source.name, city) }
                    .getOrNull()
            }

        val output = result
            ?: "Не удалось получить погоду для '$city' ни из одного источника (Open-Meteo, wttr.in, met.no, 7Timer!)."

        weatherCache.set(cacheKey, output)
        return output
    }

    override suspend fun getWeatherForCities(cities: List<String>, language: String?): String {
        if (cities.isEmpty()) return "No cities provided."

        return coroutineScope {
            val results: List<Pair<String, String>> = cities.map { city ->
                async {
                    city to runCatching { getCurrentWeather(city, language) }
                        .getOrElse { "Ошибка получения погоды для '$city'." }
                }
            }.awaitAll()
            results.joinToString("\n\n---\n\n") { (city, weather) ->
                "--- $city ---\n$weather"
            }
        }
    }

    override suspend fun getForecast(city: String, days: Int, language: String?): String {
        val lang = language ?: "en"
        val cacheKey = city to "forecast-$days-$lang"

        weatherCache.get(cacheKey)?.let { return it }

        val place = runCatching { geocodeCity(city, lang) }.getOrNull()
        if (place == null) log.warn("Geocoding failed for city={}", city)

        val result = place?.let { firstForecastResult(city, it, days) }

        val output = result
            ?: "Не удалось получить прогноз погоды для '$city' на $days дней."

        weatherCache.set(cacheKey, output)
        return output
    }

    private suspend fun firstForecastResult(city: String, place: GeoResult, days: Int): String? {
        val hourly = days == 1
        return sources.asSequence()
            .filterIsInstance<ForecastSource>()
            .firstNotNullOfOrNull { source ->
                runCatching {
                    if (hourly) source.getHourlyForecast(city, place, place.timezone)
                    else source.getForecast(city, place, days)
                }.onSuccess {
                    log.info(
                        "{} forecast source '{}' succeeded for city={}",
                        if (hourly) "Hourly" else "Forecast",
                        source.name,
                        city
                    )
                }.getOrNull()
            }
    }

    private suspend fun geocodeCity(city: String, language: String): GeoResult {
        val cacheKey = city to language

        geocodeCache.get(cacheKey)?.let { return it }

        val geo = client.get("https://geocoding-api.open-meteo.com/v1/search") {
            parameter("name", city)
            parameter("count", 1)
            parameter("language", language)
        }.body<GeocodingResponse>()

        val result = geo.results?.firstOrNull()
            ?: throw IllegalArgumentException("City '$city' not found in geocoding results.")

        geocodeCache.set(cacheKey, result)
        return result
    }
}
