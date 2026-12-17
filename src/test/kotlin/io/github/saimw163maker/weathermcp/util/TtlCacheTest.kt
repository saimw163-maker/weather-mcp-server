package io.github.saimw163maker.weathermcp.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TtlCacheTest {

    @Test
    fun `set and get returns value`() {
        val cache = TtlCache<String, String>(60_000L)
        cache.set("key1", "value1")
        assertEquals("value1", cache.get("key1"))
    }

    @Test
    fun `get returns null for missing key`() {
        val cache = TtlCache<String, String>(60_000L)
        assertNull(cache.get("missing"))
    }

    @Test
    fun `get returns null after expiry`() {
        val cache = TtlCache<String, String>(10L)
        cache.set("key", "value")
        Thread.sleep(30L)
        assertNull(cache.get("key"))
    }

    @Test
    fun `get returns value before expiry`() {
        val cache = TtlCache<String, String>(60_000L)
        cache.set("key", "value")
        assertEquals("value", cache.get("key"))
    }

    @Test
    fun `concurrent access does not throw`() = runBlocking {
        val cache = TtlCache<Int, String>(60_000L)
        withContext(Dispatchers.Default) {
            val jobs = List(10) { index ->
                launch {
                    repeat(100) { i ->
                        cache.set(index * 1000 + i, "value$i")
                        cache.get(index * 1000 + i)
                    }
                }
            }
            jobs.forEach { it.join() }
        }
        assertNotNull(cache.get(0))
    }

    @Test
    fun `set overwrites existing key`() {
        val cache = TtlCache<String, String>(60_000L)
        cache.set("key", "old")
        cache.set("key", "new")
        assertEquals("new", cache.get("key"))
    }

    @Test
    fun `stale entry is removed on get`() {
        val cache = TtlCache<String, String>(10L)
        cache.set("key", "value")
        Thread.sleep(30L)
        assertNull(cache.get("key"))
        cache.set("key", "fresh")
        assertEquals("fresh", cache.get("key"))
    }
}
