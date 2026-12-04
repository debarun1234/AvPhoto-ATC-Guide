package dev.debarun.blrspotter.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.debarun.blrspotter.R
import dev.debarun.blrspotter.ui.components.AppIcons
import dev.debarun.blrspotter.ui.components.FoldCard
import dev.debarun.blrspotter.ui.components.SpotterCard
import dev.debarun.blrspotter.ui.components.brandBrush

private data class Source(val name: String, val use: String, val licence: String)

private val sources = listOf(
    Source("OpenStreetMap", "Roads, runways and the airport boundary", "ODbL, © OpenStreetMap contributors"),
    Source("Overpass API", "Serves updated OpenStreetMap road data. A snapshot of the airport area (23 Nov 2026) is built in", "Public servers, fair use. © OpenStreetMap contributors, ODbL"),
    Source("adsb.lol", "Live aircraft positions (ADS-B)", "ODbL, community receivers"),
    Source("adsb.fi", "Backup source for live aircraft", "Open data, fair use"),
    Source("OpenSky Network", "Flight trails and zoomed-out traffic", "Free community API, fair use"),
    Source("adsbdb.com", "Aircraft registry details and scheduled routes", "Free API, fair use"),
    Source("NOAA Aviation Weather Center", "Airport weather report (METAR) and forecast (TAF) for VOBL", "US government data"),
    Source("Open-Meteo", "Wind and cloud forecast", "CC BY 4.0"),
    Source("OpenStreetMap tiles", "Map background, recoloured on the device for dark mode", "ODbL, © OpenStreetMap contributors"),
    Source("osmdroid", "Map engine", "Apache 2.0"),
    Source("AndroidX, Jetpack Compose, Material 3", "App framework and interface", "Apache 2.0"),
)

@Composable
fun AboutScreen(onBack: () -> Unit, onPrivacy: () -> Unit, onTerms: () -> Unit) {
    val ctx = LocalContext.current
    val version = remember(ctx) {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "dev"
    }
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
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
        // the app
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Image(painterResource(R.drawable.app_logo), "BLR Spotter logo", Modifier.size(88.dp))
                Text("BLR Spotter", style = MaterialTheme.typography.headlineMedium.copy(brush = brandBrush()))
                Text("Version $version", style = MaterialTheme.typography.bodyMedium, color = dim)
                Text(
                    "Which side of Bengaluru airport to stand on, for the shot and the light you want.",
                    style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                )
                Text(
                    "Independent app. Not affiliated with any airport operator or airline.",
                    style = MaterialTheme.typography.bodySmall, color = dim, textAlign = TextAlign.Center,
                )
            }
        }
        // the maker
        item {
            SpotterCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("MADE BY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Image(
                        painterResource(R.drawable.maker_photo), "Debarun Ghosh with his camera",
                        Modifier.size(128.dp).clip(CircleShape).border(2.5.dp, brandBrush(), CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                    Text("Debarun Ghosh", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(AppIcons.Camera, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Canon EOS R6 Mark III", style = MaterialTheme.typography.bodyLarge)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(AppIcons.Flight, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Aviation enthusiast from Bangalore", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        item {
            FoldCard(AppIcons.Person, "Why I built this", summary = "A tool for my own shots at BLR", startOpen = true) {
                Text(
                    "I photograph aircraft at Bengaluru airport with a Canon DSLR. At an airport, the picture is largely decided before you press the shutter, by where you choose to stand.",
                    style = MaterialTheme.typography.bodyMedium, color = dim,
                )
                Text(
                    "The runway in use changes with the wind, so the aircraft do not always approach from the same side. The sun also has to light them from the right direction. Guessing both wastes the best light of the day.",
                    style = MaterialTheme.typography.bodyMedium, color = dim,
                )
                Text(
                    "I built BLR Spotter to answer those questions before I leave home: which way the aircraft will be flying, what the light will be like, and which public road gives the shot I want.",
                    style = MaterialTheme.typography.bodyMedium, color = dim,
                )
            }
        }
        item {
            FoldCard(AppIcons.Pin, "What's next", summary = "Other airports") {
                Text(
                    "Bengaluru is where I started. The same method works at any airport where the runway layout, the wind and the sun decide the spot, and I plan to bring the app to other airports.",
                    style = MaterialTheme.typography.bodyMedium, color = dim,
                )
            }
        }
        item {
            FoldCard(
                AppIcons.Shield, "Before you go", summary = "Photography near airports can be restricted",
                container = MaterialTheme.colorScheme.tertiaryContainer, accent = MaterialTheme.colorScheme.onTertiaryContainer,
            ) {
                Text(
                    "Stay on public land, follow instructions from airport security and police, and never fly a drone near an airport. " +
                        "Ground height, walls, trees and fences are not known to the app, so check every spot on site. Do not block roads or farm access.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
        item {
            FoldCard(AppIcons.Layers, "Data sources", summary = "${sources.size} open data sources and libraries") {
                sources.forEach {
                    Column {
                        Text(it.name, style = MaterialTheme.typography.titleSmall)
                        Text("${it.use} · ${it.licence}", style = MaterialTheme.typography.bodySmall, color = dim)
                    }
                }
                Text(
                    "Runway thresholds are published airport coordinates. Aircraft dimensions are approximate manufacturer figures.",
                    style = MaterialTheme.typography.bodySmall, color = dim,
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LegalLink(AppIcons.Shield, "Privacy policy", "What the app does with your information", onPrivacy)
                LegalLink(AppIcons.Book, "Terms of use", "Unofficial, personal, not for navigation", onTerms)
            }
        }
    }
}
