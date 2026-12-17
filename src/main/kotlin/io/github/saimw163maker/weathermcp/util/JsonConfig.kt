package io.github.saimw163maker.weathermcp.util

import kotlinx.serialization.json.Json

internal val sharedJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}
