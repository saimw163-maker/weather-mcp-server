package io.github.saimw163maker.weathermcp.mcpserver

import io.github.saimw163maker.weathermcp.config.AppConfig
import io.github.saimw163maker.weathermcp.weather.WeatherProvider
import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.server.ServerOptions
import io.modelcontextprotocol.kotlin.sdk.server.StdioServerTransport
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.Implementation
import io.modelcontextprotocol.kotlin.sdk.types.ServerCapabilities
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import io.modelcontextprotocol.kotlin.sdk.types.Tool
import io.modelcontextprotocol.kotlin.sdk.types.ToolSchema
import kotlinx.io.asSource
import kotlinx.io.asSink
import kotlinx.io.buffered
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.coroutines.awaitCancellation
import org.slf4j.LoggerFactory

internal class McpServer(
    private val weatherProvider: WeatherProvider,
    private val config: AppConfig
) {
    internal companion object {
        const val MIN_FORECAST_DAYS = 1
        const val MAX_FORECAST_DAYS = 7
        val SUPPORTED_FORECAST_DAYS = listOf(MIN_FORECAST_DAYS, 3, MAX_FORECAST_DAYS)
    }

    private val log = LoggerFactory.getLogger(McpServer::class.java)

    suspend fun run() {
        val inputSchema = ToolSchema(
            properties = buildJsonObject {
                put("city", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Single city name, e.g. London"))
                })
                put("cities", buildJsonObject {
                    put("type", JsonPrimitive("array"))
                    put("items", buildJsonObject {
                        put("type", JsonPrimitive("string"))
                    })
                    put("description", JsonPrimitive("Array of city names for parallel lookup, e.g. [\"London\",\"Paris\"]"))
                })
                put("language", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Optional language code for geocoding, e.g. en or ru"))
                })
                put("days", buildJsonObject {
                    put("type", JsonPrimitive("integer"))
                    put("description", JsonPrimitive("Forecast days: 1 (today with hourly breakdown), 3, or 7. Default is 1."))
                    put("enum", buildJsonArray {
                        SUPPORTED_FORECAST_DAYS.forEach { add(JsonPrimitive(it)) }
                    })
                })
            },
            required = listOf("city")
        )

        val server = Server(
            serverInfo = Implementation(
                name = config.serverName,
                version = config.serverVersion
            ),
            options = ServerOptions(
                capabilities = ServerCapabilities(
                    tools = ServerCapabilities.Tools(listChanged = false)
                )
            )
        ) {
            addTool(
                tool = Tool(
                    name = "get_weather",
                    description = "Get weather forecast by city name. Supports both single and multiple cities " +
                        "(parallel lookup). Default is 1-day forecast with hourly breakdown. " +
                        "Use 'days' for 3 or 7 day forecast.",
                    inputSchema = inputSchema
                )
            ) { request: CallToolRequest ->
                handleWeatherCall(request)
            }
        }

        val transport = StdioServerTransport(
            System.`in`.asSource().buffered(),
            System.out.asSink().buffered()
        ) { }
        server.createSession(transport)
        awaitCancellation()
    }

    internal suspend fun handleWeatherCall(request: CallToolRequest): CallToolResult {
        val arguments = request.arguments
        val language = arguments?.get("language")?.jsonPrimitive?.contentOrNull
        val days = arguments?.get("days")?.jsonPrimitive?.intOrNull
        val cities = arguments?.get("cities")?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.contentOrNull?.takeIf(String::isNotBlank) }

        if (!cities.isNullOrEmpty()) {
            val weather = runCatching {
                weatherProvider.getWeatherForCities(cities, language)
            }.getOrElse { e ->
                log.error("Weather call failed for cities={}", cities, e)
                "Не удалось получить погоду для городов ${cities.joinToString(", ") { "'$it'" }}."
            }
            return CallToolResult(content = listOf(TextContent(weather)))
        }

        val city = arguments?.get("city")?.jsonPrimitive?.contentOrNull
        if (city.isNullOrBlank()) {
            return CallToolResult(
                content = listOf(TextContent("Missing required argument: city (or cities array)")),
                isError = true
            )
        }

        val forecastDays = (days ?: MIN_FORECAST_DAYS).coerceIn(MIN_FORECAST_DAYS, MAX_FORECAST_DAYS)
        val weather = runCatching {
            weatherProvider.getForecast(city, forecastDays, language)
        }.getOrElse { e ->
            log.error("Forecast call failed for city={}", city, e)
            "Не удалось получить прогноз погоды для '$city' на $forecastDays дней."
        }

        return CallToolResult(content = listOf(TextContent(weather)))
    }
}
