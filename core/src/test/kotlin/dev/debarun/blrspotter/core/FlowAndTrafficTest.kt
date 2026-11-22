package dev.debarun.blrspotter.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FlowAndTrafficTest {
    @Test fun windPicksRunwayIntoWind() {
        assertEquals(Flow.EAST, FlowPredictor.fromWind(60.0, 5.0).flow)       // live METAR sample: 060/05
        assertEquals(Flow.WEST, FlowPredictor.fromWind(270.0, 10.0).flow)
        assertEquals(Confidence.HIGH, FlowPredictor.fromWind(270.0, 10.0).confidence)
        assertEquals(Flow.EAST, FlowPredictor.fromWind(92.0, 12.0).flow)
        assertNull(FlowPredictor.fromWind(null, 12.0).flow)                    // variable
        assertNull(FlowPredictor.fromWind(250.0, 2.0).flow)                    // calm
        val x = FlowPredictor.fromWind(0.0, 10.0)                              // pure crosswind: low confidence
        assertEquals(Confidence.LOW, x.confidence)
    }

    private fun ac(
        p: LatLon, trk: Double, alt: Int, vs: Int, gs: Double = 140.0, type: String = "A320", ground: Boolean = false,
    ) = Aircraft("abc123", "TST1", "VT-TST", type, null, "A3", alt, ground, gs, trk, vs, p, 0.5)

    @Test fun eastFlowArrivalOnSouthRunway() {
        val r = Blr.south
        val p = Geo.destination(r.low.threshold, r.heading09 + 180, 9260.0)      // 5 NM out on final for 09R
        val m = Traffic.classify(listOf(ac(p, r.heading09, 4600, -700))).single()
        assertEquals(MovementKind.ARRIVAL, m.kind)
        assertEquals(Flow.EAST, m.flow)
        assertEquals(Side.SOUTH, m.side)
        assertEquals("09R", m.runwayIdent)
        val eta = assertNotNull(m.etaSec)
        assertTrue(eta in 120..140, "eta $eta")                                   // 9.26 km at 140 kt = 129 s
    }

    @Test fun westFlowArrivalAndDepartureOnNorthRunway() {
        val r = Blr.north
        val arr = Geo.destination(r.high.threshold, r.heading09, 6000.0)          // east of 27R, heading west
        val dep = Geo.destination(r.high.threshold, r.heading09 - 180.0, 6000.0) // 6 km past start of roll heading west
        val ms = Traffic.classify(
            listOf(
                ac(arr, r.headingOf(Flow.WEST), 4200, -650),
                ac(Geo.destination(r.high.threshold, r.heading09 + 180, 7000.0), r.headingOf(Flow.WEST), 5200, 2200, gs = 190.0),
            ),
        )
        assertEquals(2, ms.size)
        assertEquals(MovementKind.ARRIVAL, ms[0].kind)
        assertEquals(Flow.WEST, ms[0].flow)
        assertEquals("27R", ms[0].runwayIdent)
        assertEquals(MovementKind.DEPARTURE, ms[1].kind)
        assertEquals(Flow.WEST, ms[1].flow)
        assertTrue(dep.lat > 0)
    }

    @Test fun overflightsAndGroundTrafficAreIgnored() {
        val far = LatLon(13.45, 77.30)
        val fast = Geo.destination(Blr.south.low.threshold, 272.0, 9000.0)
        val list = listOf(
            ac(far, 146.0, 6950, -576),                                              // like the live sample: not on a runway path
            ac(fast, 92.0, 4600, 1500),                                              // climbing on arrival path: not an arrival
            ac(Blr.south.low.threshold, 92.0, 0, 0, gs = 30.0, ground = true),
        )
        assertTrue(Traffic.classify(list).isEmpty())
    }

    @Test fun flowInferenceNeedsAgreement() {
        val r = Blr.south
        fun arrival(d: Double) = ac(Geo.destination(r.low.threshold, r.heading09 + 180, d), r.heading09, 4000, -700)
        val three = Traffic.classify(listOf(arrival(5000.0), arrival(9000.0), arrival(14000.0)))
        val est = assertNotNull(Traffic.inferFlow(three))
        assertEquals(Flow.EAST, est.flow)
        assertNull(Traffic.inferFlow(three.take(1)))
        assertNull(Traffic.inferFlow(emptyList()))
    }

    @Test fun parsesRealAdsbShape() {
        val body = """{"ac":[{"hex":"8014db","type":"adsb_icao","flight":"AIC7BN  ","r":"VT-TQJ","t":"A20N","alt_baro":6950,
            "gs":257.4,"track":146.25,"baro_rate":-576,"category":"A3","lat":13.314743,"lon":77.387979,"seen_pos":0.152},
            {"hex":"801987","flight":"IGO62AV ","alt_baro":"ground","gs":12.0,"lat":13.2,"lon":77.7}],"now":1}"""
        val l = Adsb.parse(body)
        assertEquals(2, l.size)
        assertEquals("AIC7BN", l[0].callsign)
        assertEquals("A20N", l[0].type)
        assertEquals(6950, l[0].altFt)
        assertTrue(l[1].onGround)
        assertEquals(AircraftClass.NARROWBODY, AircraftDb.classOf("A20N"))
    }
}
