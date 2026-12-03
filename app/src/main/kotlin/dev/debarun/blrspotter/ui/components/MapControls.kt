package dev.debarun.blrspotter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** The map's controls as one instrument strip: rescan traffic, find me, back to the airport. */
@Composable
fun MapControls(busy: Boolean, onScan: () -> Unit, onLocate: () -> Unit, onAirport: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier,
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerHigh.copy(alpha = 0.96f),
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(onClick = onScan, Modifier.size(50.dp)) {
                if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                else Icon(AppIcons.Radar, "Scan for aircraft again", tint = cs.onSurface)
            }
            HorizontalDivider(Modifier.width(30.dp), color = cs.outlineVariant.copy(alpha = 0.6f))
            Control(AppIcons.Crosshair, "Show my position", onLocate)
            HorizontalDivider(Modifier.width(30.dp), color = cs.outlineVariant.copy(alpha = 0.6f))
            Control(AppIcons.Runway, "Back to the airport", onAirport)
        }
    }
}

@Composable
private fun Control(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, Modifier.size(50.dp)) {
        Icon(icon, description, tint = MaterialTheme.colorScheme.onSurface)
    }
}
