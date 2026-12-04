package dev.debarun.blrspotter.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.debarun.blrspotter.ui.components.AppIcons
import dev.debarun.blrspotter.ui.components.FaqRow
import dev.debarun.blrspotter.ui.components.FoldCard
import dev.debarun.blrspotter.ui.components.ProBrush
import dev.debarun.blrspotter.ui.components.ProTag
import dev.debarun.blrspotter.ui.components.SpotterCard

/** Planned launch price. The final price is confirmed at launch; change it here and the page follows. */
private const val PRICE_MONTH = "₹99"
private const val PRICE_YEAR = "₹799"

private const val YES = "yes"
private const val NO = "no"

private class Feature(val name: String, val free: String, val pro: String)

private val features = listOf(
    Feature("Live aircraft on the map", YES, YES),
    Feature("Runway in use, light and spot planner", YES, YES),
    Feature("Saved spots", YES, YES),
    Feature("Origin and destination", "When a schedule lists the callsign", "Every flight, from flight-plan data"),
    Feature("Flight trail", "Where free receivers cover it; can start mid-flight", "Full path from take-off"),
    Feature("Past flights", NO, "Recent history"),
    Feature("Price", "Free", "$PRICE_MONTH a month"),
)

@Composable
fun ProScreen(onBack: () -> Unit) {
    val uri = LocalUriHandler.current
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(Modifier.statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text("Pro", style = MaterialTheme.typography.headlineMedium)
            }
        }
        // hero
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(ProBrush).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("BLR Spotter", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    ProTag()
                }
                Text("Know every flight, from the first metre of the runway.", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                    "Planned, not on sale yet. Joining the waitlist only tells me you are interested: nothing is charged and nothing in the app changes.",
                    style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f),
                )
            }
        }
        // price
        item {
            SpotterCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("PLANNED PRICE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(PRICE_MONTH, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                        Text("a month", style = MaterialTheme.typography.bodyLarge, color = dim, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Text("or $PRICE_YEAR a year", style = MaterialTheme.typography.bodyLarge)
                    Text("The final price is confirmed at launch.", style = MaterialTheme.typography.bodySmall, color = dim)
                }
            }
        }
        // comparison
        item {
            SpotterCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 14.dp, horizontal = 12.dp)) {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1.25f))
                    Text("Free", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                    Box(Modifier.weight(1.1f), contentAlignment = Alignment.Center) { ProTag() }
                }
                features.forEachIndexed { i, f ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (i % 2 == 0) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f) else Color.Transparent)
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(f.name, Modifier.weight(1.25f).padding(end = 6.dp), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Cell(f.free, Modifier.weight(1f), pro = false)
                        Cell(f.pro, Modifier.weight(1.1f), pro = true)
                    }
                }
                Text(
                    "Pro features are planned and may change before launch.",
                    Modifier.padding(top = 8.dp, start = 4.dp), style = MaterialTheme.typography.labelSmall, color = dim,
                )
            }
        }
        // sign up
        item {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (CONTACT_EMAIL.isNotBlank()) {
                    Button(
                        onClick = {
                            uri.openUri("mailto:$CONTACT_EMAIL?subject=${Uri.encode("BLR Spotter Pro waitlist")}&body=${Uri.encode("Please add me to the BLR Spotter Pro waitlist.")}")
                        },
                        Modifier.fillMaxWidth(),
                    ) { Text("Join the waitlist") }
                    Text("Opens a draft in your email app. Nothing is sent unless you send it.", style = MaterialTheme.typography.labelSmall, color = dim, textAlign = TextAlign.Center)
                } else {
                    Text("The waitlist opens soon.", style = MaterialTheme.typography.bodyMedium, color = dim)
                }
            }
        }
        // questions that help decide
        item {
            FoldCard(AppIcons.Info, "Is Pro for me?", summary = "Questions to help you decide", startOpen = true) {
                FaqRow(
                    "What stays free?",
                    "Everything in the app today: live aircraft, the runway in use, light, the planner, saved spots, scheduled routes and the free trails.",
                )
                FaqRow(
                    "Why charge for Pro?",
                    "Flight-plan and track data from commercial providers is licensed per request. The free app uses open community data, which has gaps. Pro covers the licence cost.",
                )
                FaqRow(
                    "Will every flight have a route?",
                    "That is the aim. Flight-plan data covers special callsigns that schedules miss. Rare gaps may remain, and I will say so at launch.",
                )
                FaqRow(
                    "Who is Pro for?",
                    "If you mostly shoot the usual airline flights, the free app already shows their routes. Pro is for when you want the route and full path of any aircraft, including special callsigns and repositioning flights.",
                )
                FaqRow(
                    "When does it launch?",
                    "There is no date yet. Waitlist members hear first.",
                )
                FaqRow(
                    "What happens to my email?",
                    "I use it only to tell you about Pro. The app never sees or sends it: joining opens a draft in your own email app.",
                )
            }
        }
    }
}

@Composable
private fun Cell(value: String, modifier: Modifier, pro: Boolean) {
    Box(modifier.padding(horizontal = 2.dp), contentAlignment = Alignment.Center) {
        when (value) {
            YES -> Icon(Icons.Default.Check, "Included", Modifier.size(20.dp), tint = if (pro) Color(0xFFE89B00) else MaterialTheme.colorScheme.primary)
            NO -> Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> Text(
                value, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                fontWeight = if (pro) FontWeight.SemiBold else FontWeight.Normal,
                color = if (pro) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
