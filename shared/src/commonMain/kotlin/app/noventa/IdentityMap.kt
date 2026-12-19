package app.noventa

/** A map that tells keys apart by being the same object, not by being equal; for a few entries. */
class IdentityMap<K : Any, V : Any> {
    private val keys = ArrayList<K>()
    private val values = ArrayList<V>()

    operator fun set(key: K, value: V) {
        val at = keys.indexOfFirst { it === key }
        if (at >= 0) values[at] = value else { keys.add(key); values.add(value) }
    }

    fun getOrPut(key: K, make: () -> V): V {
        val at = keys.indexOfFirst { it === key }
        if (at >= 0) return values[at]
        return make().also { set(key, it) }
    }
}
