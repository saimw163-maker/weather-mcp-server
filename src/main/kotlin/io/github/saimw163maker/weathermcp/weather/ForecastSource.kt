package io.github.saimw163maker.weathermcp.weather

internal interface ForecastSource : WeatherSource {
    suspend fun getForecast(city: String, place: GeoResult, days: Int): String?
    suspend fun getHourlyForecast(city: String, place: GeoResult, timezone: String): String?
}
