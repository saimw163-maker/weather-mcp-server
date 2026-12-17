package io.github.saimw163maker.weathermcp.weather

internal interface WeatherSource {
    val name: String
    val requiresGeocoding: Boolean
    suspend fun getWeather(city: String, place: GeoResult?): String?
}
