package dev.debarun.blrspotter.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.debarun.blrspotter.R
import dev.debarun.blrspotter.SpotterViewModel
import dev.debarun.blrspotter.core.Shot
import dev.debarun.blrspotter.ui.components.AppIcons
import dev.debarun.blrspotter.ui.components.FoldCard
import dev.debarun.blrspotter.ui.components.IconBadge
import dev.debarun.blrspotter.ui.components.brandBrush
import kotlinx.coroutines.launch

private const val PAGES = 4

@Composable
fun WelcomeScreen(vm: SpotterViewModel, onDone: () -> Unit) {
    val pager = rememberPagerState(pageCount = { PAGES })
    val scope = rememberCoroutineScope()
    val roads by vm.roads.collectAsStateWithLifecycle()
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    val dim = MaterialTheme.colorScheme.onSurfaceVariant

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.app_logo), null, Modifier.size(30.dp))
                Spacer(Modifier.width(10.dp))
                Text("BLR Spotter", style = MaterialTheme.typography.titleMedium.copy(brush = brandBrush()))
            }
            if (pager.currentPage < PAGES - 1) TextButton(onClick = { scope.launch { pager.animateScrollToPage(PAGES - 1) } }) { Text("Skip") }
            else Spacer(Modifier.height(48.dp))
        }
        HorizontalPager(pager, Modifier.weight(1f)) { page ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (page) {
                    0 -> {
                        IconBadge(AppIcons.SunLine, size = 96.dp)
                        Text("Where to stand at BLR", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        Text(
                            "Pick the shot you want. The app tells you which side of the airport to stand on, and whether the light will be there.",
                            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = dim,
                        )
                        Spacer(Modifier.height(4.dp))
                        FoldCard(AppIcons.Flight, "Runway in use", summary = "East (09) or west (27), from live traffic and wind", startOpen = true) {
                            Text(
                                "Aircraft land and take off into the wind. East flow means they head east, so a nose-on shot wants the morning sun behind you. West flow is the reverse, with the evening sun.",
                                style = MaterialTheme.typography.bodyMedium, color = dim,
                            )
                        }
                        FoldCard(AppIcons.SunLine, "Light", summary = "Sun and cloud, from the airport report") {
                            Text(
                                "Golden hour counts only if the airport's cloud report lets the sun through. Overcast, rain and midday sun are called out too, because they make good pictures as well.",
                                style = MaterialTheme.typography.bodyMedium, color = dim,
                            )
                        }
                        FoldCard(AppIcons.Crosshair, "Spots", summary = "Public roads around the airport, ranked") {
                            Text(
                                "Only roads outside the airport boundary. Each is scored for your shot and lens.",
                                style = MaterialTheme.typography.bodyMedium, color = dim,
                            )
                        }
                    }
                    1 -> {
                        IconBadge(AppIcons.Camera, size = 96.dp)
                        Text("Pick your shot", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        Text(
                            "Each spot is scored on light, viewing angle and how big the aircraft is in your frame.",
                            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = dim,
                        )
                        Spacer(Modifier.height(4.dp))
                        Shot.entries.forEach {
                            FoldCard(AppIcons.NavPlan.line, it.label) {
                                Text(it.blurb + ".", style = MaterialTheme.typography.bodyMedium, color = dim)
                            }
                        }
                    }
                    2 -> {
                        IconBadge(AppIcons.Radar, size = 96.dp)
                        Text("See what is flying", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        Text(
                            "Live aircraft on the map, and the next arrivals on the home screen.",
                            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = dim,
                        )
                        Spacer(Modifier.height(4.dp))
                        FoldCard(AppIcons.Flight, "Tap an aircraft", summary = "Type, registration, route, altitude, speed") {
                            Text("Turn on its trail to see the path it flew. Search by callsign or registration.", style = MaterialTheme.typography.bodyMedium, color = dim)
                        }
                        FoldCard(AppIcons.Radar, "Where the data comes from", summary = "Community receivers, so gaps happen") {
                            Text(
                                "Positions come from volunteer ADS-B receivers. Some aircraft are missing, and routes come from schedules, so a few will not match the real flight.",
                                style = MaterialTheme.typography.bodyMedium, color = dim,
                            )
                        }
                    }
                    else -> {
                        IconBadge(AppIcons.Pin, size = 96.dp)
                        Text("Set up", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        Text("Both optional. You can do them later in Settings.", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = dim)
                        Spacer(Modifier.height(6.dp))
                        FoldCard(
                            AppIcons.Download, "Road data",
                            summary = if (roads.busy) "Downloading ${roads.done} of ${roads.todo}" else if (roads.total > 0 && roads.have == roads.total) "Ready" else "Optional, 10 to 20 MB",
                        ) {
                            Text(
                                "Roads within about 10 km of the airport are built in. Download more if you search a wider area. It can take a few minutes.",
                                style = MaterialTheme.typography.bodyMedium, color = dim,
                            )
                            if (roads.busy) {
                                LinearProgressIndicator(progress = { if (roads.todo == 0) 0f else roads.done / roads.todo.toFloat() }, Modifier.fillMaxWidth())
                            } else if (roads.total > 0 && roads.have == roads.total) {
                                Text("Road data is ready.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            } else {
                                FilledTonalButton(onClick = { vm.downloadRoads() }) { Text("Download now") }
                            }
                            roads.message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                        FoldCard(AppIcons.Pin, "Location", summary = "Your position on the map") {
                            Text("Used only on your phone. Nothing is sent anywhere.", style = MaterialTheme.typography.bodyMedium, color = dim)
                            FilledTonalButton(onClick = { askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }) { Text("Allow location") }
                        }
                        FoldCard(
                            AppIcons.Shield, "Stay safe", summary = "Airport photography can be restricted",
                            container = MaterialTheme.colorScheme.tertiaryContainer, accent = MaterialTheme.colorScheme.onTertiaryContainer,
                        ) {
                            Text(
                                "Stay on public land. Follow airport security. No drones near airports.",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(PAGES) { i ->
                    Box(
                        Modifier.size(if (i == pager.currentPage) 22.dp else 8.dp, 8.dp).clip(CircleShape)
                            .background(if (i == pager.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    )
                }
            }
            if (pager.currentPage < PAGES - 1) {
                Button(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }) { Text("Next") }
            } else {
                Button(onClick = { vm.finishOnboarding(); onDone() }) { Text("Get started") }
            }
        }
    }
}
