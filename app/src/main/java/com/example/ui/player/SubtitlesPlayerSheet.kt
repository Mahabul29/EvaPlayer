package com.example.ui.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DividerDark
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary

/** Subtitle picker, shown as a clean centred popup. [tracks] always starts with "Off". */
@Composable
fun SubtitlesPlayerSheet(
    selectedSubtitleTrack: String,
    onSelectSubtitleTrack: (String) -> Unit,
    subDelayMs: Int,
    onSubDelayChange: (Int) -> Unit,
    onOpenStyleSettings: () -> Unit,
    onLoadFromFile: () -> Unit,
    onDismiss: () -> Unit,
    tracks: List<String> = listOf("Off"),
    textSizeSp: Int = 18,
    onTextSizeChange: (Int) -> Unit = {},
    onTextSizeCommit: (Int) -> Unit = {}
) {
    var delay by remember(subDelayMs) { mutableFloatStateOf(subDelayMs.toFloat()) }
    var size by remember { mutableFloatStateOf(textSizeSp.toFloat()) }
    PlayerCenterDialog(title = "Subtitles", onDismiss = onDismiss) {
        tracks.forEach { track ->
            PlayerChoiceRow(
                label = track,
                selected = track == selectedSubtitleTrack,
                onClick = { onSelectSubtitleTrack(track) }
            )
        }
        HorizontalDivider(color = DividerDark, modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp))
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
            // Text size: changes the subtitles on the video right away
            Text("Text size: ${size.toInt()} sp", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Slider(
                value = size.coerceIn(10f, 48f),
                onValueChange = { size = it; onTextSizeChange(it.toInt()) },
                onValueChangeFinished = { onTextSizeCommit(size.toInt()) },
                valueRange = 10f..48f,
                colors = SliderDefaults.colors(thumbColor = GreenAccent, activeTrackColor = GreenAccent)
            )
            Text("Subtitle delay: ${delay.toInt()} ms", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Slider(
                value = delay.coerceIn(-5000f, 5000f),
                onValueChange = { delay = it },
                valueRange = -5000f..5000f,
                onValueChangeFinished = { onSubDelayChange(delay.toInt()) },
                colors = SliderDefaults.colors(thumbColor = GreenAccent, activeTrackColor = GreenAccent)
            )
            Row {
                TextButton(onClick = onLoadFromFile) { Text("Load file", color = GreenAccent, fontSize = 12.sp) }
                TextButton(onClick = onOpenStyleSettings) { Text("Style", color = GreenAccent, fontSize = 12.sp) }
            }
        }
    }
}
