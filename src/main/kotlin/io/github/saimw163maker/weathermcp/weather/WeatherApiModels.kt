package io.github.saimw163maker.weathermcp.weather

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class GeocodingResponse(
    val results: List<GeoResult>? = null
)

@Serializable
internal data class GeoResult(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String,
    val timezone: String = ""
)

@Serializable
internal data class ForecastResponse(
    val current: CurrentWeather? = null,
    val daily: DailyWeather? = null,
    val hourly: HourlyWeather? = null
)

@Serializable
internal data class HourlyWeather(
    @SerialName("time") val times: List<String> = emptyList(),
    @SerialName("temperature_2m") val temperatures: List<Double> = emptyList(),
    @SerialName("relative_humidity_2m") val humidities: List<Int> = emptyList(),
    @SerialName("wind_speed_10m") val winds: List<Double> = emptyList(),
    @SerialName("weather_code") val codes: List<Int> = emptyList()
)

@Serializable
internal data class CurrentWeather(
    val time: String,
    @SerialName("temperature_2m") val temperature2m: Double,
    @SerialName("relative_humidity_2m") val relativeHumidity2m: Int,
    @SerialName("apparent_temperature") val apparentTemperature: Double,
    @SerialName("wind_speed_10m") val windSpeed10m: Double,
    @SerialName("weather_code") val weatherCode: Int
)

@Serializable
internal data class DailyWeather(
    @SerialName("time") val dates: List<String> = emptyList(),
    @SerialName("temperature_2m_max") val tempMax: List<Double> = emptyList(),
    @SerialName("temperature_2m_min") val tempMin: List<Double> = emptyList(),
    @SerialName("relative_humidity_2m_max") val humidityMax: List<Int> = emptyList(),
    @SerialName("wind_speed_10m_max") val windMax: List<Double> = emptyList(),
    @SerialName("weather_code") val codes: List<Int> = emptyList()
)

@Serializable
internal data class WttrResponse(
    @SerialName("current_condition") val currentCondition: List<WttrCurrent> = emptyList()
)

@Serializable
internal data class WttrCurrent(
    @SerialName("temp_C") val tempC: String,
    @SerialName("FeelsLikeC") val feelsLikeC: String,
    val humidity: String,
    @SerialName("windspeedKmph") val windspeedKmph: String,
    @SerialName("weatherDesc") val weatherDesc: List<WttrText> = emptyList()
)

@Serializable
internal data class WttrText(
    val value: String
)

@Serializable
internal data class MetNoResponse(
    val properties: MetNoProperties
)

@Serializable
internal data class MetNoProperties(
    val timeseries: List<MetNoTimeseries> = emptyList()
)

@Serializable
internal data class MetNoTimeseries(
    val time: String,
    val data: MetNoData
)

@Serializable
internal data class MetNoData(
    val instant: MetNoInstant,
    @SerialName("next_1_hours") val next1h: MetNoNextHours? = null
)

@Serializable
internal data class MetNoInstant(
    val details: MetNoDetails
)

@Serializable
internal data class MetNoDetails(
    @SerialName("air_temperature") val airTemperature: Double,
    @SerialName("relative_humidity") val relativeHumidity: Double,
    @SerialName("wind_speed") val windSpeed: Double
)

@Serializable
internal data class MetNoNextHours(
    val summary: MetNoSummary? = null
)

@Serializable
internal data class MetNoSummary(
    @SerialName("symbol_code") val symbolCode: String
)

// 7Timer! models

@Serializable
internal data class Timer7Response(
    val product: String = "",
    val init: String = "",
    val dataseries: List<Timer7DataPoint> = emptyList()
)

@Serializable
internal data class Timer7DataPoint(
    val timepoint: Int = 0,
    val cloudcover: Int = 0,
    val temp2m: Int = 0,
    val rh2m: Int = 0,
    @SerialName("prec_type") val precType: String = "",
    val wind10m: Timer7Wind = Timer7Wind()
)

@Serializable
internal data class Timer7Wind(
    val direction: String = "",
    val speed: Int = 0
)
