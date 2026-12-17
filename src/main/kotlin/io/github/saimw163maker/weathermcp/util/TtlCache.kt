package io.github.saimw163maker.weathermcp.util

import java.util.concurrent.ConcurrentHashMap

internal class TtlCache<K, V>(
    private val ttlMillis: Long
) {
    private data class Entry<V>(
        val value: V,
        val createdAt: Long = System.currentTimeMillis()
    )

    private val map = ConcurrentHashMap<K, Entry<V>>()

    fun get(key: K): V? = when (val entry = map[key]) {
        null -> null
        else -> if (isExpired(entry)) {
            map.remove(key)
            null
        } else {
            entry.value
        }
    }

    private fun isExpired(entry: Entry<V>): Boolean =
        System.currentTimeMillis() - entry.createdAt > ttlMillis

    fun set(key: K, value: V) {
        map[key] = Entry(value)
    }
}
