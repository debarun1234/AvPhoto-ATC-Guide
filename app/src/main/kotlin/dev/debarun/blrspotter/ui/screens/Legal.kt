package dev.debarun.blrspotter.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import dev.debarun.blrspotter.ui.components.AppIcons
import dev.debarun.blrspotter.ui.components.SpotterCard

private const val UPDATED = "4 December 2026"

private class LegalSection(val title: String, val text: List<String>, val bullets: List<String> = emptyList())

private val privacySections = listOf(
    LegalSection(
        "The short version",
        listOf("BLR Spotter has no account, no ads and no analytics. The app sends nothing about you to me. It only talks to the public data services listed below, to get aircraft, weather and map data. The one exception is the optional Pro waitlist on the BLR Spotter website, described below."),
    ),
    LegalSection(
        "Kept on your phone",
        listOf("Your settings, saved spots and downloaded road data are stored in the app's private storage on your phone. They are not backed up by the app and are removed when you uninstall it or clear its storage."),
    ),
    LegalSection(
        "Your location",
        listOf(
            "Location is optional. The app asks for it only to show where you are on the map, and reads it only while the map is open. It does not use location in the background, does not store it and does not send it to me.",
            "If you say no, everything else still works. You can change this any time in Android settings.",
        ),
    ),
    LegalSection(
        "Services the app contacts",
        listOf(
            "Each request reaches a server run by someone else, so that server sees your IP address and the app's name, as with any app that uses the internet. What each one also receives:",
        ),
        listOf(
            "Live aircraft (adsb.lol, adsb.fi, OpenSky Network): the centre and size of the map area you are looking at, with the centre rounded to about 1 km. If you move the map to where you stand, that rounded area is what is sent. If you search for an aircraft, the callsign, registration or hex code you type is sent to adsb.lol and adsb.fi. For a trail, the aircraft's identifier.",
            "Aircraft details and routes (adsbdb.com, adsb.lol): the callsign or registration of the aircraft you tap.",
            "Weather (aviationweather.gov for the airport report and forecast, Open-Meteo): the fixed position of the airport. Nothing about you.",
            "Road data (Overpass servers): the airport area when you download or refresh road data.",
            "Map background (OpenStreetMap tile servers): the tiles for the area you view.",
        ),
    ),
    LegalSection(
        "Pro waitlist",
        listOf(
            "Pro is planned and not on sale. The Pro banner in Settings opens the Pro section of the BLR Spotter website in your browser. The app sends nothing to it. The website sets no cookies and uses no analytics.",
            "If you join the waitlist there, I receive the email you type, the monthly price you pick (optional) and the time you joined. They are kept in a private Google Sheet that only I can open, used only to tell you about Pro, and never sold or shared. Only the total number of people on the waitlist is shown publicly. I delete your email if you ask. The sign-up form is processed by Google, under its own privacy policy. Nothing is charged.",
        ),
    ),
    LegalSection(
        "What I do not do",
        listOf("I do not run a server for the app, collect data from the app, sell or share anything about you, show ads, or use analytics or crash-reporting tools. The services above have their own privacy policies, which I do not control."),
    ),
    LegalSection(
        "Children",
        listOf("The app and the website are not directed at children. The app collects no personal information from anyone, and the waitlist is for adults."),
    ),
    LegalSection(
        "Changes",
        listOf("If this policy changes, the new version appears here with a new date."),
    ),
)

private val termsSections = listOf(
    LegalSection(
        "Unofficial and personal",
        listOf("BLR Spotter is a personal app made by Debarun Ghosh. It is not affiliated with, endorsed by or connected to Bangalore International Airport Limited (BIAL), the Airports Authority of India, any airline or any of the data services it uses. The airport name is used only to identify the airport."),
    ),
    LegalSection(
        "Not for navigation or flight operations",
        listOf("Aircraft positions come from community ADS-B receivers and can be late, incomplete or wrong. Routes are scheduled routes and may differ from the actual flight. Runway, light and spot suggestions are estimates. Never use the app for navigation, flying, air traffic or anything safety-critical."),
    ),
    LegalSection(
        "Your safety and the rules",
        listOf(
            "Photography near airports can be restricted. You are responsible for where you stand and what you do.",
        ),
        listOf(
            "Stay on public land and follow instructions from airport security and police.",
            "Never fly a drone near an airport.",
            "Do not block roads or farm access.",
            "The app does not know ground height, walls, trees or fences. Check every spot on site.",
        ),
    ),
    LegalSection(
        "Use of the app",
        listOf("Use the app lawfully and for personal use. Do not use it to trespass, to interfere with airport operations, or to put more load on the free data services it relies on than normal use does."),
    ),
    LegalSection(
        "No warranty",
        listOf("The app is provided as it is, free of charge, without any promise that it is accurate, always available or fit for a particular purpose. To the extent the law allows, I am not liable for any loss, injury, fine or missed shot that results from using it."),
    ),
    LegalSection(
        "Data and licences",
        listOf(
            "Map data is © OpenStreetMap contributors (ODbL). Live data comes from free community services that may change or stop at any time, and some features may then stop working. Open-source libraries are used under their own licences. The full list is under Data sources in About.",
        ),
    ),
    LegalSection(
        "Changes and law",
        listOf("I may update these terms, and the new version will appear here with a new date. They are governed by the laws of India."),
    ),
)

@Composable
fun PrivacyScreen(onBack: () -> Unit) = LegalPage(
    "Privacy policy", "How BLR Spotter handles your information.", privacySections, onBack,
)

@Composable
fun TermsScreen(onBack: () -> Unit) = LegalPage(
    "Terms of use", "The rules for using BLR Spotter.", termsSections, onBack,
)

@Composable
private fun LegalPage(title: String, intro: String, sections: List<LegalSection>, onBack: () -> Unit) {
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    val body = MaterialTheme.typography.bodyMedium
    val uri = LocalUriHandler.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text(title, style = MaterialTheme.typography.headlineMedium)
            }
        }
        item {
            Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(intro, style = MaterialTheme.typography.bodyLarge)
                Text("Last updated $UPDATED", style = MaterialTheme.typography.labelMedium, color = dim)
            }
        }
        sections.forEach { s ->
            item {
                SpotterCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(s.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        s.text.forEach { Text(it, style = body) }
                        s.bullets.forEach {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("•", style = body, color = dim)
                                Text(it, style = body)
                            }
                        }
                    }
                }
            }
        }
        if (CONTACT_EMAIL.isNotBlank()) {
            item {
                SpotterCard(Modifier.fillMaxWidth(), onClick = { uri.openUri("mailto:$CONTACT_EMAIL") }) {
                    Text("Contact", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Questions about this page? Write to $CONTACT_EMAIL.", style = body)
                }
            }
        }
    }
}

/** A tappable row that opens one of the legal pages. */
@Composable
fun LegalLink(icon: ImageVector, title: String, summary: String, onClick: () -> Unit) {
    SpotterCard(Modifier.fillMaxWidth(), onClick = onClick, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(AppIcons.Chevron, null, Modifier.size(22.dp).rotate(-90f), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
