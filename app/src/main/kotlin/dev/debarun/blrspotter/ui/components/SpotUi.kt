package dev.debarun.blrspotter.ui.components

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.unit.dp
import dev.debarun.blrspotter.core.SpotBrief
import kotlinx.coroutines.launch

/** The concrete directions for a spot: where to stand, which way to face, light, frame size and wall. */
@Composable
fun SpotBriefBlock(b: SpotBrief, modifier: Modifier = Modifier, short: Boolean = false) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BriefRow("Stand", b.where)
        BriefRow("Face", b.look)
        if (!short) {
            BriefRow("Light", b.light)
            BriefRow("Frame", b.frame)
            BriefRow("View", b.view)
            BriefRow("Access", b.access)
        }
        CoordsRow(b.coords)
    }
}

@Composable
private fun BriefRow(label: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, Modifier.width(54.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CoordsRow(coords: String) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Pin", Modifier.width(54.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(coords, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = { scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Photo spot", coords))) } }) { Text("Copy") }
    }
}
