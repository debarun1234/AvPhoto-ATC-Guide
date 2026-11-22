package dev.debarun.blrspotter.ui.screens

import androidx.compose.foundation.layout.Arrangement
import dev.debarun.blrspotter.core.RouteInfo
import androidx.compose.runtime.produceState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.debarun.blrspotter.SpotterViewModel
import dev.debarun.blrspotter.core.AircraftClass
import dev.debarun.blrspotter.core.AircraftDb
import dev.debarun.blrspotter.core.Movement
import dev.debarun.blrspotter.core.MovementKind
import dev.debarun.blrspotter.data.Settings
import dev.debarun.blrspotter.ui.Fmt
import dev.debarun.blrspotter.ui.components.AppIcons
import dev.debarun.blrspotter.ui.components.ChipRow
import dev.debarun.blrspotter.ui.components.Note
import dev.debarun.blrspotter.ui.components.Pill
import dev.debarun.blrspotter.ui.components.Segmented
import dev.debarun.blrspotter.ui.components.SpotterCard
import dev.debarun.blrspotter.ui.components.TrafficPolling

private enum class Board(val label: String) { ARR("Arrivals"), DEP("Departures") }

@Composable
fun LiveScreen(vm: SpotterViewModel, pad: PaddingValues) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val traffic by vm.traffic.collectAsStateWithLifecycle()
    val flowNow by vm.flowNow.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    TrafficPolling(vm, s)
    var board by rememberSaveable { mutableStateOf(Board.ARR) }
    var cls by rememberSaveable { mutableStateOf<AircraftClass?>(null) }

    val snap = traffic.value
    val kind = if (board == Board.ARR) MovementKind.ARRIVAL else MovementKind.DEPARTURE
    val moves = snap?.moves.orEmpty()
        .filter { it.kind == kind && (cls == null || it.cls == cls) }
        .let { l -> if (kind == MovementKind.ARRIVAL) l.sortedBy { it.etaSec ?: Int.MAX_VALUE } else l.sortedBy { it.alongM } }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding(), bottom = pad.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.statusBarsPadding().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Live traffic", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "${flowNow.flow.label} · updated ${Fmt.age(traffic.at, now)}",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { vm.refreshTraffic() }) { Icon(Icons.Default.Refresh, "Refresh") }
            }
        }
        item { Segmented(Board.entries, board, { it.label }, { board = it }) }
        item {
            ChipRow(
                listOf<AircraftClass?>(null) + AircraftClass.entries, cls,
                { it?.label ?: "All types" }, { cls = it },
            )
        }
        if (snap == null) {
            item {
                Note(traffic.error?.let { "Live traffic could not be loaded ($it). Check your connection." } ?: "Loading live traffic…", warn = traffic.error != null)
            }
        } else if (moves.isEmpty()) {
            item {
                Note(
                    if (kind == MovementKind.ARRIVAL) "No arrivals are lined up on the runway paths right now."
                    else "No departures are climbing out on the runway paths right now.",
                )
            }
        } else {
            items(moves, key = { it.ac.hex }) { m ->
                val route by produceState<RouteInfo?>(null, m.ac.callsign) {
                    // an arrival here lands at BLR and a departure leaves from it; anything else is a stale schedule
                    value = vm.routeLookup(m.ac)?.takeIf {
                        val end = if (m.kind == MovementKind.ARRIVAL) it.destination else it.origin
                        end?.icao == "VOBL" || end?.iata == "BLR"
                    }
                }
                MovementCard(m, s, wanted = m.cls == s.aircraftClass, route = route)
            }
        }
        item {
            Text(
                "Source: adsb.lol community ADS-B network. Only aircraft transmitting ADS-B and heard by nearby receivers appear, so some traffic will be missing. " +
                    "Arrivals and departures are inferred from position, track and climb rate, not from schedules. Heights are barometric, relative to field elevation.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun MovementCard(m: Movement, s: Settings, wanted: Boolean, route: RouteInfo?) {
    val spec = AircraftDb.lookup(m.ac.type)
    SpotterCard(
        Modifier.fillMaxWidth(),
        container = if (wanted) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                AppIcons.Flight, null, Modifier.size(26.dp),
                tint = if (m.kind == MovementKind.ARRIVAL) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
            )
            Column(Modifier.weight(1f)) {
                Text(m.ac.callsign ?: m.ac.reg ?: m.ac.hex.uppercase(), style = MaterialTheme.typography.titleMedium)
                Text(
                    listOfNotNull(spec?.name ?: m.ac.desc ?: m.ac.type, m.ac.reg).joinToString(" · ").ifBlank { "Unknown type" },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (m.kind == MovementKind.ARRIVAL) {
                    Text(m.etaSec?.let { Fmt.duration(it.toLong()) } ?: "On runway", style = MaterialTheme.typography.titleMedium)
                    Text("to threshold", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(Fmt.dist((m.alongM - 4000).coerceAtLeast(0.0), s), style = MaterialTheme.typography.titleMedium)
                    Text("past the end", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (route != null && (route.origin != null || route.destination != null)) {
            Text(
                "${route.origin?.code ?: "?"} → ${route.destination?.code ?: "?"}" + (route.airline?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary,
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("RWY ${m.runwayIdent}")
            Pill(Fmt.alt(m.altAglFt, s) + " AGL")
            m.ac.gsKt?.let { Pill("${it.toInt()} kt") }
            m.ac.vsFpm?.let { Pill("${if (it > 0) "+" else ""}$it fpm") }
            if (wanted) Pill("Your type", container = MaterialTheme.colorScheme.primaryContainer, content = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
