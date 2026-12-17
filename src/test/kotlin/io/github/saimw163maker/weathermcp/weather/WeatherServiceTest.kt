package io.github.saimw163maker.weathermcp.weather

import io.github.saimw163maker.weathermcp.config.AppConfig
import io.github.saimw163maker.weathermcp.util.retry
import io.github.saimw163maker.weathermcp.util.sharedJson
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val config = AppConfig()
private val JSON = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

class WeatherServiceTest {

    @Test
    fun `open-meteo response is formatted correctly`() = runTest {
        val client = HttpClient(MockEngine { request ->
            when {
                request.url.host.contains("geocoding") -> respond(content = GEO, headers = JSON)
                request.url.host.contains("open-meteo") -> respond(content = OPENMETEO, headers = JSON)
                else -> respond(content = "{}", status = HttpStatusCode.NotFound, headers = JSON)
            }
        }) { install(ContentNegotiation) { json(sharedJson) } }

        val result = WeatherService(config, client).getCurrentWeather("London", null)

        assertTrue(result.contains("Source: Open-Meteo"))
        assertTrue(result.contains("London"))
        assertTrue(result.contains("18.5°C"))
        assertTrue(result.contains("65%"))
        assertTrue(result.contains("12.0 km/h"))
    }

    @Test
    fun `wttr response is formatted correctly`() = runTest {
        val client = HttpClient(MockEngine { request ->
            when {
                request.url.host.contains("geocoding") -> respond(content = GEO, headers = JSON)
                request.url.host.contains("open-meteo") -> respond(content = """{"current": null}""", headers = JSON)
                request.url.host.contains("wttr") -> respond(content = WTTR, headers = JSON)
                else -> respond(content = "{}", status = HttpStatusCode.NotFound, headers = JSON)
            }
        }) { install(ContentNegotiation) { json(sharedJson) } }

        val result = WeatherService(config, client).getCurrentWeather("London", null)

        assertTrue(result.contains("Source: wttr.in"))
        assertTrue(result.contains("20"))
        assertTrue(result.contains("Partly cloudy"))
    }

    @Test
    fun `met-no response is formatted correctly when open-meteo and wttr fail`() = runTest {
        val client = HttpClient(MockEngine { request ->
            when {
                request.url.host.contains("geocoding") -> respond(content = GEO, headers = JSON)
                request.url.host.contains("open-meteo") -> respond(content = """{"current": null}""", headers = JSON)
                request.url.host.contains("wttr") -> respond(content = "error", status = HttpStatusCode.InternalServerError, headers = JSON)
                request.url.host.contains("met.no") -> respond(content = METNO, headers = JSON)
                else -> respond(content = "{}", status = HttpStatusCode.NotFound, headers = JSON)
            }
        }) { install(ContentNegotiation) { json(sharedJson) } }

        val result = WeatherService(config, client).getCurrentWeather("London", null)

        assertTrue(result.contains("Source: met.no"))
        assertTrue(result.contains("17.0°C"))
        assertTrue(result.contains("70.0%"))
        assertTrue(result.contains("partlycloudy_day"))
    }

    @Test
    fun `all sources fail returns error message`() = runTest {
        val client = HttpClient(MockEngine {
            respond(content = "{}", status = HttpStatusCode.InternalServerError, headers = JSON)
        }) { install(ContentNegotiation) { json(sharedJson) } }

        val result = WeatherService(config, client).getCurrentWeather("Nowhere City", null)

        assertTrue(result.contains("Не удалось получить погоду"))
        assertTrue(result.contains("Nowhere City"))
        assertTrue(result.contains("7Timer"))
    }

    @Test
    fun `multiple cities are fetched in parallel`() = runTest {
        val client = HttpClient(MockEngine { request ->
            when {
                request.url.host.contains("geocoding") -> {
                    val cityName = request.url.parameters["name"] ?: "Unknown"
                    respond(content = """{"results":[{"name":"$cityName","latitude":51.5,"longitude":-0.13,"country":"UK"}]}""", headers = JSON)
                }
                request.url.host.contains("open-meteo") -> respond(content = OPENMETEO, headers = JSON)
                else -> respond(content = "{}", status = HttpStatusCode.NotFound, headers = JSON)
            }
        }) { install(ContentNegotiation) { json(sharedJson) } }

        val result = WeatherService(config, client).getWeatherForCities(listOf("London", "Paris"), null)

        assertTrue(result.contains("--- London ---"))
        assertTrue(result.contains("--- Paris ---"))
        assertTrue(result.contains("18.5°C"))
        assertTrue(result.contains("Source: Open-Meteo"))
    }

    @Test
    fun `timer7 response is formatted correctly`() = runTest {
        val client = HttpClient(MockEngine { request ->
            when {
                request.url.host.contains("geocoding") -> respond(content = GEO, headers = JSON)
                request.url.host.contains("open-meteo") -> respond(content = """{"current": null}""", headers = JSON)
                request.url.host.contains("wttr") -> respond(content = "error", status = HttpStatusCode.InternalServerError, headers = JSON)
                request.url.host.contains("met.no") -> respond(content = "error", status = HttpStatusCode.InternalServerError, headers = JSON)
                request.url.host.contains("7timer") -> respond(content = TIMER7, headers = JSON)
                else -> respond(content = "{}", status = HttpStatusCode.NotFound, headers = JSON)
            }
        }) { install(ContentNegotiation) { json(sharedJson) } }

        val result = WeatherService(config, client).getCurrentWeather("London", null)

        assertTrue(result.contains("Source: 7Timer"))
        assertTrue(result.contains("London"))
        assertTrue(result.contains("18°C"))
        assertTrue(result.contains("Partly cloudy"))
    }

    @Test
    fun `geocoding failure still tries wttr fallback`() = runTest {
        val client = HttpClient(MockEngine { request ->
            when {
                request.url.host.contains("geocoding") -> respond(content = """{"results": null}""", headers = JSON)
                request.url.host.contains("wttr") -> respond(content = WTTR, headers = JSON)
                else -> respond(content = "{}", status = HttpStatusCode.NotFound, headers = JSON)
            }
        }) { install(ContentNegotiation) { json(sharedJson) } }

        val result = WeatherService(config, client).getCurrentWeather("Unknown", null)

        assertTrue(result.contains("Source: wttr.in"))
        assertTrue(result.contains("20"))
    }

    @Test
    fun `retry helper succeeds on later attempt`() = runTest {
        var attempts = 0
        val result = retry(3, 10) {
            attempts++
            if (attempts < 2) throw RuntimeException("Attempt $attempts failed")
            "success"
        }
        assertEquals("success", result)
        assertEquals(2, attempts)
    }

    @Test
    fun `retry helper throws after all attempts exhausted`() = runTest {
        var attempts = 0
        val thrown = try {
            retry(2, 10) {
                attempts++
                throw RuntimeException("fail")
            }
            null
        } catch (e: Throwable) {
            e
        }
        assertTrue(thrown is RuntimeException)
        assertEquals(2, attempts)
    }

    @Test
    fun `hourly forecast for 1 day is formatted correctly`() = runTest {
        val client = HttpClient(MockEngine { request ->
            when {
                request.url.host.contains("geocoding") -> respond(content = GEO, headers = JSON)
                request.url.host.contains("open-meteo") -> respond(content = HOURLY, headers = JSON)
                else -> respond(content = "{}", status = HttpStatusCode.NotFound, headers = JSON)
            }
        }) { install(ContentNegotiation) { json(sharedJson) } }

        val result = WeatherService(config, client).getForecast("London", 1, null)

        assertTrue(result.contains("Source: Open-Meteo (hourly forecast)"))
        assertTrue(result.contains("London"))
        assertTrue(result.contains("15.2°C"))
        assertTrue(result.contains("80%"))
        assertTrue(result.contains("8.0 km/h"))
    }

    @Test
    fun `daily forecast for 3 days is formatted correctly`() = runTest {
        val client = HttpClient(MockEngine { request ->
            when {
                request.url.host.contains("geocoding") -> respond(content = GEO, headers = JSON)
                request.url.host.contains("open-meteo") -> respond(content = DAILY_3DAYS, headers = JSON)
                else -> respond(content = "{}", status = HttpStatusCode.NotFound, headers = JSON)
            }
        }) { install(ContentNegotiation) { json(sharedJson) } }

        val result = WeatherService(config, client).getForecast("London", 3, null)

        assertTrue(result.contains("Source: Open-Meteo (forecast 3 days)"))
        assertTrue(result.contains("London"))
        assertTrue(result.contains("18.5°C"))
        assertTrue(result.contains("22.3°C"))
    }
}

private const val GEO = """{"results":[{"name":"London","latitude":51.5,"longitude":-0.13,"country":"United Kingdom"}]}"""
private const val OPENMETEO = """{"current":{"time":"2025-06-05T12:00","temperature_2m":18.5,"relative_humidity_2m":65,"apparent_temperature":16.2,"wind_speed_10m":12.0,"weather_code":2}}"""
private const val HOURLY = """{"hourly":{"time":["2025-06-05T00:00","2025-06-05T01:00","2025-06-05T02:00"],"temperature_2m":[15.2,14.8,14.5],"relative_humidity_2m":[80,82,85],"wind_speed_10m":[8.0,7.5,9.0],"weather_code":[1,2,3]}}"""
private const val DAILY_3DAYS = """{"daily":{"time":["2025-06-05","2025-06-06","2025-06-07"],"temperature_2m_max":[18.5,22.3,20.1],"temperature_2m_min":[10.2,12.0,11.5],"relative_humidity_2m_max":[84,75,80],"wind_speed_10m_max":[10.7,15.2,12.0],"weather_code":[2,1,0]}}"""
private const val WTTR = """{"current_condition":[{"temp_C":"20","FeelsLikeC":"18","humidity":"60","windspeedKmph":"15","weatherDesc":[{"value":"Partly cloudy"}]}]}"""
private const val METNO = """{"properties":{"timeseries":[{"time":"2025-06-05T12:00:00Z","data":{"instant":{"details":{"air_temperature":17.0,"relative_humidity":70.0,"wind_speed":5.5}},"next_1_hours":{"summary":{"symbol_code":"partlycloudy_day"}}}}]}}"""
private const val TIMER7 = """{"product":"civil","init":"2025060500","dataseries":[{"timepoint":3,"cloudcover":3,"temp2m":18,"rh2m":57,"wind10m":{"direction":"NW","speed":4},"prec_type":"none"}]}"""
