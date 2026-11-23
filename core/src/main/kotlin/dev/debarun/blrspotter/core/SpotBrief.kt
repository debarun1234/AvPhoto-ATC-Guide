package dev.debarun.blrspotter.core

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Plain-language directions for one standing position: where it is, which way to face, what will pass
 * through the frame, how the light falls and how big the aircraft will be.
 */
data class SpotBrief(
    /** Road name, or the nearest named road / village when the road has none. */
    val title: String,
    /** "13.18579°N, 77.69410°E". Paste into any map app. */
    val coords: String,
    /** Where this is relative to the runway, e.g. "640 m south of RWY 09R, 700 m before its threshold". */
    val where: String,
    /** Which way to face and which way the aircraft move across the view. */
    val look: String,
    val light: String,
    /** How big the aircraft will be at the chosen lens, and which lens gives a half-frame aircraft. */
    val frame: String,
    /** Wall / viewing-conditions line. */
    val view: String,
    /** Kind of place: public road, open ground, flyover. */
    val access: String,
) {
    companion object {
        private fun metric(m: Double) = if (m < 1000) "${(m / 10).roundToInt() * 10} m" else "%.1f km".format(m / 1000)

        fun of(
            s: ScoredSpot,
            req: ShotRequest,
            snap: OsmSnapshot?,
            wallM: Double = 0.0,
            dist: (Double) -> String = ::metric,
        ): SpotBrief {
            val rwy = Blr.runway(s.side)
            val hdg = rwy.headingOf(req.flow)
            val near = snap?.nearestPlace(s.pos)
            // most lanes in this area are unnamed in OpenStreetMap, so fall back to what is nearby
            val road = snap?.nearestNamedRoad(s.pos, 300.0)
            val place = near?.first?.name
            val title = when {
                s.roadName != null -> s.roadName
                road != null && road.second <= 150.0 -> "Lane next to ${road.first.label}"
                place != null -> "Lane near $place"
                road != null -> "Lane near ${road.first.label}"
                else -> "Unnamed road"
            }
            val roadNote = if (s.roadName != null && place != null) " (near $place)" else ""

            // position relative to the runway axis, in the flow direction
            val thr = Blr.local.toXy(rwy.nearEnd(req.flow).threshold)
            val p = Blr.local.toXy(s.pos)
            val ux = kotlin.math.sin(Geo.rad(hdg))
            val uy = kotlin.math.cos(Geo.rad(hdg))
            val dx = p.x - thr.x
            val dy = p.y - thr.y
            val along = dx * ux + dy * uy                       // + = down the runway
            val cross = dx * uy - dy * ux                       // + = right of the direction of flight
            val sideBearing = if (cross >= 0) hdg + 90.0 else hdg - 90.0
            val sideName = if (kotlin.math.cos(Geo.rad(sideBearing)) > 0) "north" else "south"   // runways run east-west
            val alongText = when {
                along < -50 -> "${dist(-along)} before the ${rwy.identOf(req.flow)} threshold"
                along > rwy.lengthM + 50 -> "${dist(along - rwy.lengthM)} past the far end"
                else -> "${dist(along.coerceAtLeast(0.0))} along the runway"
            }
            val where = "${dist(abs(cross))} $sideName of RWY ${s.runwayIdent}, $alongText$roadNote"

            // which way to face, and how the aircraft cross the frame
            val rel = Geo.signedDiff(hdg, s.lookBearing)
            val motion = when {
                abs(rel) > 155 -> "coming straight towards you"
                abs(rel) < 25 -> "moving away from you"
                rel > 0 -> "crossing left to right"
                else -> "crossing right to left"
            }
            val subject = when (req.shot) {
                Shot.HEAD_ON_APPROACH -> "Arrivals on final"
                Shot.LOW_FINAL -> "Arrivals on short final"
                Shot.TOUCHDOWN -> "Arrivals at touchdown"
                Shot.ROTATION -> "Departures at rotation"
                Shot.CLIMB_OUT -> "Departures climbing out"
            }
            val look = "Face ${s.lookBearing.roundToInt()}° ${Geo.compass(s.lookBearing)}. $subject are $motion, " +
                "about ${dist(s.subjectDistM)} away and ${s.elevationDeg.roundToInt()}° above the horizon."

            val sunRel = Geo.signedDiff(s.sunAzimuth, s.lookBearing)
            val lightText = when {
                s.sunElevation < 0 -> "The sun is below the horizon, so expect blue-hour light."
                abs(sunRel) > 120 -> "Sun ${s.sunElevation.roundToInt()}° up behind you: the aircraft is front-lit."
                abs(sunRel) < 60 -> "Sun ${s.sunElevation.roundToInt()}° up ahead of you: expect backlight and silhouettes."
                else -> "Sun ${s.sunElevation.roundToInt()}° up to your ${if (sunRel > 0) "right" else "left"}: side light."
            }

            val ext = SpotEngine.apparentExtent(req.aircraft, s.aspectDeg)
            val f50 = 0.5 * s.subjectDistM * Lens.FRAME_W / ext
            val bestLens = Lens.s25Ultra.minByOrNull { abs(it.focalMm - f50) }!!
            val frame = "At ${req.lens.focalMm.roundToInt()} mm the ${req.aircraft.name} fills about ${s.fillPct}% of the frame width" +
                if (s.fillPct in 35..70) "." else ". For about half the frame use the ${bestLens.label} lens."

            val view = when {
                s.viewConfirmed -> "You marked this view as clear."
                wallM <= 0.0 -> "Boundary wall not checked."
                s.viewPct >= 100 -> "Clear line over the ${"%.0f".format(wallM / 0.3048)} ft wall."
                else -> "About ${s.viewPct}% of the aircraft shows above the ${"%.0f".format(wallM / 0.3048)} ft wall."
            }

            val access = when {
                !s.publicRoad -> "Open ground, not a road. Check access on site."
                s.highway == null -> "Public road."
                else -> "Public road (${s.highway!!.replace('_', ' ')})."
            }
            return SpotBrief(
                title = title,
                coords = "%.5f°N, %.5f°E".format(s.pos.lat, s.pos.lon),
                where = where, look = look, light = lightText, frame = frame, view = view, access = access,
            )
        }
    }
}
