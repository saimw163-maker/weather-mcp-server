package io.github.saimw163maker.weathermcp.mcpserver

import io.github.saimw163maker.weathermcp.config.AppConfig
import io.github.saimw163maker.weathermcp.weather.WeatherProvider
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequestParams
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class McpServerTest {
    private val config = AppConfig()
    private val stubWeather = object : WeatherProvider {
        override suspend fun getCurrentWeather(city: String, language: String?): String {
            return "Source: stub\nLocation: $city\nTemperature: 20°C"
        }
        override suspend fun getWeatherForCities(cities: List<String>, language: String?): String {
            return cities.joinToString("\n\n---\n\n") { city ->
                "--- $city ---\nSource: stub\nLocation: $city\nTemperature: 20°C"
            }
        }
        override suspend fun getForecast(city: String, days: Int, language: String?): String {
            return "Source: stub\nLocation: $city\nForecast: $days days\nTemperature: 20°C"
        }
    }

    private val server = McpServer(stubWeather, config)

    @Test
    fun `tools call with city returns weather`() = runTest {
        val request = CallToolRequest(CallToolRequestParams(
            name = "get_weather", arguments = buildJsonObject { put("city", JsonPrimitive("London")) }
        ))
        val result = server.handleWeatherCall(request)
        val text = (result.content[0] as TextContent).text
        assertTrue(text.contains("London"))
        assertTrue(text.contains("20°C"))
    }

    @Test
    fun `tools call with city and language returns weather`() = runTest {
        val request = CallToolRequest(CallToolRequestParams(
            name = "get_weather", arguments = buildJsonObject {
                put("city", JsonPrimitive("London"))
                put("language", JsonPrimitive("ru"))
            }
        ))
        val result = server.handleWeatherCall(request)
        val text = (result.content[0] as TextContent).text
        assertTrue(text.contains("London"))
        assertTrue(text.contains("20°C"))
    }

    @Test
    fun `tools call with missing city returns error`() = runTest {
        val request = CallToolRequest(CallToolRequestParams(
            name = "get_weather", arguments = buildJsonObject { }
        ))
        val result = server.handleWeatherCall(request)
        assertTrue(result.isError == true)
        val text = (result.content[0] as TextContent).text
        assertTrue(text.contains("Missing required argument"))
    }

    @Test
    fun `tools call with cities array returns weather for each`() = runTest {
        val request = CallToolRequest(CallToolRequestParams(
            name = "get_weather", arguments = buildJsonObject {
                put("cities", buildJsonArray {
                    add(JsonPrimitive("London"))
                    add(JsonPrimitive("Paris"))
                })
            }
        ))
        val result = server.handleWeatherCall(request)
        val text = (result.content[0] as TextContent).text
        assertTrue(text.contains("London"))
        assertTrue(text.contains("Paris"))
        assertTrue(text.contains("20°C"))
    }

    @Test
    fun `empty cities array falls back to city param`() = runTest {
        val request = CallToolRequest(CallToolRequestParams(
            name = "get_weather", arguments = buildJsonObject {
                put("cities", buildJsonArray { })
                put("city", JsonPrimitive("Berlin"))
            }
        ))
        val result = server.handleWeatherCall(request)
        val text = (result.content[0] as TextContent).text
        assertTrue(text.contains("Berlin"))
        assertTrue(text.contains("20°C"))
    }
}
