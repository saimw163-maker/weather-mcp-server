package io.github.saimw163maker.weathermcp.util

import kotlinx.coroutines.delay

internal suspend fun <T> retry(times: Int, delayMs: Long, block: suspend () -> T): T {
    var lastError: Throwable? = null
    repeat(times) { attempt ->
        runCatching { return block() }
            .onFailure { lastError = it }
        if (attempt < times - 1) delay(delayMs)
    }
    throw lastError ?: error("Retry exhausted after $times attempts")
}
