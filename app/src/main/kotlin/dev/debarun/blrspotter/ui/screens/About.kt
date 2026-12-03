package dev.debarun.blrspotter.ui.screens

import dev.debarun.blrspotter.ui.components.glassEdge
import dev.debarun.blrspotter.ui.components.brandBrush
import dev.debarun.blrspotter.R
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.debarun.blrspotter.ui.components.AppIcons
import dev.debarun.blrspotter.ui.components.SpotterCard

private data class Source(val name: String, val use: String, val licence: String)

private val sources = listOf(
    Source("OpenStreetMap", "Roads, runways and the airport boundary", "ODbL, © OpenStreetMap contributors"),
    Source("Overpass API", "Serves updated OpenStreetMap road data. A snapshot of the airport area (23 Nov 2026) is built in", "Public servers, fair use. © OpenStreetMap contributors, ODbL"),
    Source("adsb.lol", "Live aircraft positions (ADS-B)", "ODbL, community receivers"),
    Source("NOAA Aviation Weather Center", "Airport weather report (METAR) for VOBL", "US government data"),
    Source("Open-Meteo", "Wind and cloud forecast", "CC BY 4.0"),
    Source("OpenStreetMap tiles", "Map background, recoloured on the device for dark mode", "ODbL, © OpenStreetMap contributors"),
    Source("osmdroid", "Map engine", "Apache 2.0"),
    Source("AndroidX, Jetpack Compose, Material 3", "App framework and interface", "Apache 2.0"),
)

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val version = remember(ctx) {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "dev"
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(Modifier.statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text("About", style = MaterialTheme.typography.headlineMedium)
            }
        }
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val logoShape = RoundedCornerShape(28.dp)
                Box(
                    Modifier.clip(logoShape).background(Color.White.copy(alpha = 0.92f)).border(1.dp, glassEdge(), logoShape).padding(horizontal = 20.dp, vertical = 8.dp),
                ) { Image(painterResource(R.drawable.blr_logo), "Kempegowda International Airport Bengaluru logo", Modifier.height(150.dp)) }
                Text("BLR Spotter", style = MaterialTheme.typography.headlineMedium.copy(brush = brandBrush()))
                Text("Version $version", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Find the side of Bengaluru airport to stand on for the aircraft and the light you want.",
                    style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                )
                Text(
                    "Unofficial app. The airport name and logo belong to Bangalore International Airport Limited and are used here only to identify the airport.",
                    style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            SpotterCard {
                Text("How it works", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text("Light. The sun's position is calculated on the phone for any date and time. Golden hour runs from 4° below the horizon to the elevation you choose.", style = MaterialTheme.typography.bodyMedium)
                Text("Runway direction. Both runways run east to west and aircraft take off and land into the wind, so traffic flows either east (RWY 09) or west (RWY 27). The app reads live ADS-B traffic first, then the airport weather report, then the wind forecast for later times. It does not assume a fixed 12-hour pattern, and ATC has the final say.", style = MaterialTheme.typography.bodyMedium)
                Text("Spots. Public roads from OpenStreetMap, outside the airport boundary, are scored for each shot on three things: whether the sun lights the aircraft the way you asked, the angle you see it from, and how big it is in frame with your lens.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            SpotterCard(container = MaterialTheme.colorScheme.tertiaryContainer) {
                Text("Before you go", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                Text(
                    "Photography near airports can be restricted. Stay on public land, follow instructions from airport security and police, and never fly a drone near an airport. " +
                        "Ground height, walls, trees and fences are not known to the app, so check every spot on site. Do not block roads or farm access.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
        item {
            SpotterCard {
                Text("Data sources", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                sources.forEach {
                    Column {
                        Text(it.name, style = MaterialTheme.typography.titleSmall)
                        Text("${it.use} · ${it.licence}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    "Runway thresholds are published airport coordinates. Aircraft dimensions are approximate manufacturer figures.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Text(
                "A personal project. Not for navigation or flight operations, and not affiliated with BIAL, AAI or any airline.",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
