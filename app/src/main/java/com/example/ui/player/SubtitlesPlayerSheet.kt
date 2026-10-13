package com.example.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.VideoItem
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceContainer
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitlesPlayerSheet(
    selectedSubtitleTrack: String,
    onSelectSubtitleTrack: (String) -> Unit,
    subDelayMs: Int,
    onSubDelayChange: (Int) -> Unit,
    onOpenStyleSettings: () -> Unit,
    onLoadFromFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var delay by remember(subDelayMs) { mutableFloatStateOf(subDelayMs.toFloat()) }
    val tracks = listOf("Off", "Default subtitles")
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = DarkSurface, dragHandle = null) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text("Subtitles", color = TextPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            tracks.forEach { track ->
                Row(Modifier.fillMaxWidth().clickable { onSelectSubtitleTrack(track) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(track, color = TextPrimary, modifier = Modifier.weight(1f))
                    if (track == selectedSubtitleTrack) Icon(Icons.Default.Check, contentDescription = "Selected", tint = GreenAccent)
                }
                HorizontalDivider(color = DarkSurfaceContainer)
            }
            Spacer(Modifier.height(12.dp))
            Text("Subtitle delay: ${delay.toInt()} ms", color = TextPrimary, fontWeight = FontWeight.SemiBold)
            Slider(value = delay.coerceIn(-5000f, 5000f), onValueChange = { delay = it }, valueRange = -5000f..5000f, onValueChangeFinished = { onSubDelayChange(delay.toInt()) })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onLoadFromFile) { Text("Load subtitle file", color = GreenAccent) }
                TextButton(onClick = onOpenStyleSettings) { Text("Subtitle style", color = GreenAccent) }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
