package dev.debarun.blrspotter.data

import dev.debarun.blrspotter.core.Blr
import dev.debarun.blrspotter.core.Geo
import dev.debarun.blrspotter.core.Osm
import dev.debarun.blrspotter.core.OsmSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.cos
import kotlin.math.floor

/**
 * Public road data from OpenStreetMap (Overpass API), kept on disk in 0.05 degree tiles so that a bigger
 * search radius only downloads what is missing. Public Overpass servers are busy, so every tile is tried
 * across several mirrors with a short back-off.
 */
class OsmStore(private val dir: File) {
    data class Tile(val i: Int, val j: Int) {
        val south get() = i * STEP
        val west get() = j * STEP
        val north get() = south + STEP
        val east get() = west + STEP
        val file get() = "t_${i}_$j.json"
    }

    data class Progress(val done: Int, val total: Int, val failed: Int)

    private val endpoints = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.private.coffee/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
    )

    init { dir.mkdirs() }

    fun tilesFor(radiusKm: Int): List<Tile> {
        val dLat = radiusKm / 111.32
        val dLon = radiusKm / (111.32 * cos(Geo.rad(Blr.arp.lat)))
        val out = ArrayList<Tile>()
        for (i in floor((Blr.arp.lat - dLat) / STEP).toInt()..floor((Blr.arp.lat + dLat) / STEP).toInt()) {
            for (j in floor((Blr.arp.lon - dLon) / STEP).toInt()..floor((Blr.arp.lon + dLon) / STEP).toInt()) {
                val t = Tile(i, j)
                // nearest point of the tile to the airport; skip corners outside the circle
                val ny = (Blr.arp.lat.coerceIn(t.south, t.north) - Blr.arp.lat) * 111_320.0
                val nx = (Blr.arp.lon.coerceIn(t.west, t.east) - Blr.arp.lon) * 111_320.0 * cos(Geo.rad(Blr.arp.lat))
                if (kotlin.math.hypot(nx, ny) <= radiusKm * 1000.0) out.add(t)
            }
        }
        return out
    }

    private fun fileOf(name: String) = File(dir, name)

    fun hasAirfield() = fileOf("airfield.json").exists()

    /** Tiles already on disk vs tiles needed for [radiusKm]. */
    fun coverage(radiusKm: Int): Pair<Int, Int> {
        val t = tilesFor(radiusKm)
        return t.count { fileOf(it.file).exists() } to t.size
    }

    fun lastUpdatedMs(): Long? = dir.listFiles()?.maxOfOrNull { it.lastModified() }?.takeIf { it > 0 }

    private suspend fun fetch(query: String): String {
        var last: Exception? = null
        for (attempt in 0 until 2) {
            for (ep in endpoints) {
                try {
                    val body = Net.postForm(ep, "data", query)
                    if (body.trimStart().startsWith("{")) return body
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    last = e
                }
                delay(800)
            }
            delay(2_500)
        }
        throw last ?: java.io.IOException("No Overpass server answered")
    }

    /** Downloads whatever is missing. Returns the final progress; partial results are kept. */
    suspend fun download(radiusKm: Int, force: Boolean = false, onProgress: (Progress) -> Unit): Progress {
        val tiles = tilesFor(radiusKm)
        val needAirfield = force || !hasAirfield()
        val todo = tiles.filter { force || !fileOf(it.file).exists() }
        val total = todo.size + if (needAirfield) 1 else 0
        var done = 0
        var failed = 0
        onProgress(Progress(0, total, 0))
        if (needAirfield) {
            try {
                write("airfield.json", fetch(Osm.airfieldQuery()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failed++
            }
            done++
            onProgress(Progress(done, total, failed))
        }
        for (t in todo) {
            try {
                write(t.file, fetch(Osm.tileQuery(t.south, t.west, t.north, t.east)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failed++
            }
            done++
            onProgress(Progress(done, total, failed))
        }
        return Progress(done, total, failed)
    }

    private suspend fun write(name: String, body: String) = withContext(Dispatchers.IO) {
        val tmp = File(dir, "$name.part")
        tmp.writeText(body)
        tmp.renameTo(fileOf(name))
    }

    /** Merged snapshot of everything on disk for this radius, or null when nothing usable is stored. */
    suspend fun snapshot(radiusKm: Int): OsmSnapshot? = withContext(Dispatchers.Default) {
        val parts = ArrayList<String>()
        if (hasAirfield()) parts.add(fileOf("airfield.json").readText())
        for (t in tilesFor(radiusKm)) {
            val f = fileOf(t.file)
            if (f.exists()) parts.add(f.readText())
        }
        if (parts.none { it.contains("\"highway\"") }) return@withContext null
        runCatching { Osm.parse(*parts.toTypedArray()) }.getOrNull()
    }

    fun clear() {
        dir.listFiles()?.forEach { it.delete() }
    }

    companion object {
        const val STEP = 0.05
    }
}
