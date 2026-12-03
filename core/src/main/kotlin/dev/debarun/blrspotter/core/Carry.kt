package dev.debarun.blrspotter.core

/**
 * Community ADS-B feeds sometimes drop aircraft from one response and have them back in the next, or return a
 * short list from a busy source. Replacing the map with each response makes planes blink out.
 * This keeps an aircraft that was on the map a moment ago until it has gone unreported for [maxAgeSec].
 */
object Carry {
    const val MAX_AGE_SEC = 60.0

    /**
     * @param prev the aircraft shown before this refresh
     * @param prevAgeSec how long ago [prev] was fetched
     * @param fresh the new response
     * @param box the area this response covers; aircraft outside it are not carried, they simply left the view
     */
    fun merge(prev: List<Aircraft>, prevAgeSec: Double, fresh: List<Aircraft>, box: GeoBox, maxAgeSec: Double = MAX_AGE_SEC): List<Aircraft> {
        if (prev.isEmpty()) return fresh
        val have = fresh.mapTo(HashSet()) { it.hex }
        val kept = prev.mapNotNull { a ->
            val p = a.pos ?: return@mapNotNull null
            if (a.hex in have) return@mapNotNull null
            val seen = (a.seenPosSec ?: 0.0) + prevAgeSec.coerceAtLeast(0.0)
            if (seen > maxAgeSec) return@mapNotNull null
            if (p.lat < box.south || p.lat > box.north || p.lon < box.west || p.lon > box.east) return@mapNotNull null
            // keep the original position; the map extrapolates from it using this age
            a.copy(seenPosSec = seen)
        }
        return fresh + kept
    }
}
