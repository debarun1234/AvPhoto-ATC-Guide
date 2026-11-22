package dev.debarun.blrspotter.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

data class SavedSpot(
    val id: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val note: String,
    val createdMs: Long,
    /** On-site check of the view over the airport wall: "" not checked, "ok" confirmed, "blocked" blocked. */
    val view: String = "",
)

private val Context.savedStore by preferencesDataStore(name = "saved_spots")

class SavedStore(private val ctx: Context) {
    private val key = stringPreferencesKey("spots")

    val flow: Flow<List<SavedSpot>> = ctx.savedStore.data.map { decode(it[key]) }

    private fun decode(s: String?): List<SavedSpot> {
        if (s.isNullOrBlank()) return emptyList()
        return runCatching {
            (Json.parseToJsonElement(s) as JsonArray).mapNotNull { el ->
                val o = el.jsonObject
                SavedSpot(
                    id = o["id"]?.jsonPrimitive?.content ?: return@mapNotNull null,
                    name = o["name"]?.jsonPrimitive?.content ?: "Spot",
                    lat = o["lat"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null,
                    lon = o["lon"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null,
                    note = o["note"]?.jsonPrimitive?.content ?: "",
                    createdMs = o["created"]?.jsonPrimitive?.longOrNull ?: 0L,
                    view = o["view"]?.jsonPrimitive?.content ?: "",
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encode(l: List<SavedSpot>): String = JsonArray(
        l.map {
            JsonObject(
                mapOf(
                    "id" to JsonPrimitive(it.id), "name" to JsonPrimitive(it.name),
                    "lat" to JsonPrimitive(it.lat), "lon" to JsonPrimitive(it.lon),
                    "note" to JsonPrimitive(it.note), "created" to JsonPrimitive(it.createdMs),
                    "view" to JsonPrimitive(it.view),
                ),
            )
        },
    ).toString()

    suspend fun mutate(block: (List<SavedSpot>) -> List<SavedSpot>) {
        ctx.savedStore.edit { p -> p[key] = encode(block(decode(p[key]))) }
    }
}
