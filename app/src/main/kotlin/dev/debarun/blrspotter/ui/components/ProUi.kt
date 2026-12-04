package dev.debarun.blrspotter.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Deep brand colours that keep white text readable in both themes. */
val ProBrush: Brush = Brush.linearGradient(listOf(Color(0xFF05807E), Color(0xFF7A1D5B), Color(0xFF9E1236)))

/** The small gold PRO tag. */
@Composable
fun ProTag(modifier: Modifier = Modifier) {
    Text(
        "PRO",
        modifier.clip(RoundedCornerShape(8.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFFFD500), Color(0xFFF7A709))))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        color = Color(0xFF241800), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp,
    )
}

/** The colourful banner at the bottom of Settings. It opens the Pro page on GitHub in the browser. */
@Composable
fun ProBanner(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(ProBrush).clickable(onClick = onClick)
            .padding(PaddingValues(horizontal = 20.dp, vertical = 18.dp)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("BLR Spotter", style = MaterialTheme.typography.titleLarge, color = Color.White)
                ProTag()
            }
            Text("Planned: every flight's route and full trails. Say what it is worth to you.", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.92f))
            Text("Opens GitHub. Nothing is sold yet.", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
        }
        Icon(AppIcons.Chevron, null, Modifier.size(24.dp).rotate(-90f), tint = Color.White)
    }
}
