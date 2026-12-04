package dev.debarun.blrspotter.core

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LightTest {
    // real VOBL reports, 4 Dec 2026
    private val metarBody = """[{"icaoId":"VOBL","reportTime":"2026-12-04T02:30:00.000Z","temp":20,"wdir":80,"wspd":10,"visib":3.11,
        "wxString":"BR","rawOb":"METAR VOBL 040230Z 08010KT 5000 BR SCT010 20/17 Q1021 NOSIG","cover":"SCT","clouds":[{"cover":"SCT","base":1000}]}]"""
    private val tafBody = """[{"icaoId":"VOBL","validTimeFrom":1796353200,"validTimeTo":1796385600,
        "rawTAF":"TAF VOBL 040200Z 0403/0412 07010KT 5000 HZ FEW008 SCT012 BECMG 0405/0406 6000 SCT012 SCT020",
        "fcsts":[{"timeFrom":1796353200,"timeTo":1796360400,"timeBec":null,"fcstChange":null,"probability":null,"wspd":10,"visib":3.11,"wxString":"HZ",
                  "clouds":[{"cover":"FEW","base":800},{"cover":"SCT","base":1200}]},
                 {"timeFrom":1796360400,"timeTo":1796385600,"timeBec":1796364000,"fcstChange":"BECMG","probability":null,"wspd":10,"visib":3.73,"wxString":"HZ",
                  "clouds":[{"cover":"SCT","base":1200},{"cover":"SCT","base":2000}]},
                 {"timeFrom":1796370000,"timeTo":1796374000,"timeBec":null,"fcstChange":"TEMPO","probability":null,"wspd":10,"visib":1.0,"wxString":"+TSRA",
                  "clouds":[{"cover":"OVC","base":500}]}]}]"""

    private fun sky(c: Cover, wx: String? = null, vis: Double? = null) = Sky(c, null, wx, vis, "airport report")

    @Test fun metarGivesSky() {
        val s = assertNotNull(Weather.skyFromMetar(assertNotNull(Weather.parseMetar(metarBody))))
        assertEquals(Cover.SCATTERED, s.cover); assertEquals(1000, s.lowBaseFt); assertEquals("BR", s.weather)
        assertEquals("Airport report: scattered cloud at 1,000 ft, mist, visibility 3 km", Light.describe(s))
    }

    @Test fun clearMetarWithoutLayers() {
        val m = assertNotNull(Weather.parseMetar("""[{"rawOb":"METAR VOBL 221000Z 06005KT 9999 NSC 28/10 Q1017 NOSIG","wspd":5}]"""))
        assertEquals(Cover.CLEAR, Weather.skyFromMetar(m)?.cover)
        val unknown = assertNotNull(Weather.parseMetar("""[{"rawOb":"METAR VOBL 221000Z 06005KT","wspd":5}]"""))
        assertNull(Weather.skyFromMetar(unknown))
    }

    @Test fun tafPeriods() {
        val taf = assertNotNull(Weather.parseTaf(tafBody))
        assertEquals(Instant.ofEpochSecond(1796353200), taf.validFrom)
        // first period: few and scattered, haze
        val a = assertNotNull(taf.skyAt(Instant.ofEpochSecond(1796355000)))
        assertEquals(Cover.SCATTERED, a.cover); assertEquals(800, a.lowBaseFt); assertEquals("airport forecast", a.source)
        // the TEMPO thunderstorm group is a possibility, not the base forecast
        val b = assertNotNull(taf.skyAt(Instant.ofEpochSecond(1796371000)))
        assertEquals("HZ", b.weather); assertEquals(Cover.SCATTERED, b.cover)
        // outside the validity
        assertNull(taf.skyAt(Instant.ofEpochSecond(1796385600)))
        assertNull(taf.skyAt(Instant.ofEpochSecond(1796353199)))
        // a bare object is accepted too
        assertNotNull(Weather.parseTaf(tafBody.removePrefix("[").removeSuffix("]")))
    }

    @Test fun forecastCover() {
        assertEquals(Cover.CLEAR, Cover.fromPct(5.0)); assertEquals(Cover.FEW, Cover.fromPct(20.0))
        assertEquals(Cover.SCATTERED, Cover.fromPct(50.0)); assertEquals(Cover.BROKEN, Cover.fromPct(66.0))
        assertEquals(Cover.OVERCAST, Cover.fromPct(95.0))
    }

    @Test fun goldenHourDependsOnCloud() {
        assertEquals(LightKind.GOLDEN, Light.now(3.0, 6.0, sky(Cover.FEW)).kind)
        assertEquals(LightKind.GOLDEN, Light.now(3.0, 6.0, sky(Cover.CLEAR)).kind)
        assertEquals(LightKind.GOLDEN_PATCHY, Light.now(3.0, 6.0, sky(Cover.BROKEN)).kind)
        assertEquals(LightKind.NO_GOLDEN, Light.now(3.0, 6.0, sky(Cover.OVERCAST)).kind)
        assertTrue(Light.now(3.0, 6.0, sky(Cover.BROKEN)).golden)
        assertFalse(Light.now(3.0, 6.0, sky(Cover.OVERCAST)).golden)
        // no weather data: golden hour is still announced, with no claim about the sky
        assertEquals(LightKind.GOLDEN, Light.now(3.0, 6.0, null).kind)
    }

    @Test fun daytimeLightFollowsTheSky() {
        assertEquals(LightKind.SOFT, Light.now(40.0, 6.0, sky(Cover.OVERCAST)).kind)
        assertEquals(LightKind.DRAMATIC, Light.now(40.0, 6.0, sky(Cover.BROKEN)).kind)
        assertEquals(LightKind.HARSH, Light.now(65.0, 6.0, sky(Cover.CLEAR)).kind)
        assertEquals(LightKind.BRIGHT, Light.now(30.0, 6.0, sky(Cover.FEW)).kind)
        assertEquals(LightKind.HARSH, Light.now(65.0, 6.0, null).kind)
    }

    @Test fun rainStormFogBeatCloud() {
        assertEquals(LightKind.RAIN, Light.now(40.0, 6.0, sky(Cover.OVERCAST, "-RA")).kind)
        assertEquals(LightKind.RAIN, Light.now(3.0, 6.0, sky(Cover.BROKEN, "SHRA")).kind)
        assertEquals(LightKind.STORM, Light.now(40.0, 6.0, sky(Cover.BROKEN, "+TSRA")).kind)
        assertEquals(LightKind.STORM, Light.now(40.0, 6.0, sky(Cover.BROKEN, "VCTS")).kind)
        assertEquals(LightKind.FOG, Light.now(10.0, 6.0, sky(Cover.OVERCAST, "FG", 0.3)).kind)
        // patchy fog and showers only in the vicinity are not fog or rain
        assertEquals(LightKind.SOFT, Light.now(40.0, 6.0, sky(Cover.OVERCAST, "BCFG")).kind)
        assertEquals(LightKind.SOFT, Light.now(40.0, 6.0, sky(Cover.OVERCAST, "VCSH")).kind)
    }

    @Test fun nightAndBlueHour() {
        assertEquals(LightKind.NIGHT, Light.now(-20.0, 6.0, sky(Cover.CLEAR)).kind)
        assertEquals(LightKind.BLUE, Light.now(-6.0, 6.0, sky(Cover.CLEAR)).kind)
        assertEquals(LightKind.NIGHT, Light.now(-20.0, 6.0, sky(Cover.CLEAR, "RA")).kind)
        assertEquals(LightKind.GOLDEN, Light.now(-3.0, 6.0, sky(Cover.CLEAR)).kind)   // golden hour starts at -4
    }

    @Test fun hazeIsMentionedNotDominant() {
        val c = Light.now(40.0, 6.0, sky(Cover.FEW, "HZ"))
        assertEquals(LightKind.BRIGHT, c.kind); assertTrue("Haze" in c.detail)
        assertTrue("Haze" in Light.now(40.0, 6.0, sky(Cover.FEW, vis = 3.0)).detail)
        assertFalse("Haze" in Light.now(40.0, 6.0, sky(Cover.FEW, vis = 9.0)).detail)
    }

    @Test fun windowLine() {
        assertEquals("Airport forecast: broken cloud, light may be patchy", Light.windowLine(Sky(Cover.BROKEN, null, null, null, "airport forecast")))
        assertEquals("Forecast: overcast, little or no golden light; rain", Light.windowLine(Sky(Cover.OVERCAST, null, "RA", null, "forecast")))
    }

    @Test fun skyForPicksTheBestSource() {
        val metar = assertNotNull(Weather.parseMetar(metarBody))
        val taf = assertNotNull(Weather.parseTaf(tafBody))
        val now = Instant.parse("2026-12-04T03:26:00Z")                         // 08:56 IST, an hour after the report
        val fc = listOf(HourlyWx(Instant.parse("2026-12-04T12:00:00Z"), 5.0, 70.0, 66.0, 40.0))
        // now: the airport report
        assertEquals("airport report", Light.skyFor(now, now, metar, taf, fc)?.source)
        // later but inside the TAF: the airport forecast
        assertEquals("airport forecast", Light.skyFor(now.plusSeconds(3 * 3600), now, metar, taf, fc)?.source)
        // beyond the TAF: the general forecast
        assertEquals("forecast", Light.skyFor(Instant.parse("2026-12-04T12:00:00Z"), now, metar, taf, fc)?.source)
        // old report is not used for now
        val stale = now.plusSeconds(4 * 3600)
        assertEquals("forecast", Light.skyFor(stale, stale, metar, null, listOf(HourlyWx(stale, 5.0, 70.0, 30.0, 10.0)))?.source)
        // nothing at all
        assertNull(Light.skyFor(now, now, null, null, null))
        // no report: fall back to the TAF
        assertEquals("airport forecast", Light.skyFor(now, now, null, taf, fc)?.source)
    }
}
