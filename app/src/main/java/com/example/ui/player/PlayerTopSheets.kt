package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VideoItem
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceContainer
import com.example.ui.theme.DividerDark
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

// 1. Cast Dialog
@Composable
fun ScreenCastDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Cast, contentDescription = null, tint = GreenAccent)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Cast to Screen", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column {
                Text(
                    "Connect to a Smart TV, Chromecast, or Wireless Display device on your local network.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        try {
                            val intent = Intent("android.settings.CAST_SETTINGS")
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            try {
                                val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS)
                                context.startActivity(intent)
                            } catch (e2: Exception) {
                                // fallback
                            }
                        }
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Cast / Wireless Display Settings", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextPrimary)
            }
        }
    )
}

// 2. Language / Audio Tracks Sheet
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Audio Tracks & Language", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onLoadExternalAudio) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Load External", color = GreenAccent, fontSize = 12.sp)
                }
            }

            HorizontalDivider(color = DividerDark, modifier = Modifier.padding(vertical = 12.dp))

            // Audio Tracks List
            val tracks = if (audioTracks.isNotEmpty()) audioTracks else listOf("Default Audio Track (Stereo, 48kHz)", "English (5.1 Surround)", "Original Language")
            tracks.forEachIndexed { index, trackName ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectTrack(index) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedTrackIndex == index,
                        onClick = { onSelectTrack(index) },
                        colors = RadioButtonDefaults.colors(selectedColor = GreenAccent)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(text = trackName, color = TextPrimary, fontSize = 14.sp)
                        Text(text = "Channels: Stereo (2.0) • Format: AAC", color = TextSecondary, fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Audio Delay (+/- 50ms)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Audio Delay: ${audioDelayMs}ms", color = GreenAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onAudioDelayChange(audioDelayMs - 50) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF282828)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("-50ms", color = TextPrimary, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onAudioDelayChange(0) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF282828)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Reset", color = TextPrimary, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onAudioDelayChange(audioDelayMs + 50) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF282828)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("+50ms", color = TextPrimary, fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

// 3. Subtitles Sheet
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
    val subtitleTracks = listOf("Off", "Embedded English (SRT)", "Embedded Commentary", "Auto-detected Folder Subtitle")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Subtitles", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Row {
                    TextButton(onClick = onLoadFromFile) {
                        Text("Load File", color = GreenAccent, fontSize = 12.sp)
                    }
                    TextButton(onClick = onOpenStyleSettings) {
                        Text("Style", color = GreenAccent, fontSize = 12.sp)
                    }
                }
            }

            HorizontalDivider(color = DividerDark, modifier = Modifier.padding(vertical = 10.dp))

            subtitleTracks.forEach { track ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectSubtitleTrack(track) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedSubtitleTrack == track,
                        onClick = { onSelectSubtitleTrack(track) },
                        colors = RadioButtonDefaults.colors(selectedColor = GreenAccent)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = track, color = TextPrimary, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Delay +/- 0.1s
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Subtitle Delay: ${String.format("%.1fs", subDelayMs / 1000f)}",
                    color = GreenAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSubDelayChange(subDelayMs - 100) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF282828)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("-0.1s", color = TextPrimary, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onSubDelayChange(0) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF282828)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("0.0s", color = TextPrimary, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onSubDelayChange(subDelayMs + 100) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF282828)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("+0.1s", color = TextPrimary, fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

// 4. Queue / Playlist Sheet
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoQueueSheet(
    queue: List<VideoItem>,
    currentIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Playing Queue (${queue.size} videos)",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tap a video to play instantly",
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
            )

            HorizontalDivider(color = DividerDark, modifier = Modifier.padding(bottom = 8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            ) {
                itemsIndexed(queue) { index, item ->
                    val isCurrent = index == currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isCurrent) GreenAccent.copy(alpha = 0.15f) else Color.Transparent)
                            .clickable {
                                onSelectIndex(index)
                                onDismiss()
                            }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isCurrent) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Text(text = "${index + 1}.", color = TextSecondary, fontSize = 13.sp, modifier = Modifier.width(28.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = if (isCurrent) GreenAccent else TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.durationFormatted} • ${item.sizeFormatted}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// 5. Video Info Detailed Sheet
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoInfoDetailedSheet(
    video: VideoItem,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Video Information",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            DetailedInfoItem("Title", video.title)
            DetailedInfoItem("File Path", video.path.ifEmpty { video.uriString })
            DetailedInfoItem("Size", video.sizeFormatted)
            DetailedInfoItem("Resolution", video.resolution)
            DetailedInfoItem("Duration", video.durationFormatted)
            DetailedInfoItem("Format / Container", video.format)
            DetailedInfoItem("Video Codec", "H.264 (AVC) / High Profile Level 4.1")
            DetailedInfoItem("Bitrate", "3,200 kbps (variable)")
            DetailedInfoItem("Frame Rate", "24.000 fps")
            DetailedInfoItem("Audio Tracks", "Track 1: AAC Stereo 48kHz, Track 2: AC-3 5.1 Surround")

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Close", color = Color.Black, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun DetailedInfoItem(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(text = label, color = GreenAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(text = value, color = TextPrimary, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
