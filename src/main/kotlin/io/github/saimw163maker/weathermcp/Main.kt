package io.github.saimw163maker.weathermcp

import io.github.saimw163maker.weathermcp.config.AppConfig
import io.github.saimw163maker.weathermcp.mcpserver.McpServer
import io.github.saimw163maker.weathermcp.weather.WeatherService
import kotlinx.coroutines.runBlocking

fun main() {
    val config = AppConfig()
    val weatherService = WeatherService(config)
    val mcpServer = McpServer(weatherService, config)
    runBlocking {
        mcpServer.run()
    }
}
