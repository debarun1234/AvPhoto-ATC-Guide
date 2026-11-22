package dev.debarun.blrspotter.core

enum class AircraftClass(val label: String) {
    NARROWBODY("Narrow-body"), WIDEBODY("Wide-body"), REGIONAL("Regional"), OTHER("Other")
}

data class AircraftSpec(
    val code: String,
    val name: String,
    val spanM: Double,
    val lengthM: Double,
    val cls: AircraftClass,
) {
    /** Approximate overall height (tail fin top above the wheels), by class. Used for sight-line checks only. */
    val heightM: Double
        get() = when (cls) {
            AircraftClass.NARROWBODY -> 12.0
            AircraftClass.WIDEBODY -> 17.0
            AircraftClass.REGIONAL -> 8.0
            AircraftClass.OTHER -> 12.0
        }
}

/** Approximate manufacturer dimensions for types seen at BLR. Good enough for framing maths. */
object AircraftDb {
    private val list = listOf(
        AircraftSpec("A319", "Airbus A319", 34.1, 33.8, AircraftClass.NARROWBODY),
        AircraftSpec("A320", "Airbus A320", 35.8, 37.6, AircraftClass.NARROWBODY),
        AircraftSpec("A20N", "Airbus A320neo", 35.8, 37.6, AircraftClass.NARROWBODY),
        AircraftSpec("A321", "Airbus A321", 35.8, 44.5, AircraftClass.NARROWBODY),
        AircraftSpec("A21N", "Airbus A321neo", 35.8, 44.5, AircraftClass.NARROWBODY),
        AircraftSpec("B737", "Boeing 737-700", 34.3, 33.6, AircraftClass.NARROWBODY),
        AircraftSpec("B738", "Boeing 737-800", 35.8, 39.5, AircraftClass.NARROWBODY),
        AircraftSpec("B38M", "Boeing 737 MAX 8", 35.9, 39.5, AircraftClass.NARROWBODY),
        AircraftSpec("B39M", "Boeing 737 MAX 9", 35.9, 42.2, AircraftClass.NARROWBODY),
        AircraftSpec("B752", "Boeing 757-200", 38.0, 47.3, AircraftClass.NARROWBODY),
        AircraftSpec("A332", "Airbus A330-200", 60.3, 58.8, AircraftClass.WIDEBODY),
        AircraftSpec("A333", "Airbus A330-300", 60.3, 63.7, AircraftClass.WIDEBODY),
        AircraftSpec("A339", "Airbus A330-900", 64.0, 63.7, AircraftClass.WIDEBODY),
        AircraftSpec("A359", "Airbus A350-900", 64.8, 66.8, AircraftClass.WIDEBODY),
        AircraftSpec("A35K", "Airbus A350-1000", 64.8, 73.8, AircraftClass.WIDEBODY),
        AircraftSpec("A346", "Airbus A340-600", 63.5, 75.4, AircraftClass.WIDEBODY),
        AircraftSpec("A388", "Airbus A380-800", 79.8, 72.7, AircraftClass.WIDEBODY),
        AircraftSpec("B763", "Boeing 767-300", 47.6, 54.9, AircraftClass.WIDEBODY),
        AircraftSpec("B772", "Boeing 777-200", 60.9, 63.7, AircraftClass.WIDEBODY),
        AircraftSpec("B77L", "Boeing 777-200LR", 64.8, 63.7, AircraftClass.WIDEBODY),
        AircraftSpec("B77W", "Boeing 777-300ER", 64.8, 73.9, AircraftClass.WIDEBODY),
        AircraftSpec("B788", "Boeing 787-8", 60.1, 56.7, AircraftClass.WIDEBODY),
        AircraftSpec("B789", "Boeing 787-9", 60.1, 62.8, AircraftClass.WIDEBODY),
        AircraftSpec("B78X", "Boeing 787-10", 60.1, 68.3, AircraftClass.WIDEBODY),
        AircraftSpec("B744", "Boeing 747-400", 64.4, 70.7, AircraftClass.WIDEBODY),
        AircraftSpec("B748", "Boeing 747-8", 68.4, 76.3, AircraftClass.WIDEBODY),
        AircraftSpec("AT72", "ATR 72", 27.1, 27.2, AircraftClass.REGIONAL),
        AircraftSpec("AT76", "ATR 72-600", 27.1, 27.2, AircraftClass.REGIONAL),
        AircraftSpec("AT75", "ATR 72-500", 27.1, 27.2, AircraftClass.REGIONAL),
        AircraftSpec("DH8D", "Dash 8 Q400", 28.4, 32.8, AircraftClass.REGIONAL),
        AircraftSpec("E190", "Embraer 190", 28.7, 36.2, AircraftClass.REGIONAL),
        AircraftSpec("E195", "Embraer 195", 28.7, 38.7, AircraftClass.REGIONAL),
        AircraftSpec("CRJ9", "CRJ-900", 24.9, 36.2, AircraftClass.REGIONAL),
    )
    private val byCode = list.associateBy { it.code }

    val narrow = byCode.getValue("A320")
    val wide = byCode.getValue("B789")
    val regional = byCode.getValue("AT72")

    fun lookup(code: String?): AircraftSpec? = code?.uppercase()?.let { byCode[it] }
    fun representative(cls: AircraftClass): AircraftSpec = when (cls) {
        AircraftClass.NARROWBODY -> narrow
        AircraftClass.WIDEBODY -> wide
        AircraftClass.REGIONAL -> regional
        AircraftClass.OTHER -> narrow
    }

    /** Class for a type code; falls back on the ICAO wake/category hint from ADS-B when unknown. */
    fun classOf(code: String?, adsbCategory: String? = null): AircraftClass {
        lookup(code)?.let { return it.cls }
        return when (adsbCategory) {
            "A3" -> AircraftClass.NARROWBODY
            "A4", "A5" -> AircraftClass.WIDEBODY
            "A1", "A2" -> AircraftClass.REGIONAL
            else -> AircraftClass.OTHER
        }
    }
}

/** Phone / camera lens expressed as a 35 mm equivalent focal length. */
data class Lens(val label: String, val focalMm: Double) {
    /** Horizontal field of view in degrees for a 4:3 landscape frame (34.6 mm equivalent width). */
    val hfovDeg: Double get() = Geo.deg(2 * kotlin.math.atan(FRAME_W / (2 * focalMm)))

    /** Width of scene covered at [distM] metres. */
    fun coverageM(distM: Double) = distM * FRAME_W / focalMm

    companion object {
        const val FRAME_W = 34.6

        /** Galaxy S25 Ultra: ultrawide, main, in-sensor 2x, 3x tele, 5x tele, in-sensor 10x (approx. 35 mm equivalents). */
        val s25Ultra = listOf(
            Lens("0.6x", 13.0), Lens("1x", 24.0), Lens("2x", 48.0),
            Lens("3x", 70.0), Lens("5x", 111.0), Lens("10x", 230.0),
        )
        val default = s25Ultra[4]
    }
}
