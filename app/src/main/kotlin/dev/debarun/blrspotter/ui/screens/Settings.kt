package dev.debarun.blrspotter.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.debarun.blrspotter.SpotterViewModel
import dev.debarun.blrspotter.core.Lens
import dev.debarun.blrspotter.data.AltUnit
import dev.debarun.blrspotter.data.DistUnit
import dev.debarun.blrspotter.data.MapStyle
import dev.debarun.blrspotter.data.ThemeMode
import dev.debarun.blrspotter.ui.components.ChipRow
import dev.debarun.blrspotter.ui.components.Note
import dev.debarun.blrspotter.ui.components.Segmented
import dev.debarun.blrspotter.ui.components.SpotterSlider
import dev.debarun.blrspotter.ui.components.SpotterCard
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    SpotterCard {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

@Composable
private fun ToggleRow(title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, onChange)
    }
}

@Composable
private fun SliderRow(title: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, onChange: (Float) -> Unit, sub: String? = null) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(valueText, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
        }
        SpotterSlider(value, onChange, range, steps = steps)
        if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SettingsScreen(vm: SpotterViewModel, onBack: () -> Unit, onAbout: () -> Unit, onWelcome: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val roads by vm.roads.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }
    var confirmRoads by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(Modifier.statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
            }
        }

        item {
            Group("Appearance") {
                Text("Theme", style = MaterialTheme.typography.bodyLarge)
                Segmented(ThemeMode.entries, s.theme, { it.label }, { t -> vm.update { it.copy(theme = t) } })
                ToggleRow("Match wallpaper colours", "Material You palette on Android 12 and later", s.dynamicColor) { v -> vm.update { it.copy(dynamicColor = v) } }
                ToggleRow("24-hour clock", null, s.clock24) { v -> vm.update { it.copy(clock24 = v) } }
                Text("Altitude", style = MaterialTheme.typography.bodyLarge)
                Segmented(AltUnit.entries, s.altUnit, { it.label }, { u -> vm.update { it.copy(altUnit = u) } })
                Text("Distance", style = MaterialTheme.typography.bodyLarge)
                Segmented(DistUnit.entries, s.distUnit, { it.label }, { u -> vm.update { it.copy(distUnit = u) } })
            }
        }

        item {
            Group("Camera") {
                Text("Lens preset (Galaxy S25 Ultra)", style = MaterialTheme.typography.bodyLarge)
                ChipRow(Lens.s25Ultra, Lens.s25Ultra.firstOrNull { abs(it.focalMm - s.lensMm) < 1.0 }, { it?.label ?: "" }, { l -> if (l != null) vm.update { it.copy(lensMm = l.focalMm.toFloat()) } })
                SliderRow(
                    "Focal length", "${s.lensMm.roundToInt()} mm", s.lensMm, 13f..600f, 0, { v -> vm.update { it.copy(lensMm = v.roundToInt().toFloat()) } },
                    "35 mm equivalent. Use this for another camera or an add-on lens. 2x and 10x on the phone are in-sensor crops, so they are softer than 1x, 3x and 5x.",
                )
                Text("Golden hour ends when the sun is", style = MaterialTheme.typography.bodyLarge)
                ChipRow(listOf(4, 6, 8, 10), s.goldenTop, { "$it° up" }, { g -> vm.update { it.copy(goldenTop = g) } })
                Text("It starts at 4° below the horizon. 6° is the usual photographic convention.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            Group("Spot finder") {
                SliderRow(
                    "Stand within", "${s.zoneM} m of the runways", s.zoneM.toFloat(), 500f..5000f, 17,
                    { v ->
                        val z = (v / 250).roundToInt() * 250
                        // map data must reach the runway ends (2 km from the centre) plus the zone
                        vm.update { it.copy(zoneM = z, radiusKm = ceil((2000 + z) / 1000.0).toInt().coerceIn(3, 10)) }
                        vm.reloadRoads()
                    },
                    "Only places this close to a runway are suggested. Wider means more choice but smaller aircraft.",
                )
                SliderRow(
                    "Keep-out from runways and taxiways", "${s.keepOutM} m", s.keepOutM.toFloat(), 150f..600f, 8,
                    { v -> vm.update { it.copy(keepOutM = (v / 50).roundToInt() * 50) } },
                    "Positions closer than this to the airfield are never suggested. The airport boundary is excluded too.",
                )
                SliderRow(
                    "Airport boundary wall", if (s.wallFt == 0) "Ignore" else "${s.wallFt} ft", s.wallFt.toFloat(), 0f..25f, 24,
                    { v -> vm.update { it.copy(wallFt = v.roundToInt()) } },
                    "Spots are dropped or marked down when the wall would hide the aircraft. Flat ground is assumed. Needs road data.",
                )
                Text("Road data", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${roads.have} of ${roads.total} map tiles stored" +
                        (roads.updatedMs?.let { " · updated ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it))}" } ?: " · built-in OpenStreetMap snapshot, 23 Nov 2026"),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (roads.busy) {
                    LinearProgressIndicator(progress = { if (roads.todo == 0) 0f else roads.done / roads.todo.toFloat() }, Modifier.fillMaxWidth())
                    Text("Downloading ${roads.done} of ${roads.todo}${if (roads.failed > 0) " · ${roads.failed} failed" else ""}", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { vm.cancelDownload() }) { Text("Stop") }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { vm.downloadRoads() }) { Text(if (roads.have < roads.total) "Download" else "Check for gaps") }
                        FilledTonalButton(onClick = { vm.downloadRoads(force = true) }, enabled = roads.have > 0) { Text("Refresh all") }
                        TextButton(onClick = { confirmRoads = true }, enabled = roads.have > 0) { Text("Remove") }
                    }
                }
                roads.message?.let { Note(it) }
                Text("Roads come from OpenStreetMap through the public Overpass servers, which can be slow or busy. Partial downloads are kept.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            Group("Runway direction and live data") {
                SliderRow(
                    "Calm wind below", "${s.calmKt} kt", s.calmKt.toFloat(), 1f..8f, 6, { v -> vm.update { it.copy(calmKt = v.roundToInt()) } },
                    "Below this the wind does not decide the runway, so the app says it is unsure instead of guessing.",
                )
                ToggleRow("Refresh live traffic automatically", "Only while Now, Map or Live is open", s.autoRefresh) { v -> vm.update { it.copy(autoRefresh = v) } }
                Text("Refresh every", style = MaterialTheme.typography.bodyLarge)
                ChipRow(listOf(10, 15, 30, 60), s.pollSec, { "$it s" }, { v -> vm.update { it.copy(pollSec = v) } })
            }
        }

        item {
            Group("Map") {
                Text("Style", style = MaterialTheme.typography.bodyLarge)
                Segmented(MapStyle.entries, s.mapStyle, { it.label }, { m -> vm.update { it.copy(mapStyle = m) } })
                ToggleRow("Flight paths", "Approach and climb-out lines for the runway in use", s.showCorridors) { v -> vm.update { it.copy(showCorridors = v) } }
                ToggleRow("Sun ray", "Direction of the sun at the planned time", s.showSunRay) { v -> vm.update { it.copy(showSunRay = v) } }
                ToggleRow("Live aircraft", null, s.showTraffic) { v -> vm.update { it.copy(showTraffic = v) } }
            }
        }

        item {
            Group("App") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(onClick = onWelcome) { Text("Show welcome again") }
                    FilledTonalButton(onClick = onAbout) { Text("About") }
                }
                OutlinedButton(onClick = { confirmReset = true }) { Text("Reset all settings") }
            }
        }
    }

    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text("Reset all settings?") },
        text = { Text("Your saved spots and downloaded road data are kept.") },
        confirmButton = { TextButton(onClick = { vm.resetAll(); confirmReset = false }) { Text("Reset") } },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
    )
    if (confirmRoads) AlertDialog(
        onDismissRequest = { confirmRoads = false },
        title = { Text("Remove road data?") },
        text = { Text("Spot suggestions fall back to open-ground positions until you download it again.") },
        confirmButton = { TextButton(onClick = { vm.clearRoads(); confirmRoads = false }) { Text("Remove") } },
        dismissButton = { TextButton(onClick = { confirmRoads = false }) { Text("Cancel") } },
    )
}
