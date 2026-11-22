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
)

data class HourlyWx(
    val time: Instant,
    val windKt: Double,
    val windDir: Double,
    val cloudPct: Double?,
    val cloudLowPct: Double?,
)

object Weather {
    const val METAR_URL = "https://aviationweather.gov/api/data/metar?ids=VOBL&format=json"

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
        )
    }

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
