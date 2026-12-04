package dev.debarun.blrspotter.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.debarun.blrspotter.SpotterViewModel
import dev.debarun.blrspotter.core.Blr
import dev.debarun.blrspotter.core.Geo
import dev.debarun.blrspotter.core.LatLon
import dev.debarun.blrspotter.data.SavedSpot
import dev.debarun.blrspotter.ui.Fmt
import dev.debarun.blrspotter.ui.components.Note
import dev.debarun.blrspotter.ui.components.ChipRow
import dev.debarun.blrspotter.ui.components.ScoreBadge
import dev.debarun.blrspotter.ui.components.SpotterCard

@Composable
fun SavedScreen(vm: SpotterViewModel, pad: PaddingValues, goMap: () -> Unit, onBack: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    val plan by vm.planResult.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var editing by remember { mutableStateOf<SavedSpot?>(null) }
    var deleting by remember { mutableStateOf<SavedSpot?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding(), bottom = pad.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.statusBarsPadding().padding(top = 4.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text("Saved spots", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Places you have kept. Each one is re-scored for the shot, light and time set in Plan.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (saved.isEmpty()) {
            item { Note("Nothing saved yet. Tap Save on any spot in Plan to keep it here.") }
        }
        items(saved, key = { it.id }) { sp ->
            val pos = LatLon(sp.lat, sp.lon)
            val sc = plan?.savedScores?.get(sp.id)
            SpotterCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (sc != null) ScoreBadge(sc.score)
                    Column(Modifier.weight(1f)) {
                        Text(sp.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "%.5f, %.5f · ${Fmt.dist(Geo.distance(Blr.arp, pos), s)} ${Fmt.compass(Geo.bearing(Blr.arp, pos))} of the airport".format(sp.lat, sp.lon),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (sc != null && plan != null) {
                    Text(
                        "For ${plan!!.request.shot.label.lowercase()} on RWY ${sc.runwayIdent}: light ${sc.lightScore}, angle ${sc.angleScore}, size ${sc.sizeScore}.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else if (plan != null) {
                    Text("Too close to the action for this shot.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (sp.note.isNotBlank()) Text(sp.note, style = MaterialTheme.typography.bodySmall)
                Text("View over the airport wall, checked on site", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ChipRow(
                    listOf("", "ok", "blocked"), sp.view,
                    { when (it) { "ok" -> "View confirmed"; "blocked" -> "View blocked"; else -> "Not checked" } },
                    { vm.markView(sp.id, it) },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { openNavigation(ctx, sp.lat, sp.lon, sp.name) }, Modifier.weight(1f)) { Text("Navigate", maxLines = 1) }
                    FilledTonalButton(onClick = { vm.focus.value = pos; goMap() }, Modifier.weight(1f)) { Text("On map", maxLines = 1) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                    TextButton(onClick = { editing = sp }) { Text("Edit", maxLines = 1) }
                    TextButton(onClick = { deleting = sp }) { Text("Delete", maxLines = 1) }
                }
            }
        }
    }

    editing?.let { sp ->
        var name by remember(sp) { mutableStateOf(sp.name) }
        var note by remember(sp) { mutableStateOf(sp.note) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Edit spot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(note, { note = it }, label = { Text("Notes (parking, access, shade…)") })
                }
            },
            confirmButton = { TextButton(onClick = { vm.renameSpot(sp.id, name, note); editing = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }
    deleting?.let { sp ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${sp.name}?") },
            text = { Text("This removes it from your saved spots.") },
            confirmButton = { TextButton(onClick = { vm.deleteSpot(sp.id); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}
