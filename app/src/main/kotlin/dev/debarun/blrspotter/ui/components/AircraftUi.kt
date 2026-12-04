package dev.debarun.blrspotter.ui.components

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import dev.debarun.blrspotter.AircraftDetails
import dev.debarun.blrspotter.RouteStatus
import dev.debarun.blrspotter.SpotterViewModel
import dev.debarun.blrspotter.core.Aircraft
import java.util.Locale

private fun altText(ac: Aircraft): String {
    val a = ac.altFt
    return when {
        ac.onGround -> "On the ground"
        a == null -> "Altitude unknown"
        a >= 18_000 -> String.format(Locale.US, "FL%03d", a / 100)
        else -> String.format(Locale.US, "%,d ft", a)
    }
}

private fun vsText(ac: Aircraft): String? = ac.vsFpm?.takeIf { !ac.onGround && kotlin.math.abs(it) >= 64 }
    ?.let { String.format(Locale.US, "%+,d fpm", it) }

/** Search box for any aircraft by callsign, registration or Mode S hex. */
@Composable
fun AircraftSearchBar(vm: SpotterViewModel, modifier: Modifier = Modifier, onPicked: (Aircraft) -> Unit) {
    val st by vm.search.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    fun go() { keyboard?.hide(); vm.searchAircraft(text) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; if (it.isBlank()) vm.clearSearch() },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            placeholder = { Text("Find any aircraft: callsign, reg or hex") },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (text.isNotEmpty()) IconButton(onClick = { text = ""; vm.clearSearch() }) { Icon(Icons.Default.Close, "Clear") }
                    if (st.busy) CircularProgressIndicator(Modifier.padding(end = 12.dp).size(22.dp), strokeWidth = 2.dp)
                    else IconButton(onClick = { go() }) { Icon(Icons.Default.Search, "Search") }
                }
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { go() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        )
        if (st.results.isNotEmpty() || st.message != null) {
            SpotterCard(container = MaterialTheme.colorScheme.surfaceContainerHigh) {
                st.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                st.results.take(8).forEach { ac ->
                    Column(Modifier.fillMaxWidth().clickable { text = ""; onPicked(ac) }.padding(vertical = 6.dp)) {
                        Text(listOfNotNull(ac.callsign, ac.reg).joinToString(" · ").ifEmpty { ac.hex.uppercase() }, style = MaterialTheme.typography.titleSmall)
                        Text(
                            listOfNotNull(ac.desc ?: ac.type, altText(ac), ac.gsKt?.let { "%d kt".format(it.toInt()) }).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** Details of the tapped aircraft. */
@Composable
fun AircraftCard(
    ac: Aircraft, details: AircraftDetails?, following: Boolean,
    trail: dev.debarun.blrspotter.TrailState, onTrail: () -> Unit,
    expanded: Boolean, onExpandedChange: (Boolean) -> Unit,
    onFollow: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier,
) {
    SpotterCard(modifier.animateContentSize(), container = MaterialTheme.colorScheme.surfaceContainerHigh, opacity = 0.95f, contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)) {
        SizeHandle(expanded, onExpandedChange)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text(ac.callsign ?: ac.reg ?: ac.hex.uppercase(), style = MaterialTheme.typography.titleLarge)
                val info = details?.info
                val knownType = if (info?.typeName != null) listOfNotNull(info.manufacturer, info.typeName).joinToString(" ") else null
                val typeLine = listOfNotNull(knownType ?: ac.desc ?: ac.type ?: info?.icaoType, info?.registration ?: ac.reg).joinToString(" · ")
                if (typeLine.isNotEmpty()) Text(typeLine, style = MaterialTheme.typography.bodyMedium)
                if (expanded) (details?.route?.airline ?: details?.info?.owner)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Close") }
        }
        val scheduled = details?.route
        val route = scheduled ?: details?.guess
        if (route != null && (route.origin != null || route.destination != null)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${route.origin?.code ?: "?"}  →  ${route.destination?.code ?: "?"}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                if (route.estimated) Text("estimate", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (expanded) Text(
                listOfNotNull(route.origin?.city ?: route.origin?.name, route.destination?.city ?: route.destination?.name).joinToString(" to "),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (expanded) {
            val msg = when {
                details == null || details.loading -> "Looking up route…"
                details.routeStatus == RouteStatus.UNAVAILABLE -> "Route service not reachable. Tap ⟳ on the map to retry."
                details.routeStatus == RouteStatus.CONTRADICTS -> "The scheduled route doesn't match where this aircraft is going, so it is hidden."
                else -> "No schedule for this callsign. The airports show once the aircraft is climbing out or on approach."
            }
            Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (expanded) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(altText(ac))
            ac.gsKt?.let { Pill("%d kt".format(it.toInt())) }
            vsText(ac)?.let { Pill(it) }
            ac.track?.let { Pill("%03d°".format(it.toInt())) }
        }
        if (expanded && route != null) Text(
            when {
                route.estimated -> "No schedule for this callsign. Worked out from the aircraft's height, climb or descent and the nearest airport. A \"?\" means that end is not known."
                route.inferred -> "Schedule lists this pair the other way round. Direction taken from the aircraft's heading."
                else -> "Route comes from the airline schedule and may not match today's flight."
            },
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (following) Button(onClick = onFollow) { Text("Following") } else FilledTonalButton(onClick = onFollow) { Text("Follow") }
            if (trail.on) Button(onClick = onTrail) { Text("Hide trail") } else FilledTonalButton(onClick = onTrail) { Text("Show trail") }
            if (trail.busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
        trail.error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (trail.on && trail.points.isNotEmpty()) TrailLegend(expanded)
    }
}

/** Colour key for the trail: altitude from the ground up. */
@Composable
private fun TrailLegend(full: Boolean) {
    val colors = dev.debarun.blrspotter.core.Trail.stops.map { androidx.compose.ui.graphics.Color(it.second) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxWidth().height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(androidx.compose.ui.graphics.Brush.horizontalGradient(colors)),
        )
        if (full) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("ground", "10,000 ft", "25,000 ft", "40,000 ft").forEach {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (full) Text("Tracked path, coloured by altitude. Starts where the aircraft was first picked up; a dashed line is the part that was not tracked.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** One-line status of the live feed. Ticks every second on its own so the map is not redrawn for it. */
@Composable
fun WorldStatus(world: dev.debarun.blrspotter.WorldState, modifier: Modifier = Modifier) {
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val tick = androidx.compose.runtime.remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    androidx.compose.runtime.LaunchedEffect(owner) {
        // only while the app is on screen: a plain delay loop would keep waking the phone in the background
        owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) { tick.longValue = System.currentTimeMillis(); kotlinx.coroutines.delay(1000) }
        }
    }
    val nowMs = tick.longValue
    val at = world.at
    val ago = at?.let { ((nowMs - it.toEpochMilli()) / 1000).coerceAtLeast(0) }
    val text = when {
        world.error != null && at == null -> "Couldn't load aircraft. Tap ⟳ to retry."
        world.error != null -> "Update failed, showing ${ago}s old data. Tap ⟳ to retry."
        at == null -> "Loading aircraft…"
        else -> "%,d aircraft · %s · %ds ago".format(world.aircraft.size, world.source ?: "feed", ago) +
            (world.note?.let { " · $it" } ?: if (world.wide) " · zoom in for type and registration" else if (world.radiusNm >= 250) " · 250 nm around the centre" else "")
    }
    androidx.compose.material3.Surface(
        modifier, shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
    ) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The grab bar on top of the card. Drag it down to shrink the card, up to open it fully, or just tap it. */
@Composable
private fun SizeHandle(expanded: Boolean, onChange: (Boolean) -> Unit) {
    var drag by remember { mutableStateOf(0f) }
    Box(
        Modifier.fillMaxWidth().height(28.dp)
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onChange(!expanded) }
            .pointerInput(expanded) {
                detectVerticalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = { if (drag > 30f) onChange(false) else if (drag < -30f) onChange(true) },
                    onVerticalDrag = { _, dy -> drag += dy },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(width = 44.dp, height = 5.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)))
    }
}
