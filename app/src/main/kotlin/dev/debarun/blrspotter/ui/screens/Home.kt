package dev.debarun.blrspotter.ui.screens

import dev.debarun.blrspotter.ui.components.SpotBriefBlock
import android.content.Intent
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
import dev.debarun.blrspotter.core.MovementKind
import dev.debarun.blrspotter.core.ScoredSpot
import dev.debarun.blrspotter.core.Sun
import dev.debarun.blrspotter.core.Weather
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
import dev.debarun.blrspotter.ui.components.TrafficPolling
import java.time.Instant

fun openNavigation(ctx: android.content.Context, lat: Double, lon: Double, name: String?) {
    val label = Uri.encode(name ?: "Photo spot")
    val uri = Uri.parse("geo:$lat,$lon?q=$lat,$lon($label)")
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) } catch (_: Exception) { }
}

fun openNavigation(ctx: android.content.Context, spot: ScoredSpot) = openNavigation(ctx, spot.pos.lat, spot.pos.lon, spot.roadName)

@Composable
fun HomeScreen(vm: SpotterViewModel, pad: PaddingValues, goPlan: () -> Unit, goLive: () -> Unit, goMap: () -> Unit, goSettings: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val plan by vm.planResult.collectAsStateWithLifecycle()
    val flowNow by vm.flowNow.collectAsStateWithLifecycle()
    val metar by vm.metar.collectAsStateWithLifecycle()
    val traffic by vm.traffic.collectAsStateWithLifecycle()
    val forecast by vm.forecast.collectAsStateWithLifecycle()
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

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding(), bottom = pad.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(Modifier.statusBarsPadding().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Kempegowda Intl · VOBL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Today at BLR", style = MaterialTheme.typography.headlineLarge)
                    Text("${Fmt.day(today.date)} · ${Fmt.time(now, s)} IST", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = goSettings) { Icon(Icons.Default.Settings, "Settings") }
            }
        }

        // flow + sun dial
        item {
            SpotterCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SunDial(
                        flow = flowNow.flow, sunAz = sunNow.azimuth, sunEl = sunNow.elevation,
                        goldenMorning = arc(today.window(Sun.Kind.GOLDEN_MORNING)),
                        goldenEvening = arc(today.window(Sun.Kind.GOLDEN_EVENING)),
                        standBearing = top?.let { Geo.bearing(Blr.arp, it.pos) },
                        modifier = Modifier.weight(1.15f),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Stat("Runway in use", "RWY ${flowNow.flow.runwayNumber}")
                        Text(
                            when (flowNow.flow) {
                                dev.debarun.blrspotter.core.Flow.EAST -> "Landing and departing eastward"
                                else -> "Landing and departing westward"
                            },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Pill(
                            "${flowNow.source.label} · ${flowNow.confidence.name.lowercase()}",
                            container = if (flowNow.confidence == Confidence.LOW) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                            content = if (flowNow.confidence == Confidence.LOW) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Stat("Sun", "${Fmt.bearing(sunNow.azimuth)}")
                        Text(
                            if (sunNow.elevation > 0) "%.0f° above the horizon".format(sunNow.elevation) else "Below the horizon",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(flowNow.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // light today
        item {
            SpotterCard {
                SectionTitle("Light today")
                val rows = listOf(
                    Triple("Golden hour", today.window(Sun.Kind.GOLDEN_MORNING), "morning"),
                    Triple("Golden hour", today.window(Sun.Kind.GOLDEN_EVENING), "evening"),
                )
                rows.forEach { (name, w, part) ->
                    if (w != null) {
                        val state = when {
                            w.contains(now) -> "now, ends in ${Fmt.until(now, w.end)}"
                            now.isBefore(w.start) -> "starts in ${Fmt.until(now, w.start)}"
                            else -> "finished"
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("$name · $part", style = MaterialTheme.typography.titleSmall)
                                Text(Fmt.range(w.start, w.end, s), style = MaterialTheme.typography.bodyMedium)
                            }
                            Pill(state, container = if (w.contains(now)) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                                content = if (w.contains(now)) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat("Sunrise", today.sunrise?.let { Fmt.time(it, s) } ?: "—")
                    Stat("Solar noon", today.solarNoon?.let { Fmt.time(it, s) } ?: "—")
                    Stat("Sunset", today.sunset?.let { Fmt.time(it, s) } ?: "—")
                }
                val wx = forecast.value?.let { Weather.nearest(it, p?.timeUsed ?: now) }
                if (p?.skyText != null) Text(p.skyText + (p.cloudPct?.let { " (${it.toInt()}% cloud)" } ?: ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else if (wx == null && forecast.error != null) Text("Sky forecast unavailable", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // best spot
        item {
            SpotterCard(container = MaterialTheme.colorScheme.surfaceContainerHigh) {
                SectionTitle("Best place to stand") {
                    if (p != null) Pill(
                        p.window?.let { if (it.kind == Sun.Kind.GOLDEN_MORNING) "Morning golden" else "Evening golden" } ?: "Custom time",
                    )
                }
                if (p == null) {
                    Text("Working it out…", style = MaterialTheme.typography.bodyMedium)
                } else if (top == null) {
                    Text("No workable spot for the current shot and lens.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        ScoreBadge(top.score, size = 56)
                        Column(Modifier.weight(1f)) {
                            Text(top.brief?.title ?: top.roadName ?: "Unnamed road", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${p.request.shot.label} · RWY ${top.runwayIdent} · ${Fmt.dist(top.subjectDistM, s)} to the action",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    top.brief?.let { SpotBriefBlock(it) } ?: Text(
                        "Face ${Fmt.bearing(top.lookBearing)}. The sun is at ${Fmt.bearing(top.sunAzimuth)}, " +
                            (if (Geo.angDiff(top.lookBearing, top.sunAzimuth) > 120) "behind you." else if (Geo.angDiff(top.lookBearing, top.sunAzimuth) < 60) "in front of you." else "off to the side."),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { openNavigation(ctx, top) }) { Text("Navigate") }
                        FilledTonalButton(onClick = { vm.focus.value = top.pos; goMap() }) { Text("On map") }
                        FilledTonalButton(onClick = goPlan) { Text("All spots") }
                    }
                    p.notes.firstOrNull()?.let { Note(it, warn = true) }
                }
                if (!roads.busy && roads.have < roads.total) {
                    Note("Road data covers ${roads.have} of ${roads.total} map tiles for this search radius, so some places to stand may be missing. Download the rest in Settings.")
                }
            }
        }

        // live
        item {
            SpotterCard(onClick = goLive) {
                SectionTitle("On approach now") {
                    IconButton(onClick = { vm.refreshTraffic() }, Modifier.size(32.dp)) { Icon(Icons.Default.Refresh, "Refresh", Modifier.size(18.dp)) }
                }
                val t = traffic.value
                val arrivals = t?.moves?.filter { it.kind == MovementKind.ARRIVAL }?.sortedBy { it.etaSec ?: Int.MAX_VALUE }.orEmpty()
                when {
                    t == null && traffic.error != null -> Text("Live traffic unavailable: ${traffic.error}", style = MaterialTheme.typography.bodyMedium)
                    t == null -> Text("Loading…", style = MaterialTheme.typography.bodyMedium)
                    arrivals.isEmpty() -> Text("No aircraft lined up on the runway paths right now (${t.aircraft.size} aircraft within 40 nm).", style = MaterialTheme.typography.bodyMedium)
                    else -> arrivals.take(3).forEach { m ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    "Updated ${Fmt.age(traffic.at, now)} · community ADS-B receivers, coverage can be patchy",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // weather
        item {
            val m = metar.value
            SpotterCard {
                SectionTitle("Airport weather")
                if (m == null) {
                    Text(metar.error ?: "Loading…", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Stat("Wind", (m.windDir?.let { "%03d°".format(it) } ?: "VRB") + " ${m.windKt} kt" + (m.gustKt?.let { " G$it" } ?: ""))
                        Stat("Visibility", m.visKm?.let { "%.0f km".format(it) } ?: "—")
                        Stat("Temp", m.tempC?.let { "%.0f °C".format(it) } ?: "—")
                    }
                    Text(m.raw, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Reported ${m.time?.let { Fmt.time(it, s) } ?: "—"} IST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
    }
}
