package io.github.saimw163maker.weathermcp.weather

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WeatherCodesTest {

    @Test
    fun `code 0 returns clear sky in English`() {
        assertEquals("Clear sky", weatherCodeDescription(0))
    }

    @Test
    fun `code 0 returns clear sky in Russian`() {
        assertEquals("Ясное небо", weatherCodeDescription(0, "ru"))
    }

    @Test
    fun `code 1 returns mainly clear`() {
        assertEquals("Mainly clear", weatherCodeDescription(1))
    }

    @Test
    fun `code 3 returns overcast`() {
        assertEquals("Overcast", weatherCodeDescription(3))
    }

    @Test
    fun `code 45 returns foggy`() {
        assertEquals("Foggy", weatherCodeDescription(45))
    }

    @Test
    fun `code 95 returns thunderstorm`() {
        assertEquals("Thunderstorm", weatherCodeDescription(95))
    }

    @Test
    fun `code 99 returns thunderstorm with heavy hail`() {
        assertEquals("Thunderstorm with heavy hail", weatherCodeDescription(99))
    }

    @Test
    fun `unknown code returns Unknown in English`() {
        assertEquals("Unknown", weatherCodeDescription(100))
    }

    @Test
    fun `unknown code returns Neizvestno in Russian`() {
        assertEquals("Неизвестно", weatherCodeDescription(100, "ru"))
    }

    @Test
    fun `null language defaults to English`() {
        assertEquals("Clear sky", weatherCodeDescription(0, null))
    }

    @Test
    fun `all known codes return non-empty description`() {
        val knownCodes = listOf(0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67,
            71, 73, 75, 77, 80, 81, 82, 85, 86, 95, 96, 99)
        for (code in knownCodes) {
            val desc = weatherCodeDescription(code)
            assert(desc.isNotEmpty()) { "Description for code $code should not be empty" }
            assert(desc != "Unknown") { "Code $code should have known description" }
        }
    }

    @Test
    fun `language other than ru returns English`() {
        assertEquals("Overcast", weatherCodeDescription(3, "fr"))
        assertEquals("Overcast", weatherCodeDescription(3, "de"))
        assertEquals("Overcast", weatherCodeDescription(3, "es"))
    }
}
