package dev.debarun.blrspotter.ui.screens

import dev.debarun.blrspotter.ui.components.SpotBriefBlock
import dev.debarun.blrspotter.ui.components.SpotterSlider

import androidx.compose.animation.AnimatedVisibility
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.debarun.blrspotter.PlanResult
import dev.debarun.blrspotter.SpotterViewModel
import dev.debarun.blrspotter.core.AircraftClass
import dev.debarun.blrspotter.core.Geo
import dev.debarun.blrspotter.core.Lens
import dev.debarun.blrspotter.core.LightPref
import dev.debarun.blrspotter.core.ScoredSpot
import dev.debarun.blrspotter.core.Shot
import dev.debarun.blrspotter.core.Sun
import dev.debarun.blrspotter.data.FlowMode
import dev.debarun.blrspotter.data.Settings
import dev.debarun.blrspotter.data.SlotMode
import dev.debarun.blrspotter.ui.Fmt
import dev.debarun.blrspotter.ui.components.ChipRow
import dev.debarun.blrspotter.ui.components.MiniBar
import dev.debarun.blrspotter.ui.components.Note
import dev.debarun.blrspotter.ui.components.Pill
import dev.debarun.blrspotter.ui.components.ScoreBadge
import dev.debarun.blrspotter.ui.components.Segmented
import dev.debarun.blrspotter.ui.components.SectionTitle
import dev.debarun.blrspotter.ui.components.SpotterCard
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanScreen(vm: SpotterViewModel, pad: PaddingValues, goMap: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val input by vm.planInput.collectAsStateWithLifecycle()
    val plan by vm.planResult.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    var showProgress by remember { mutableStateOf(false) }
    LaunchedEffect(progress != null) {
        if (progress != null) { delay(250); showProgress = true } else showProgress = false
    }
    val saved by vm.saved.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var setupOpen by rememberSaveable { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf<ScoredSpot?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding(), bottom = pad.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(Modifier.statusBarsPadding().padding(top = 8.dp)) {
                Text("Plan a shoot", style = MaterialTheme.typography.headlineLarge)
                Text("Pick what you want to shoot, and when. Spots are ranked on light, angle and size in frame.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            SpotterCard {
                val runways = when {
                    s.sideNorth && s.sideSouth -> "Both runways"
                    s.sideNorth -> "North runway"
                    else -> "South runway"
                }
                Row(Modifier.fillMaxWidth().clickable { setupOpen = !setupOpen }, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Your shot", style = MaterialTheme.typography.titleMedium)
                        if (!setupOpen) {
                            Text(
                                Fmt.day(input.date) + " · " + input.slot.label + if (input.slot == SlotMode.CUSTOM) " " + Fmt.minutesOfDay(input.customMinutes, s) else "",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                "${s.shot.label} · ${s.light.label} · $runways · ${"%.0f".format(s.lensMm)} mm · ${s.aircraftClass.label}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    TextButton(onClick = { setupOpen = !setupOpen }) { Text(if (setupOpen) "Done" else "Edit") }
                }
                AnimatedVisibility(setupOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        SetupGroup("When") {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { pickDate = true }) {
                                    Icon(Icons.Default.DateRange, null, Modifier.padding(end = 6.dp))
                                    Text(Fmt.day(input.date))
                                }
                                if (input.date != LocalDate.now(dev.debarun.blrspotter.core.Blr.zone)) {
                                    TextButton(onClick = { vm.setDate(LocalDate.now(dev.debarun.blrspotter.core.Blr.zone)) }) { Text("Today") }
                                }
                            }
                            ChipRow(SlotMode.entries, input.slot, { it.label }, { vm.setSlot(it) })
                            if (input.slot == SlotMode.CUSTOM) {
                                Text("Time: ${Fmt.minutesOfDay(input.customMinutes, s)}", style = MaterialTheme.typography.bodyMedium)
                                SpotterSlider(
                                    value = input.customMinutes.toFloat(), onChange = { vm.setCustomMinutes((it / 5).toInt() * 5) },
                                    range = 240f..1260f,
                                )
                            }
                        }
                        HorizontalDivider()
                        SetupGroup("Runway") {
                            Label("Direction in use")
                            Segmented(FlowMode.entries, s.flowMode, { it.label }, { m -> vm.update { it.copy(flowMode = m) } })
                            plan?.let {
                                Text(
                                    "${it.flow.flow.label} · ${it.flow.source.label}${if (it.flowFromForecast) " (forecast)" else ""}. ${it.flow.note}.",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Label("Which runway")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = s.sideNorth, onClick = { if (!s.sideNorth || s.sideSouth) vm.update { it.copy(sideNorth = !it.sideNorth) } }, label = { Text("North 09L/27R") })
                                FilterChip(selected = s.sideSouth, onClick = { if (!s.sideSouth || s.sideNorth) vm.update { it.copy(sideSouth = !it.sideSouth) } }, label = { Text("South 09R/27L") })
                            }
                        }
                        HorizontalDivider()
                        SetupGroup("Shot") {
                            ChipRow(Shot.entries, s.shot, { it.label }, { sh -> vm.update { it.copy(shot = sh) } })
                            Text(s.shot.blurb, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Label("Light")
                            Segmented(LightPref.entries, s.light, { it.label }, { l -> vm.update { it.copy(light = l) } })
                            Text(s.light.blurb, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                        SetupGroup("Lens and aircraft") {
                            Label("Aircraft")
                            ChipRow(
                                listOf(AircraftClass.NARROWBODY, AircraftClass.WIDEBODY, AircraftClass.REGIONAL), s.aircraftClass,
                                { it.label }, { c -> vm.update { it.copy(aircraftClass = c) } },
                            )
                            Label("Lens")
                            ChipRow(
                                Lens.presets, Lens.presets.firstOrNull { abs(it.focalMm - s.lensMm) < 1.0 },
                                { it?.label ?: "" }, { l -> if (l != null) vm.update { it.copy(lensMm = l.focalMm.toFloat()) } },
                            )
                            val lens = Lens("c", s.lensMm.toDouble())
                            Text("${"%.0f".format(s.lensMm)} mm full-frame equivalent · %.0f° wide. On APS-C multiply your lens by 1.5 (Canon 1.6).".format(lens.hfovDeg), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        progress?.takeIf { showProgress }?.let { pr ->
            item {
                SpotterCard {
                    Text(pr.label, style = MaterialTheme.typography.titleSmall)
                    LinearProgressIndicator(progress = { pr.fraction }, Modifier.fillMaxWidth())
                    pr.done.takeLast(4).forEach {
                        Text("✓ $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        val p: PlanResult? = plan
        if (p == null) {
            item { Text("Working it out…", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(8.dp)) }
        } else {
            item { Summary(p, s) }
            if (p.spots.isNotEmpty()) {
                item {
                    SectionTitle("Best places to stand", trailing = {
                        Text("${p.spots.size} spots", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    })
                }
            }
            spotItems(p, s, ctx, vm, goMap) { saving = it }
        }
    }

    if (pickDate) {
        val st = rememberDatePickerState(initialSelectedDateMillis = input.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let { vm.setDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    pickDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("Cancel") } },
        ) { DatePicker(state = st) }
    }

    saving?.let { sp ->
        var name by remember(sp) { mutableStateOf(sp.roadName ?: "Photo spot") }
        AlertDialog(
            onDismissRequest = { saving = null },
            title = { Text("Save this spot") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = { TextButton(onClick = { vm.saveSpot(name, sp.pos); saving = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { saving = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Label(t: String) = Text(t, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun SetupGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

@Composable
private fun Summary(p: PlanResult, s: Settings) {
    var more by rememberSaveable { mutableStateOf(false) }
    SpotterCard(container = MaterialTheme.colorScheme.surfaceContainerHigh) {
        val title = when (p.window?.kind) {
            Sun.Kind.GOLDEN_MORNING -> "Morning golden hour"
            Sun.Kind.GOLDEN_EVENING -> "Evening golden hour"
            else -> "Custom time"
        }
        Text("$title · ${Fmt.day(p.date)}", style = MaterialTheme.typography.titleLarge)
        Text(
            (p.window?.let { Fmt.range(it.start, it.end, s) } ?: Fmt.time(p.timeUsed, s)) + " IST",
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(p.flow.flow.label)
            Pill("${p.lightLabel} · sun ${Fmt.bearing(p.sun.azimuth)}")
        }
        if (p.skyText != null) Text(p.skyText + (p.cloudPct?.let { " (${it.toInt()}%)" } ?: ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // warnings stay visible; the standing explanation sits behind a toggle
        val (info, warn) = p.notes.partition { it.startsWith("Views assume") }
        warn.forEach { Note(it, warn = true) }
        if (info.isNotEmpty() || p.usingRoads) {
            Row(Modifier.fillMaxWidth().clickable { more = !more }, verticalAlignment = Alignment.CenterVertically) {
                Text("How these were picked", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Icon(Icons.Default.KeyboardArrowDown, null, Modifier.rotate(if (more) 180f else 0f), tint = MaterialTheme.colorScheme.primary)
            }
            AnimatedVisibility(more) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (p.usingRoads) Text("${p.candidateCount} public-road positions checked within ${s.zoneM} m of the runways.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    info.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.spotItems(
    p: PlanResult, s: Settings,
    ctx: android.content.Context, vm: SpotterViewModel, goMap: () -> Unit, onSave: (ScoredSpot) -> Unit,
) {
    itemsIndexed(p.spots) { idx, sp ->
        SpotCard(idx + 1, sp, s, ctx, onMap = { vm.focus.value = sp.pos; goMap() }, onSave = { onSave(sp) })
    }
}

/** The top spot opens with full directions; the rest show one line and open on tap. */
@Composable
private fun SpotCard(rank: Int, sp: ScoredSpot, s: Settings, ctx: android.content.Context, onMap: () -> Unit, onSave: () -> Unit) {
    var open by rememberSaveable(sp.pos.lat, sp.pos.lon) { mutableStateOf(rank == 1) }
    SpotterCard(
        onClick = { open = !open },
        container = if (rank == 1) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ScoreBadge(sp.score)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (rank == 1) Text("BEST MATCH", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("$rank. ${sp.brief?.title ?: sp.roadName ?: "Unnamed road"}", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${sp.side.label} · RWY ${sp.runwayIdent} · ${Fmt.dist(sp.subjectDistM, s)} to the action",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Default.KeyboardArrowDown, if (open) "Collapse" else "Expand", Modifier.rotate(if (open) 180f else 0f), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!open) {
            sp.brief?.let { Text(it.where, maxLines = 2, style = MaterialTheme.typography.bodyMedium) }
        }
        AnimatedVisibility(open) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!sp.publicRoad || sp.viewConfirmed || sp.viewPct < 100) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!sp.publicRoad) Pill("Check access")
                        if (sp.viewConfirmed) Pill("View confirmed") else if (sp.viewPct < 100) Pill("~${sp.viewPct}% above the wall")
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    MiniBar("Light", sp.lightScore, Modifier.weight(1f))
                    MiniBar("Angle", sp.angleScore, Modifier.weight(1f))
                    MiniBar("Size", sp.sizeScore, Modifier.weight(1f))
                }
                HorizontalDivider()
                val rel = Geo.angDiff(sp.lookBearing, sp.sunAzimuth)
                if (sp.brief != null) SpotBriefBlock(sp.brief!!) else Text(
                    "Face ${Fmt.bearing(sp.lookBearing)}. Sun ${if (rel > 120) "behind you" else if (rel < 60) "in front of you" else "to the side"}. " +
                        "Aircraft fills about ${sp.fillPct}% of the frame, seen ${"%.0f".format(sp.aspectDeg)}° off the nose.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (sp.brief == null) Text(
                    when {
                        sp.subjectAlongM < 0 -> "Catch it ${Fmt.dist(-sp.subjectAlongM, s)} before the threshold, ${"%.0f".format(sp.elevationDeg)}° above the horizon."
                        sp.subjectAlongM <= 4000 -> "Catch it ${Fmt.dist(sp.subjectAlongM, s)} down the runway from the ${sp.runwayIdent} end."
                        else -> "Catch it ${Fmt.dist(sp.subjectAlongM - 4000, s)} past the far end, ${"%.0f".format(sp.elevationDeg)}° above the horizon."
                    },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { openNavigation(ctx, sp) }) { Text("Navigate") }
                    FilledTonalButton(onClick = onMap) { Text("On map") }
                    TextButton(onClick = onSave) { Text("Save") }
                }
            }
        }
    }
}
