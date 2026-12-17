package io.github.saimw163maker.weathermcp.weather

internal fun weatherCodeDescription(code: Int, language: String? = null): String {
    val pair = CODES[code] ?: ("Unknown" to "Неизвестно")
    return if (language == "ru") pair.second else pair.first
}

private val CODES = mapOf(
    0 to ("Clear sky" to "Ясное небо"),
    1 to ("Mainly clear" to "Преимущественно ясно"),
    2 to ("Partly cloudy" to "Переменная облачность"),
    3 to ("Overcast" to "Пасмурно"),
    45 to ("Foggy" to "Туман"),
    48 to ("Depositing rime fog" to "Изморозь"),
    51 to ("Light drizzle" to "Лёгкая морось"),
    53 to ("Moderate drizzle" to "Умеренная морось"),
    55 to ("Dense drizzle" to "Сильная морось"),
    56 to ("Light freezing drizzle" to "Лёгкая ледяная морось"),
    57 to ("Dense freezing drizzle" to "Сильная ледяная морось"),
    61 to ("Slight rain" to "Небольшой дождь"),
    63 to ("Moderate rain" to "Умеренный дождь"),
    65 to ("Heavy rain" to "Сильный дождь"),
    66 to ("Light freezing rain" to "Небольшой ледяной дождь"),
    67 to ("Heavy freezing rain" to "Сильный ледяной дождь"),
    71 to ("Slight snow" to "Небольшой снег"),
    73 to ("Moderate snow" to "Умеренный снег"),
    75 to ("Heavy snow" to "Сильный снег"),
    77 to ("Snow grains" to "Снежные зёрна"),
    80 to ("Slight rain showers" to "Небольшие ливни"),
    81 to ("Moderate rain showers" to "Умеренные ливни"),
    82 to ("Violent rain showers" to "Сильные ливни"),
    85 to ("Slight snow showers" to "Небольшие снегопады"),
    86 to ("Heavy snow showers" to "Сильные снегопады"),
    95 to ("Thunderstorm" to "Гроза"),
    96 to ("Thunderstorm with slight hail" to "Гроза с небольшим градом"),
    99 to ("Thunderstorm with heavy hail" to "Гроза с сильным градом"),
)
