package dev.debarun.blrspotter.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.time.Instant
import java.time.LocalDateTime
import kotlin.math.abs

data class Metar(
    val raw: String,
    val time: Instant?,
    val windDir: Int?,
    val windKt: Int,
    val gustKt: Int?,
    val visKm: Double?,
    val tempC: Double?,
    val cover: String?,
    val wx: String? = null,
    val clouds: List<CloudLayer> = emptyList(),
)

data class CloudLayer(val cover: String, val baseFt: Int?)

/** One forecast period of a TAF. [chance] marks TEMPO and PROB groups, which are possibilities, not the base forecast. */
data class TafPeriod(
    val from: Instant, val to: Instant, val chance: Boolean,
    val wx: String?, val visKm: Double?, val clouds: List<CloudLayer>,
)

/** The airport forecast (TAF): valid for [validFrom] to [validTo], in periods. */
data class Taf(val validFrom: Instant, val validTo: Instant, val periods: List<TafPeriod>) {
    /** The sky the base forecast gives for [at], or null when the TAF does not cover it. */
    fun skyAt(at: Instant): Sky? {
        if (at.isBefore(validFrom) || !at.isBefore(validTo)) return null
        val p = periods.filter { !it.chance && !at.isBefore(it.from) && at.isBefore(it.to) }.maxByOrNull { it.from } ?: return null
        val cover = Weather.worst(p.clouds) ?: Cover.CLEAR
        return Sky(cover, Weather.lowBase(p.clouds), p.wx, p.visKm, "airport forecast")
    }
}

data class HourlyWx(
    val time: Instant,
    val windKt: Double,
    val windDir: Double,
    val cloudPct: Double?,
    val cloudLowPct: Double?,
)

object Weather {
    const val METAR_URL = "https://aviationweather.gov/api/data/metar?ids=VOBL&format=json"
    const val TAF_URL = "https://aviationweather.gov/api/data/taf?ids=VOBL&format=json"

    fun forecastUrl(): String =
        "https://api.open-meteo.com/v1/forecast?latitude=${Blr.arp.lat}&longitude=${Blr.arp.lon}" +
            "&hourly=wind_speed_10m,wind_direction_10m,cloud_cover,cloud_cover_low&wind_speed_unit=kn" +
            "&timezone=Asia%2FKolkata&forecast_days=7"

    private fun JsonElement?.d(): Double? = (this as? JsonPrimitive)?.doubleOrNull
    private fun JsonElement?.s(): String? = (this as? JsonPrimitive)?.contentOrNull

    fun parseMetar(body: String): Metar? {
        val o = (Json.parseToJsonElement(body) as? JsonArray)?.firstOrNull() as? JsonObject ?: return null
        val raw = o["rawOb"].s() ?: return null
        // wdir is a number, or "VRB"; visib can be "6+" so keep digits only
        val vis = o["visib"].s()?.filter { it.isDigit() || it == '.' }?.toDoubleOrNull()
        return Metar(
            raw = raw,
            time = o["reportTime"].s()?.let { runCatching { Instant.parse(it) }.getOrNull() },
            windDir = o["wdir"].d()?.toInt(),
            windKt = o["wspd"].d()?.toInt() ?: 0,
            gustKt = o["wgst"].d()?.toInt(),
            visKm = vis,
            tempC = o["temp"].d(),
            cover = o["cover"].s(),
            wx = o["wxString"].s(),
            clouds = layers(o["clouds"]),
        )
    }

    private fun layers(e: JsonElement?): List<CloudLayer> = (e as? JsonArray).orEmpty().mapNotNull {
        val o = it as? JsonObject ?: return@mapNotNull null
        CloudLayer(o["cover"].s() ?: return@mapNotNull null, o["base"].d()?.toInt())
    }

    private fun epoch(e: JsonElement?): Instant? = e.d()?.toLong()?.let { Instant.ofEpochSecond(it) }

    fun parseTaf(body: String): Taf? {
        val root = Json.parseToJsonElement(body)
        val o = ((root as? JsonArray)?.firstOrNull() ?: root) as? JsonObject ?: return null
        val from = epoch(o["validTimeFrom"]) ?: return null
        val to = epoch(o["validTimeTo"]) ?: return null
        val periods = (o["fcsts"] as? JsonArray).orEmpty().mapNotNull { e ->
            val p = e as? JsonObject ?: return@mapNotNull null
            val f = epoch(p["timeFrom"]) ?: return@mapNotNull null
            val t = epoch(p["timeTo"]) ?: return@mapNotNull null
            val change = p["fcstChange"].s()
            TafPeriod(
                f, t, chance = change == "TEMPO" || change == "PROB" || p["probability"].d() != null,
                wx = p["wxString"].s(),
                visKm = p["visib"].s()?.filter { it.isDigit() || it == '.' }?.toDoubleOrNull(),
                clouds = layers(p["clouds"]),
            )
        }
        return Taf(from, to, periods)
    }

    internal fun coverOf(code: String?): Cover? = when (code?.uppercase()) {
        "FEW" -> Cover.FEW
        "SCT" -> Cover.SCATTERED
        "BKN" -> Cover.BROKEN
        "OVC", "VV" -> Cover.OVERCAST
        "CLR", "SKC", "NSC", "NCD", "CAVOK" -> Cover.CLEAR
        else -> null
    }

    internal fun worst(layers: List<CloudLayer>): Cover? = layers.mapNotNull { coverOf(it.cover) }.maxOrNull()

    /** Height of the lowest layer that is more than a trace of cloud, in feet. */
    internal fun lowBase(layers: List<CloudLayer>): Int? = layers.filter { coverOf(it.cover) != Cover.CLEAR }.mapNotNull { it.baseFt }.minOrNull()

    fun skyFromMetar(m: Metar): Sky? {
        val cover = worst(m.clouds) ?: coverOf(m.cover)
            ?: if (Regex("\\b(CAVOK|NSC|SKC|CLR|NCD)\\b").containsMatchIn(m.raw)) Cover.CLEAR else return null
        return Sky(cover, lowBase(m.clouds), m.wx, m.visKm, "airport report")
    }

    fun skyFromForecast(h: HourlyWx): Sky? = h.cloudPct?.let { Sky(Cover.fromPct(it), null, null, null, "forecast") }

    fun parseForecast(body: String): List<HourlyWx> {
        val h = Json.parseToJsonElement(body).jsonObject["hourly"] as? JsonObject ?: return emptyList()
        val t = h["time"]?.jsonArray ?: return emptyList()
        val ws = h["wind_speed_10m"]?.jsonArray
        val wd = h["wind_direction_10m"]?.jsonArray
        val cc = h["cloud_cover"]?.jsonArray
        val cl = h["cloud_cover_low"]?.jsonArray
        if (ws == null || wd == null) return emptyList()
        val out = ArrayList<HourlyWx>(t.size)
        for (i in t.indices) {
            val time = t[i].s()?.let {
                runCatching { LocalDateTime.parse(it).atZone(Blr.zone).toInstant() }.getOrNull()
            } ?: continue
            val speed = ws.getOrNull(i).d() ?: continue
            val dir = wd.getOrNull(i).d() ?: continue
            out.add(HourlyWx(time, speed, dir, cc?.getOrNull(i).d(), cl?.getOrNull(i).d()))
        }
        return out
    }

    fun nearest(list: List<HourlyWx>, at: Instant): HourlyWx? =
        list.minByOrNull { abs(it.time.epochSecond - at.epochSecond) }

    fun skyOutlook(cloudPct: Double?): String = when {
        cloudPct == null -> "No cloud data"
        cloudPct < 15 -> "Clear: clean light, little colour in the sky"
        cloudPct < 45 -> "Few clouds: good chance of colour"
        cloudPct < 75 -> "Broken cloud: variable, can be dramatic"
        else -> "Overcast: flat light"
    }
}
