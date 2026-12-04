package dev.debarun.blrspotter.ui.screens

import androidx.compose.material3.CircularProgressIndicator
import dev.debarun.blrspotter.ui.components.brandBrush
import dev.debarun.blrspotter.R
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.Image
import dev.debarun.blrspotter.ui.components.SpotBriefBlock
import android.content.Intent
import dev.debarun.blrspotter.ui.theme.Golden
import dev.debarun.blrspotter.ui.components.SectionHead
import dev.debarun.blrspotter.ui.components.DayBar
import dev.debarun.blrspotter.core.Flow
import androidx.compose.ui.draw.clip
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.debarun.blrspotter.PlanResult
import dev.debarun.blrspotter.SpotterViewModel
import dev.debarun.blrspotter.core.Blr
import dev.debarun.blrspotter.core.Confidence
import dev.debarun.blrspotter.core.Geo
import dev.debarun.blrspotter.core.Light
import dev.debarun.blrspotter.core.MovementKind
import dev.debarun.blrspotter.core.ScoredSpot
import dev.debarun.blrspotter.core.Sun
import dev.debarun.blrspotter.data.Settings
import dev.debarun.blrspotter.ui.Fmt
import dev.debarun.blrspotter.ui.components.AppIcons
import dev.debarun.blrspotter.ui.components.AzArc
import dev.debarun.blrspotter.ui.components.MiniBar
import dev.debarun.blrspotter.ui.components.Note
import dev.debarun.blrspotter.ui.components.Pill
import dev.debarun.blrspotter.ui.components.ScoreBadge
import dev.debarun.blrspotter.ui.components.SectionTitle
import dev.debarun.blrspotter.ui.components.SpotterCard
import dev.debarun.blrspotter.ui.components.Stat
import dev.debarun.blrspotter.ui.components.SunDial
import dev.debarun.blrspotter.ui.components.SunDialLegend
import dev.debarun.blrspotter.ui.components.TrafficPolling
import java.time.Instant

fun openNavigation(ctx: android.content.Context, lat: Double, lon: Double, name: String?) {
    val label = Uri.encode(name ?: "Photo spot")
    val uri = Uri.parse("geo:$lat,$lon?q=$lat,$lon($label)")
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) } catch (_: Exception) { }
}

fun openNavigation(ctx: android.content.Context, spot: ScoredSpot) = openNavigation(ctx, spot.pos.lat, spot.pos.lon, spot.roadName)

@Composable
fun HomeScreen(vm: SpotterViewModel, pad: PaddingValues, goPlan: () -> Unit, goMap: () -> Unit, goSaved: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val plan by vm.planResult.collectAsStateWithLifecycle()
    val flowNow by vm.flowNow.collectAsStateWithLifecycle()
    val metar by vm.metar.collectAsStateWithLifecycle()
    val traffic by vm.traffic.collectAsStateWithLifecycle()
    val forecast by vm.forecast.collectAsStateWithLifecycle()
    val taf by vm.taf.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val roads by vm.roads.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    TrafficPolling(vm, s)

    val sunNow = remember(now) { Sun.position(now, Blr.arp) }
    val today = remember(now, s.goldenTop) {
        Sun.day(now.atZone(Blr.zone).toLocalDate(), Blr.zone, Blr.arp, s.goldenTop.toDouble())
    }
    fun arc(w: Sun.Window?): AzArc? = w?.let {
        AzArc(Sun.position(it.start, Blr.arp).azimuth, Sun.position(it.end, Blr.arp).azimuth)
    }
    val p: PlanResult? = plan
    val top = p?.spots?.firstOrNull()

    val morning = today.window(Sun.Kind.GOLDEN_MORNING)
    val evening = today.window(Sun.Kind.GOLDEN_EVENING)
    val windows = listOfNotNull(morning, evening)
    val active = windows.firstOrNull { it.contains(now) }
    val upcoming = windows.filter { now.isBefore(it.start) }.minByOrNull { it.start }
    // The light as the weather makes it: the airport report for now, the airport forecast (TAF) or the general
    // forecast for later. Golden hour is one line under it, with what the cloud means for it.
    fun skyAt(at: Instant) = Light.skyFor(at, now, metar.value, taf.value, forecast.value)
    val skyNow = skyAt(now)
    val call = Light.now(sunNow.elevation, s.goldenTop.toDouble(), skyNow)
    val headline = call.title
    val subline = if (active != null && call.golden) "Ends in ${Fmt.until(now, active.end)}. ${call.detail}" else call.detail
    // While a golden hour is on, the call above already says how the sky treats it.
    val goldenLine = if (active != null) null else upcoming?.let { w ->
        val name = if (w.kind == Sun.Kind.GOLDEN_MORNING) "Morning" else "Evening"
        val outlook = skyAt(w.mid())?.let { Light.windowLine(it) }
        "$name golden hour in ${Fmt.until(now, w.start)}, ${Fmt.range(w.start, w.end, s)}" + (outlook?.let { "\n$it" } ?: "")
    } ?: if (active == null) "Both golden hours have passed today. Use Plan to pick another day." else null

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding(), bottom = pad.calculateBottomPadding() + 28.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // what is happening, in one sentence
        item {
            Column(Modifier.statusBarsPadding().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.blr_mark), null, Modifier.height(36.dp).aspectRatio(453f / 390f))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Kempegowda International Airport", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text("Bengaluru · VOBL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = goSaved) { Icon(AppIcons.StarLine, "Saved spots") }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${Fmt.day(today.date)} · ${Fmt.time(now, s)}",
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(headline, style = MaterialTheme.typography.headlineLarge.copy(brush = brandBrush()))
                    Text(subline, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (goldenLine != null) {
                        Text(goldenLine, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // the day at a glance
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHead("Today's light", "The gold bars are the golden hours: warm, low light. Cloud decides whether they are worth it. Rain, cloud and midday sun make good pictures too.")
                SpotterCard {
                    DayBar(today, now)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sunrise ${today.sunrise?.let { Fmt.time(it, s) } ?: "—"}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Sunset ${today.sunset?.let { Fmt.time(it, s) } ?: "—"}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    GoldenRow("Morning golden hour", morning, now, s, morning?.takeIf { now.isBefore(it.end) }?.let { skyAt(it.mid()) }?.let { Light.windowLine(it) })
                    GoldenRow("Evening golden hour", evening, now, s, evening?.takeIf { now.isBefore(it.end) }?.let { skyAt(it.mid()) }?.let { Light.windowLine(it) })
                    if (skyNow != null) Text(Light.describe(skyNow), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else if (metar.error != null && forecast.error != null) Text("Sky information unavailable", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // which way the planes are going, and where the sun is
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHead("Runway in use", "Which way aircraft are landing and taking off right now.")
                SpotterCard(container = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SunDial(
                            flow = flowNow.flow, sunAz = sunNow.azimuth, sunEl = sunNow.elevation,
                            goldenMorning = arc(morning),
                            goldenEvening = arc(evening),
                            standBearing = top?.let { Geo.bearing(Blr.arp, it.pos) },
                            modifier = Modifier.weight(1.15f),
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("RWY ${flowNow.flow.runwayNumber}", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                if (flowNow.flow == Flow.EAST) "Aircraft land and take off towards the east." else "Aircraft land and take off towards the west.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Pill(
                                "${flowNow.source.label} · ${flowNow.confidence.name.lowercase()}",
                                container = if (flowNow.confidence == Confidence.LOW) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                content = if (flowNow.confidence == Confidence.LOW) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                "Sun ${Fmt.bearing(sunNow.azimuth)}, " + if (sunNow.elevation > 0) "%.0f° up".format(sunNow.elevation) else "below the horizon",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    SunDialLegend(hasSpot = top != null, sunUp = sunNow.elevation > -6)
                    Text(flowNow.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // where to go
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHead(
                    "Best place to stand",
                    if (p == null) "Working it out…" else
                        "Ranked for ${p.request.shot.label.lowercase()}, ${p.request.light.label.lowercase()}, " +
                            (p.window?.let { if (it.kind == Sun.Kind.GOLDEN_MORNING) "morning golden hour" else "evening golden hour" } ?: "your chosen time"),
                )
                SpotterCard(container = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    if (p == null) {
                        Text("Working it out…", style = MaterialTheme.typography.bodyMedium)
                    } else if (top == null) {
                        Text("No workable spot for the current shot and lens.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            ScoreBadge(top.score, size = 56)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(top.brief?.title ?: top.roadName ?: "Unnamed road", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "RWY ${top.runwayIdent} · ${Fmt.dist(top.subjectDistM, s)} to the action",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        top.brief?.let { SpotBriefBlock(it, short = true) } ?: Text(
                            "Face ${Fmt.bearing(top.lookBearing)}. The sun is at ${Fmt.bearing(top.sunAzimuth)}, " +
                                (if (Geo.angDiff(top.lookBearing, top.sunAzimuth) > 120) "behind you." else if (Geo.angDiff(top.lookBearing, top.sunAzimuth) < 60) "in front of you." else "off to the side."),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { openNavigation(ctx, top) }) { Text("Navigate") }
                            FilledTonalButton(onClick = { vm.focus.value = top.pos; goMap() }) { Text("On map") }
                            TextButton(onClick = goPlan) { Text("All spots") }
                        }
                        p.notes.firstOrNull { !it.startsWith("Views assume") }?.let { Note(it, warn = true) }
                    }
                    if (!roads.busy && roads.have < roads.total) {
                        Note("Road data covers ${roads.have} of ${roads.total} map tiles for this search area, so some places to stand may be missing. Download the rest in Settings.")
                    }
                }
            }
        }

        // aircraft about to land
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHead("Coming in", "Aircraft lined up to land, nearest first.") {
                    IconButton(onClick = { vm.refreshTraffic() }, Modifier.size(32.dp)) { Icon(Icons.Default.Refresh, "Refresh", Modifier.size(18.dp)) }
                }
                SpotterCard(onClick = goMap) {
                    val t = traffic.value
                    val arrivals = t?.moves?.filter { it.kind == MovementKind.ARRIVAL }?.sortedBy { it.etaSec ?: Int.MAX_VALUE }.orEmpty()
                    when {
                        t == null && traffic.error != null -> Text("Live traffic unavailable: ${traffic.error}", style = MaterialTheme.typography.bodyMedium)
                        t == null -> Text("Loading…", style = MaterialTheme.typography.bodyMedium)
                        arrivals.isEmpty() -> Text("Nothing lined up on the runway paths right now (${t.aircraft.size} aircraft within 40 nm).", style = MaterialTheme.typography.bodyMedium)
                        else -> arrivals.take(3).forEach { m ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(AppIcons.Flight, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.secondary)
                                Column(Modifier.weight(1f)) {
                                    Text("${m.ac.callsign ?: m.ac.reg ?: m.ac.hex} · ${m.ac.type ?: "?"}", style = MaterialTheme.typography.titleSmall)
                                    Text("RWY ${m.runwayIdent} · ${Fmt.alt(m.altAglFt, s)} above field", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(m.etaSec?.let { Fmt.duration(it.toLong()) } ?: "—", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                    Text(
                        "Updated ${Fmt.age(traffic.at, now)} · community ADS-B receivers, so coverage can be patchy",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // weather
        item {
            val m = metar.value
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHead("Airport weather", "The latest official report from the airport.")
                SpotterCard(Modifier.fillMaxWidth()) {
                    if (m == null) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (metar.busy || metar.error == null) "Loading the latest report…" else metar.error!!,
                                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                            )
                            if (metar.busy || metar.error == null) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            else TextButton(onClick = { vm.refreshMetar() }) { Text("Try again") }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Stat("Wind", (m.windDir?.let { "%03d°".format(it) } ?: "VRB") + " ${m.windKt} kt" + (m.gustKt?.let { " G$it" } ?: ""))
                            Stat("Visibility", m.visKm?.let { "%.0f km".format(it) } ?: "—")
                            Stat("Temp", m.tempC?.let { "%.0f °C".format(it) } ?: "—")
                        }
                        Text("Reported ${m.time?.let { Fmt.time(it, s) } ?: "—"} IST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
    }
}

/** One golden-hour line: a gold dot, the name and times, and where it stands now. */
@Composable
private fun GoldenRow(name: String, w: Sun.Window?, now: Instant, s: Settings, outlook: String? = null) {
    if (w == null) return
    val live = w.contains(now)
    val state = when {
        live -> "now · ${Fmt.until(now, w.end)} left"
        now.isBefore(w.start) -> "in ${Fmt.until(now, w.start)}"
        else -> "finished"
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(Golden))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            Text(Fmt.range(w.start, w.end, s), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (outlook != null) Text(outlook, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        Pill(
            state,
            container = if (live) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
            content = if (live) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        )
    }
}
