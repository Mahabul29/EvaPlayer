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
fun AudioLanguageSheet(
    audioTracks: List<String>,
    selectedTrackIndex: Int,
    onSelectTrack: (Int) -> Unit,
    audioDelayMs: Int,
    onAudioDelayChange: (Int) -> Unit,
    onLoadExternalAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var delay by remember(audioDelayMs) { mutableFloatStateOf(audioDelayMs.toFloat()) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = DarkSurface, dragHandle = null) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text("Audio language", color = TextPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            if (audioTracks.isEmpty()) Text("No audio tracks found", color = TextSecondary, modifier = Modifier.padding(vertical = 12.dp))
            audioTracks.forEachIndexed { index, track ->
                Row(Modifier.fillMaxWidth().clickable { onSelectTrack(index) }.padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(track, color = TextPrimary); if (index == 0) Text("Default track", color = TextSecondary, style = MaterialTheme.typography.bodySmall) }
                    if (index == selectedTrackIndex) Icon(Icons.Default.Check, contentDescription = "Selected", tint = GreenAccent)
                }
                HorizontalDivider(color = DarkSurfaceContainer)
            }
            Spacer(Modifier.height(12.dp))
            Text("Audio delay: ${delay.toInt()} ms", color = TextPrimary, fontWeight = FontWeight.SemiBold)
            Slider(value = delay.coerceIn(-500f, 500f), onValueChange = { delay = it }, valueRange = -500f..500f, onValueChangeFinished = { onAudioDelayChange(delay.toInt()) })
            TextButton(onClick = onLoadExternalAudio) { Text("Load external audio", color = GreenAccent) }
            Spacer(Modifier.height(8.dp))
        }
    }
}
