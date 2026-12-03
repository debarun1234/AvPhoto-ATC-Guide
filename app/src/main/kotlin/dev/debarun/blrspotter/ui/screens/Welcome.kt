package dev.debarun.blrspotter.ui.screens

import dev.debarun.blrspotter.ui.components.brandBrush
import dev.debarun.blrspotter.R
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.Image
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.debarun.blrspotter.SpotterViewModel
import dev.debarun.blrspotter.core.Flow
import dev.debarun.blrspotter.core.Shot
import dev.debarun.blrspotter.ui.components.AzArc
import dev.debarun.blrspotter.ui.components.Note
import dev.debarun.blrspotter.ui.components.SpotterCard
import dev.debarun.blrspotter.ui.components.SunDial
import kotlinx.coroutines.launch

private const val PAGES = 4

@Composable
fun WelcomeScreen(vm: SpotterViewModel, onDone: () -> Unit) {
    val pager = rememberPagerState(pageCount = { PAGES })
    val scope = rememberCoroutineScope()
    val roads by vm.roads.collectAsStateWithLifecycle()
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.blr_mark), null, Modifier.height(26.dp).aspectRatio(453f / 390f))
                Spacer(Modifier.width(10.dp))
                Text("BLR Spotter", style = MaterialTheme.typography.titleMedium.copy(brush = brandBrush()))
            }
            if (pager.currentPage < PAGES - 1) TextButton(onClick = { scope.launch { pager.animateScrollToPage(PAGES - 1) } }) { Text("Skip") }
            else Spacer(Modifier.height(48.dp))
        }
        HorizontalPager(pager, Modifier.weight(1f)) { page ->
            Column(Modifier.fillMaxSize().padding(horizontal = 24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                when (page) {
                    0 -> {
                        SunDial(
                            flow = Flow.EAST, sunAz = 112.0, sunEl = 4.0,
                            goldenMorning = AzArc(108.0, 114.0), goldenEvening = AzArc(247.0, 253.0), standBearing = 275.0,
                            modifier = Modifier.fillMaxWidth(0.8f),
                        )
                        Spacer(Modifier.height(16.dp))
                        Text("Shoot BLR in the best light", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Tell the app what you want to photograph. It works out which side of Bengaluru airport to stand on, and when.",
                            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    1 -> {
                        Text("Wind picks the runway", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Both runways run east to west. Aircraft take off and land into the wind, so traffic flows east (RWY 09) or west (RWY 27). " +
                                "That decides which end the aircraft come from, and which side of the sky the sun must be on.",
                            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        SpotterCard {
                            Text("East flow", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text("Aircraft head east, so a nose-on shot wants the morning sun behind you.", style = MaterialTheme.typography.bodyMedium)
                            Text("West flow", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text("Aircraft head west, so a nose-on shot wants the evening sun behind you.", style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "The app reads live traffic and the airport weather report to tell which one is running, and the forecast for later in the week.",
                            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    2 -> {
                        Text("Pick the shot", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Shot.entries.forEach {
                                SpotterCard {
                                    Text(it.label, style = MaterialTheme.typography.titleMedium)
                                    Text(it.blurb, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Each place is scored on light, angle and size in frame for your lens. Galaxy S25 Ultra lenses are built in.",
                            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    else -> {
                        Text("Set up", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        SpotterCard {
                            Text("Road data", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Downloads public roads around the airport from OpenStreetMap, so suggestions are real places you can stand. About 10 to 20 MB. It can take a few minutes because the public servers are busy.",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (roads.busy) {
                                LinearProgressIndicator(progress = { if (roads.todo == 0) 0f else roads.done / roads.todo.toFloat() }, Modifier.fillMaxWidth())
                                Text("Downloading ${roads.done} of ${roads.todo}", style = MaterialTheme.typography.bodySmall)
                            } else if (roads.total > 0 && roads.have == roads.total) {
                                Text("Road data is ready.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            } else {
                                FilledTonalButton(onClick = { vm.downloadRoads() }) { Text("Download now") }
                            }
                            roads.message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                        Spacer(Modifier.height(12.dp))
                        SpotterCard {
                            Text("Location (optional)", style = MaterialTheme.typography.titleMedium)
                            Text("Shows where you are on the map. Nothing is sent anywhere.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FilledTonalButton(onClick = { askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }) { Text("Allow location") }
                        }
                        Spacer(Modifier.height(12.dp))
                        Note("Photography near airports can be restricted. Stay on public land, follow airport security instructions, and never fly a drone near an airport.", warn = true)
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
