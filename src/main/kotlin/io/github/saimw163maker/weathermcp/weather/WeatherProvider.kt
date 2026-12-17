package io.github.saimw163maker.weathermcp.weather

internal interface WeatherProvider {
    suspend fun getCurrentWeather(city: String, language: String?): String
    suspend fun getWeatherForCities(cities: List<String>, language: String?): String
    suspend fun getForecast(city: String, days: Int, language: String?): String
}
