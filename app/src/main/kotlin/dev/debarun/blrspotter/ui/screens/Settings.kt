package dev.debarun.blrspotter.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.HorizontalDivider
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

/** A titled block: a small label above one rounded surface that holds the rows. */
@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title.uppercase(), Modifier.padding(horizontal = 10.dp),
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
        )
        SpotterCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp), content = content)
    }
}

@Composable
private fun RowDivider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

@Composable
private fun Hint(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun ToggleRow(title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (sub != null) Hint(sub)
        }
        Switch(checked, onChange)
    }
}

@Composable
private fun <T> ChoiceRow(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Segmented(options, selected, label, onSelect)
    }
}

@Composable
private fun SliderRow(title: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, onChange: (Float) -> Unit, sub: String? = null) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(valueText, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, softWrap = false)
        }
        SpotterSlider(value, onChange, range, steps = steps)
        if (sub != null) Hint(sub)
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
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Row(Modifier.statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
            }
        }

        item {
            Section("Appearance") {
                ChoiceRow("Theme", ThemeMode.entries, s.theme, { it.label }, { t -> vm.update { it.copy(theme = t) } })
                RowDivider()
                ToggleRow("Match wallpaper colours", "Material You palette, Android 12 and later", s.dynamicColor) { v -> vm.update { it.copy(dynamicColor = v) } }
            }
        }

        item {
            Section("Units and time") {
                ToggleRow("24-hour clock", null, s.clock24) { v -> vm.update { it.copy(clock24 = v) } }
                RowDivider()
                ChoiceRow("Altitude", AltUnit.entries, s.altUnit, { it.label }, { u -> vm.update { it.copy(altUnit = u) } })
                RowDivider()
                ChoiceRow("Distance", DistUnit.entries, s.distUnit, { it.label }, { u -> vm.update { it.copy(distUnit = u) } })
            }
        }

        item {
            Section("Light") {
                Text("Golden hour ends when the sun is", style = MaterialTheme.typography.bodyLarge)
                ChipRow(listOf(4, 6, 8, 10), s.goldenTop, { "$it° up" }, { g -> vm.update { it.copy(goldenTop = g) } })
                Hint("It starts at 4° below the horizon. 6° is the usual photographic convention.")
            }
        }

        item {
            Section("Spot finder") {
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
                RowDivider()
                SliderRow(
                    "Keep-out distance", "${s.keepOutM} m", s.keepOutM.toFloat(), 150f..600f, 8,
                    { v -> vm.update { it.copy(keepOutM = (v / 50).roundToInt() * 50) } },
                    "Nothing closer than this to a runway or taxiway is suggested. The airport boundary is excluded too.",
                )
                RowDivider()
                SliderRow(
                    "Boundary wall height", if (s.wallFt == 0) "Ignore" else "${s.wallFt} ft", s.wallFt.toFloat(), 0f..25f, 24,
                    { v -> vm.update { it.copy(wallFt = v.roundToInt()) } },
                    "Spots are dropped or marked down when the wall would hide the aircraft. Flat ground is assumed.",
                )
            }
        }

        item {
            Section("Road data") {
                Text(
                    "${roads.have} of ${roads.total} map tiles stored",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Hint(roads.updatedMs?.let { "Updated ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it))}" } ?: "Built-in OpenStreetMap snapshot, 23 Nov 2026")
                if (roads.busy) {
                    LinearProgressIndicator(progress = { if (roads.todo == 0) 0f else roads.done / roads.todo.toFloat() }, Modifier.fillMaxWidth())
                    Hint("Downloading ${roads.done} of ${roads.todo}${if (roads.failed > 0) " · ${roads.failed} failed" else ""}")
                    OutlinedButton(onClick = { vm.cancelDownload() }, Modifier.fillMaxWidth()) { Text("Stop") }
                } else {
                    Button(onClick = { vm.downloadRoads() }, Modifier.fillMaxWidth()) { Text(if (roads.have < roads.total) "Download" else "Check for gaps") }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(onClick = { vm.downloadRoads(force = true) }, Modifier.weight(1f), enabled = roads.have > 0) { Text("Refresh all", maxLines = 1) }
                        OutlinedButton(onClick = { confirmRoads = true }, Modifier.weight(1f), enabled = roads.have > 0) { Text("Remove", maxLines = 1) }
                    }
                }
                roads.message?.let { Note(it) }
                Hint("Roads come from OpenStreetMap through the public Overpass servers, which can be slow or busy. Partial downloads are kept.")
            }
        }

        item {
            Section("Live data") {
                SliderRow(
                    "Calm wind below", "${s.calmKt} kt", s.calmKt.toFloat(), 1f..8f, 6, { v -> vm.update { it.copy(calmKt = v.roundToInt()) } },
                    "Below this the wind does not decide the runway, so the app says it is unsure instead of guessing.",
                )
                RowDivider()
                ToggleRow("Refresh aircraft automatically", "Only while Now or Map is open", s.autoRefresh) { v -> vm.update { it.copy(autoRefresh = v) } }
                Text("Refresh every", style = MaterialTheme.typography.bodyLarge)
                ChipRow(listOf(10, 15, 30, 60), s.pollSec, { "$it s" }, { v -> vm.update { it.copy(pollSec = v) } })
            }
        }

        item {
            Section("Map") {
                ChoiceRow("Style", MapStyle.entries, s.mapStyle, { it.label }, { m -> vm.update { it.copy(mapStyle = m) } })
                RowDivider()
                ToggleRow("Flight paths", "Approach and climb-out lines for the runway in use", s.showCorridors) { v -> vm.update { it.copy(showCorridors = v) } }
                ToggleRow("Sun ray", "Direction of the sun at the planned time", s.showSunRay) { v -> vm.update { it.copy(showSunRay = v) } }
                ToggleRow("Live aircraft", null, s.showTraffic) { v -> vm.update { it.copy(showTraffic = v) } }
            }
        }

        item {
            Section("App") {
                FilledTonalButton(onClick = onWelcome, Modifier.fillMaxWidth()) { Text("Show welcome again") }
                FilledTonalButton(onClick = onAbout, Modifier.fillMaxWidth()) { Text("About") }
                OutlinedButton(onClick = { confirmReset = true }, Modifier.fillMaxWidth()) { Text("Reset all settings") }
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
