package io.github.saimw163maker.weathermcp.config

internal class AppConfig(
    private val env: (String) -> String? = { System.getenv(it) }
) {
    val httpTimeoutMillis: Long
        get() = env("HTTP_TIMEOUT_SECONDS")?.toLongOrNull()?.times(1000) ?: 12_000L

    val connectTimeoutMillis: Long
        get() = env("CONNECT_TIMEOUT_SECONDS")?.toLongOrNull()?.times(1000) ?: 8_000L

    val socketTimeoutMillis: Long
        get() = env("SOCKET_TIMEOUT_SECONDS")?.toLongOrNull()?.times(1000) ?: 12_000L

    val retryTimes: Int
        get() = env("RETRY_TIMES")?.toIntOrNull() ?: 3

    val retryDelayMs: Long
        get() = env("RETRY_DELAY_MS")?.toLongOrNull() ?: 700L

    val serverName: String
        get() = env("MCP_SERVER_NAME") ?: "weather-mcp-server"

    val serverVersion: String
        get() = env("MCP_SERVER_VERSION") ?: "1.0.0"

    val debugLogPath: String?
        get() = env("DEBUG_LOG_PATH")

}
