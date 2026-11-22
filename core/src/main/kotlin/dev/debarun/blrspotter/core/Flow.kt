package dev.debarun.blrspotter.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class Confidence { LOW, MEDIUM, HIGH }

data class FlowCall(
    val flow: Flow?,
    val confidence: Confidence,
    val headwindKt: Double,
    val crosswindKt: Double,
)

enum class FlowSource(val label: String) {
    MANUAL("Manual"), TRAFFIC("Live traffic"), METAR("Airport weather report"),
    FORECAST("Wind forecast"), DEFAULT("Default")
}

data class FlowDecision(val flow: Flow, val confidence: Confidence, val source: FlowSource, val note: String)

/** Runways are used into the wind. Light or variable wind leaves the choice to ATC, so we say so. */
object FlowPredictor {
    private val runwayHeading get() = Blr.north.heading09

    fun fromWind(dirFromDeg: Double?, speedKt: Double, calmKt: Double = 4.0): FlowCall {
        if (dirFromDeg == null || speedKt < calmKt) {
            return FlowCall(null, Confidence.LOW, 0.0, 0.0)
        }
        val rel = Geo.rad(dirFromDeg - runwayHeading)
        val head = speedKt * cos(rel)
        val cross = speedKt * sin(rel)
        val flow = if (head >= 0) Flow.EAST else Flow.WEST
        val conf = when {
            abs(head) >= 6 -> Confidence.HIGH
            abs(head) >= 3 -> Confidence.MEDIUM
            else -> Confidence.LOW
        }
        return FlowCall(flow, conf, if (flow == Flow.EAST) head else -head, abs(cross))
    }

    /** Flow right now: manual > observed traffic > airport weather report > default. */
    fun now(manual: Flow?, observed: FlowEstimate?, metar: FlowCall?, metarText: String?): FlowDecision {
        if (manual != null) return FlowDecision(manual, Confidence.HIGH, FlowSource.MANUAL, "Set by you")
        if (observed != null) {
            return FlowDecision(
                observed.flow, observed.confidence, FlowSource.TRAFFIC,
                "${observed.count} aircraft on the ${observed.flow.runwayNumber} paths just now",
            )
        }
        if (metar?.flow != null) {
            return FlowDecision(metar.flow, metar.confidence, FlowSource.METAR, metarText ?: "Wind favours runway ${metar.flow.runwayNumber}")
        }
        return FlowDecision(Flow.EAST, Confidence.LOW, FlowSource.DEFAULT, "Wind too light to call; choose a flow manually")
    }

    fun forecast(manual: Flow?, call: FlowCall?, text: String?): FlowDecision {
        if (manual != null) return FlowDecision(manual, Confidence.HIGH, FlowSource.MANUAL, "Set by you")
        if (call?.flow != null) {
            return FlowDecision(call.flow, call.confidence, FlowSource.FORECAST, text ?: "Forecast wind favours runway ${call.flow.runwayNumber}")
        }
        return FlowDecision(Flow.EAST, Confidence.LOW, FlowSource.DEFAULT, "Forecast wind too light to call; choose a flow manually")
    }
}
