# weather-mcp-server

A [Model Context Protocol](https://modelcontextprotocol.io) (MCP) server that provides
current weather and multi-day forecasts over stdio. It queries several free weather
services and falls back between them, so a single provider outage does not break the tool.

## Features

- **One tool, `get_weather`** — current weather and 1/3/7-day forecasts by city name.
- **Single or parallel lookup** — pass one `city` or an array of `cities`.
- **Resilient data sources** with automatic fallback:
  1. [Open-Meteo](https://open-meteo.com) (geocoding + current + forecasts)
  2. [wttr.in](https://wttr.in)
  3. [met.no](https://api.met.no) (Norwegian Meteorological Institute)
  4. [7Timer!](https://www.7timer.info)
- **Caching** — geocoding results are cached for 1 hour, weather answers for 5 minutes.
- **Retries with backoff** on transient HTTP failures.
- **Configurable via environment variables** — no API keys required.

## Requirements

- JDK 17+
- Gradle wrapper is included (`./gradlew`)

## Build

```bash
./gradlew build          # compile, test, detekt
./gradlew installDist    # produce a runnable distribution in build/install/weather-mcp-server
```

Run the server:

```bash
./build/install/weather-mcp-server/bin/weather-mcp-server
```

## MCP client configuration

Example for an MCP client that launches servers over stdio
(see `mcp.example.json` — copy it and use absolute paths on your machine):

```json
{
  "mcpServers": {
    "weather-kotlin": {
      "command": "/absolute/path/to/weather-mcp/build/install/weather-mcp-server/bin/weather-mcp-server",
      "args": []
    }
  }
}
```

## Tool: `get_weather`

| Parameter  | Type    | Required | Description                                                                 |
|------------|---------|----------|-----------------------------------------------------------------------------|
| `city`     | string  | yes*     | Single city name, e.g. `London`                                             |
| `cities`   | array   | no       | Array of city names for parallel lookup, e.g. `["London", "Paris"]`         |
| `language` | string  | no       | Language code for geocoding, e.g. `en` or `ru`                              |
| `days`     | integer | no       | Forecast horizon: `1` (today with hourly breakdown), `3`, or `7`. Default 1 |

\* `city` or `cities` must be provided.

## Configuration (environment variables)

| Variable                | Default             | Description                          |
|-------------------------|---------------------|--------------------------------------|
| `HTTP_TIMEOUT_SECONDS`  | `12`                | Request timeout                      |
| `CONNECT_TIMEOUT_SECONDS` | `8`               | Connection timeout                   |
| `SOCKET_TIMEOUT_SECONDS`| `12`                | Socket timeout                       |
| `RETRY_TIMES`           | `3`                 | Retry attempts per request           |
| `RETRY_DELAY_MS`        | `700`               | Delay between retries                |
| `MCP_SERVER_NAME`       | `weather-mcp-server`| Reported MCP server name             |
| `MCP_SERVER_VERSION`    | `1.0.0`             | Reported MCP server version          |
| `DEBUG_LOG_PATH`        | `mcp-debug.log`     | File appender log location           |
| `LOG_LEVEL`             | `INFO`              | Root log level                       |

Logs are written to both stderr and the debug log file (stderr only, because MCP uses
stdout for the protocol).

## Development

```bash
./gradlew test     # unit tests
./gradlew detekt   # static analysis
```

CI (GitHub Actions) runs `./gradlew build` on every push and pull request.

## Data sources & attribution

Weather data is provided by the third-party services listed above. Each service has its
own terms of use — review them before deploying this server in production. met.no requests
a descriptive `User-Agent` header, which this server sends.

## License

[MIT](LICENSE)