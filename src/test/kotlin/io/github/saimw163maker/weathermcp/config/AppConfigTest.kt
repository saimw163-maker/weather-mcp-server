package io.github.saimw163maker.weathermcp.config

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AppConfigTest {
    private val config = AppConfig()

    @Test
    fun `default values are reasonable`() {
        assertEquals(12_000L, config.httpTimeoutMillis)
        assertEquals(8_000L, config.connectTimeoutMillis)
        assertEquals(3, config.retryTimes)
        assertEquals(700L, config.retryDelayMs)
        assertEquals("weather-mcp-server", config.serverName)
        assertEquals("1.0.0", config.serverVersion)
    }

    @Test
    fun `environment variables override defaults`() {
        val env: (String) -> String? = { name ->
            when (name) {
                "HTTP_TIMEOUT_SECONDS" -> "30"
                "CONNECT_TIMEOUT_SECONDS" -> "15"
                "RETRY_TIMES" -> "5"
                "RETRY_DELAY_MS" -> "1000"
                "MCP_SERVER_NAME" -> "test-server"
                "MCP_SERVER_VERSION" -> "2.0.0-test"
                "SOCKET_TIMEOUT_SECONDS" -> "25"
                else -> null
            }
        }
        val config = AppConfig(env)
        assertEquals(30_000L, config.httpTimeoutMillis)
        assertEquals(15_000L, config.connectTimeoutMillis)
        assertEquals(25_000L, config.socketTimeoutMillis)
        assertEquals(5, config.retryTimes)
        assertEquals(1000L, config.retryDelayMs)
        assertEquals("test-server", config.serverName)
        assertEquals("2.0.0-test", config.serverVersion)
    }

    @Test
    fun `partial environment variables fall back to defaults`() {
        val env: (String) -> String? = { name ->
            if (name == "RETRY_TIMES") "10" else null
        }
        val config = AppConfig(env)
        assertEquals(10, config.retryTimes)
        assertEquals(12_000L, config.httpTimeoutMillis)
        assertEquals(700L, config.retryDelayMs)
    }

    @Test
    fun `invalid env values fall back to defaults`() {
        val env: (String) -> String? = { name ->
            when (name) {
                "HTTP_TIMEOUT_SECONDS" -> "not-a-number"
                "RETRY_TIMES" -> "abc"
                else -> null
            }
        }
        val config = AppConfig(env)
        assertEquals(12_000L, config.httpTimeoutMillis)
        assertEquals(3, config.retryTimes)
    }

    @Test
    fun `debugLogPath defaults to null`() {
        assertEquals(null, config.debugLogPath)
    }

    @Test
    fun `debugLogPath from environment`() {
        val env: (String) -> String? = { name ->
            if (name == "DEBUG_LOG_PATH") "/tmp/debug.log" else null
        }
        val config = AppConfig(env)
        assertEquals("/tmp/debug.log", config.debugLogPath)
    }
}
