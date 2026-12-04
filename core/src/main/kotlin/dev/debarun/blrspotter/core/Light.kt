package dev.debarun.blrspotter.core

import java.time.Duration
import java.time.Instant
import kotlin.math.abs

/** Cloud amount in the aviation sense: FEW 1-2 oktas, SCT 3-4, BKN 5-7, OVC 8. */
enum class Cover(val label: String) {
    CLEAR("clear sky"), FEW("few clouds"), SCATTERED("scattered cloud"), BROKEN("broken cloud"), OVERCAST("overcast");

    companion object {
        fun fromPct(pct: Double): Cover = when {
            pct < 12 -> CLEAR
            pct < 37 -> FEW
            pct < 62 -> SCATTERED
            pct < 87 -> BROKEN
            else -> OVERCAST
        }
    }
}

/** What the sky is doing, from one source: [source] is "airport report", "airport forecast" or "forecast". */
data class Sky(val cover: Cover, val lowBaseFt: Int?, val weather: String?, val visKm: Double?, val source: String)

enum class LightKind { NIGHT, BLUE, STORM, RAIN, FOG, GOLDEN, GOLDEN_PATCHY, NO_GOLDEN, HARSH, BRIGHT, SOFT, DRAMATIC }

data class LightCall(val kind: LightKind, val title: String, val detail: String) {
    /** True when the golden light is really there (the cloud lets it through). */
    val golden: Boolean get() = kind == LightKind.GOLDEN || kind == LightKind.GOLDEN_PATCHY
}

/**
 * The light as the weather makes it. Golden hour is only one of the things worth shooting in: cloud, rain and
 * midday sun each give their own kind of picture, and cloud can take golden hour away.
 */
object Light {
    private const val NIGHT_BELOW = -8.0
    private const val GOLDEN_BOTTOM = -4.0
    private const val HARSH_ABOVE = 50.0

    private fun tokens(sky: Sky?): List<String> = sky?.weather?.split(' ')?.filter { it.isNotBlank() }.orEmpty()

    private fun storm(sky: Sky?) = tokens(sky).any { "TS" in it }
    private fun rain(sky: Sky?) = tokens(sky).any { "VC" !in it && ("RA" in it || "DZ" in it || "SH" in it) }
    private fun fog(sky: Sky?) = tokens(sky).any { "FG" in it && listOf("BC", "MI", "PR", "VC").none { p -> p in it } }
    private fun hazy(sky: Sky?) = tokens(sky).any { "BR" in it || "HZ" in it || "FU" in it || "DU" in it } || (sky?.visKm?.let { it < 5.0 } ?: false)

    /** One plain word for the notable weather, or null. */
    fun weatherWord(sky: Sky?): String? = when {
        storm(sky) -> "thunderstorms"
        fog(sky) -> "fog"
        rain(sky) -> "rain"
        tokens(sky).any { "BR" in it } -> "mist"
        tokens(sky).any { "HZ" in it || "FU" in it || "DU" in it } -> "haze"
        else -> null
    }

    /** The light right now, from the sun's [elevation] in degrees and the [sky]. A null sky means no weather data. */
    fun now(elevation: Double, goldenTop: Double, sky: Sky?): LightCall {
        if (elevation < NIGHT_BELOW) return LightCall(LightKind.NIGHT, "Night", "Only aircraft and runway lights. Raise the ISO or use a tripod.")
        if (elevation < GOLDEN_BOTTOM) return LightCall(LightKind.BLUE, "Blue hour", "Deep blue sky with lit aircraft. The window is short.")
        when {
            storm(sky) -> return LightCall(LightKind.STORM, "Thunderstorm", "Dramatic sky, but lightning is a real risk in the open. Shoot from a car or under cover.")
            fog(sky) -> return LightCall(LightKind.FOG, "Fog", "Aircraft show up late and flat. Get close, because distant ones vanish.")
            rain(sky) -> return LightCall(LightKind.RAIN, "Rain", "A wet runway, spray and reflections make strong pictures. Keep the lens dry.")
        }
        val haze = if (hazy(sky)) " Haze softens distant aircraft." else ""
        val cover = sky?.cover
        if (elevation <= goldenTop) {
            return when (cover) {
                Cover.OVERCAST -> LightCall(LightKind.NO_GOLDEN, "Overcast: no golden light", "Cloud hides the low sun. Expect soft, even light instead.$haze")
                Cover.BROKEN -> LightCall(LightKind.GOLDEN_PATCHY, "Golden hour, broken cloud", "The light comes and goes through gaps. Watch the horizon.$haze")
                Cover.CLEAR -> LightCall(LightKind.GOLDEN, "Golden hour is on", "Clean, warm, low light with little colour in the sky.$haze")
                Cover.FEW, Cover.SCATTERED -> LightCall(LightKind.GOLDEN, "Golden hour is on", "Warm, low light with a good chance of colour in the sky.$haze")
                null -> LightCall(LightKind.GOLDEN, "Golden hour is on", "Warm, low light.")
            }
        }
        return when {
            cover == Cover.OVERCAST -> LightCall(LightKind.SOFT, "Overcast, soft light", "Even light with no harsh shadows. Good for detail; the sky will be plain.$haze")
            cover == Cover.BROKEN -> LightCall(LightKind.DRAMATIC, "Cloudy, dramatic sky", "The sun breaks through gaps. Good depth in the sky, and the light changes fast.$haze")
            elevation > HARSH_ABOVE -> LightCall(LightKind.HARSH, "Harsh midday sun", "Hard overhead light. Keep the sun behind you; the underside of the aircraft will be dark.$haze")
            else -> LightCall(LightKind.BRIGHT, "Bright daylight", "Clean, contrasty light. Best with the sun behind or beside you.$haze")
        }
    }

    /** What the sky means for a golden-hour window, in a short phrase. */
    fun goldenVerdict(sky: Sky): String {
        val base = when (sky.cover) {
            Cover.CLEAR -> "clean light, little colour in the sky"
            Cover.FEW -> "good chance of colour"
            Cover.SCATTERED -> "good chance of colour, some shade"
            Cover.BROKEN -> "light may be patchy"
            Cover.OVERCAST -> "little or no golden light"
        }
        return weatherWord(sky)?.let { "$base; $it" } ?: base
    }

    /** "Airport forecast: broken cloud, light may be patchy". */
    fun windowLine(sky: Sky): String = "${sky.source.replaceFirstChar { it.uppercase() }}: ${sky.cover.label}, ${goldenVerdict(sky)}"

    /** The sky now, as plain facts: "Airport report: scattered cloud at 1,000 ft, mist, visibility 3 km". */
    fun describe(sky: Sky): String {
        val parts = ArrayList<String>()
        parts.add(sky.cover.label + (if (sky.cover != Cover.CLEAR) sky.lowBaseFt?.let { " at ${"%,d".format(it)} ft" } ?: "" else ""))
        weatherWord(sky)?.let(parts::add)
        sky.visKm?.takeIf { it < 10.0 }?.let { parts.add("visibility ${"%.0f".format(it)} km") }
        return "${sky.source.replaceFirstChar { it.uppercase() }}: ${parts.joinToString(", ")}"
    }

    /**
     * The best sky information for the moment [at]: the airport report when [at] is about now and the report is
     * recent, else the airport forecast (TAF) when it covers [at], else the general forecast.
     */
    fun skyFor(at: Instant, now: Instant, metar: Metar?, taf: Taf?, forecast: List<HourlyWx>?): Sky? {
        if (metar != null && abs(Duration.between(now, at).toMinutes()) <= 60) {
            val obs = metar.time
            if (obs == null || Duration.between(obs, now).toHours() < 3) Weather.skyFromMetar(metar)?.let { return it }
        }
        taf?.skyAt(at)?.let { return it }
        return forecast?.let { Weather.nearest(it, at) }
            ?.takeIf { abs(Duration.between(it.time, at).toHours()) <= 2 }
            ?.let { Weather.skyFromForecast(it) }
    }
}
