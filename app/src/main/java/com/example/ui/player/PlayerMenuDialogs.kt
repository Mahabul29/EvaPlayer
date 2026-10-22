package com.example.ui.player

import android.graphics.Bitmap
import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VideoItem
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceContainer
import com.example.ui.theme.DividerDark
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import java.io.FileOutputStream

enum class AspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3"),
    ORIGINAL("Original")
}

@Composable
fun SpeedSelectionDialog(
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var sliderSpeed by remember { mutableFloatStateOf(currentSpeed) }
    val speedChips = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f, 4.0f)

    // Same compact centred popup as Subtitles / Audio language
    PlayerCenterDialog(title = "Playback Speed", onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
            Text(
                text = String.format("%.2fx", sliderSpeed),
                color = GreenAccent,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Slider(
                value = sliderSpeed,
                onValueChange = { sliderSpeed = it },
                valueRange = 0.25f..4.0f,
                colors = SliderDefaults.colors(thumbColor = GreenAccent, activeTrackColor = GreenAccent)
            )
            speedChips.chunked(3).forEach { rowChips ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                ) {
                    rowChips.forEach { sp ->
                        val isSel = (sliderSpeed == sp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSel) GreenAccent else DarkSurfaceContainer)
                                .clickable { sliderSpeed = sp }
                                .padding(vertical = 5.dp)
                        ) {
                            Text(
                                text = "${sp}x",
                                color = if (isSel) Color.Black else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
            Button(
                onClick = {
                    onSpeedSelected(sliderSpeed)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent),
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
            ) {
                Text("Apply", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun AspectRatioSelectionDialog(
    currentMode: AspectMode,
    onModeSelected: (AspectMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = {
            Text("Aspect Ratio", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                AspectMode.values().forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onModeSelected(mode)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == currentMode,
                            onClick = {
                                onModeSelected(mode)
                                onDismiss()
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = GreenAccent)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = mode.label, color = TextPrimary, fontSize = 15.sp)
                    }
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

@Composable
fun SleepTimerDialog(
    activeEndAtMs: Long,
    activeAtEndOfVideo: Boolean,
    onSetMinutes: (Int) -> Unit,
    onEndOfVideo: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    // Live countdown while the dialog is open
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    androidx.compose.runtime.LaunchedEffect(activeEndAtMs) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(500)
        }
    }
    val remainingSec = if (activeEndAtMs > 0L) ((activeEndAtMs - now) / 1000).coerceAtLeast(0) else 0L
    val isActive = (activeEndAtMs > 0L && remainingSec > 0L) || activeAtEndOfVideo
    var customMin by remember { mutableFloatStateOf(20f) }
    val presets = listOf(5, 10, 15, 30, 45, 60, 90, 120)

    PlayerCenterDialog(title = "Sleep Timer", onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
            if (isActive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GreenAccent.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Timer, null, tint = GreenAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (activeAtEndOfVideo) "Stops at end of video"
                        else "Stops in %d:%02d".format(remainingSec / 60, remainingSec % 60),
                        color = GreenAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Cancel",
                        color = Color(0xFFFF5252), fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onCancel() }.padding(4.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            presets.chunked(4).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    rowItems.forEach { m ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(DarkSurfaceContainer)
                                .clickable { onSetMinutes(m); onDismiss() }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(if (m >= 60 && m % 60 == 0) "${m / 60}h" else "${m}m", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (activeAtEndOfVideo) GreenAccent.copy(alpha = 0.25f) else DarkSurfaceContainer)
                    .clickable { onEndOfVideo(); onDismiss() }
                    .padding(vertical = 8.dp)
            ) { Text("End of video", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }

            Spacer(Modifier.height(8.dp))
            Text("Custom: ${customMin.toInt()} min", color = TextSecondary, fontSize = 12.sp)
            Slider(
                value = customMin,
                onValueChange = { customMin = it },
                valueRange = 1f..180f,
                colors = SliderDefaults.colors(thumbColor = GreenAccent, activeTrackColor = GreenAccent)
            )
            Button(
                onClick = { onSetMinutes(customMin.toInt()); onDismiss() },
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent),
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
            ) { Text("Start timer", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
        }
    }
}

@Composable
fun AbRepeatDialog(
    currentPosMs: Long,
    pointA: Long?,
    pointB: Long?,
    onSetPointA: (Long) -> Unit,
    onSetPointB: (Long) -> Unit,
    onClearRepeat: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = {
            Text("A-B Repeat", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                Text(
                    text = "Loop a specific section of the video seamlessly.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Point A", color = GreenAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (pointA != null) formatMs(pointA) else "Not set",
                            color = TextPrimary,
                            fontSize = 15.sp
                        )
                    }
                    Button(
                        onClick = { onSetPointA(currentPosMs) },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent)
                    ) {
                        Text("Set A", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Point B", color = GreenAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (pointB != null) formatMs(pointB) else "Not set",
                            color = TextPrimary,
                            fontSize = 15.sp
                        )
                    }
                    Button(
                        onClick = { onSetPointB(currentPosMs) },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent)
                    ) {
                        Text("Set B", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onClearRepeat()
                onDismiss()
            }) {
                Text("Clear Loop", color = Color(0xFFFF5252))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = TextPrimary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerMenuSheet(
    video: VideoItem,
    onDismiss: () -> Unit,
    onSubtitlesClick: () -> Unit,
    onVideoInfoClick: () -> Unit,
    onShareClick: () -> Unit,
    onScreenshotClick: () -> Unit,
    onDeleteFromHistoryClick: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xF2222732), Color(0xF012151C))
                    )
                )
                .border(
                    width = 1.dp,
                    color = Color(0xFF8EA7D6).copy(alpha = 0.20f),
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                )
                .padding(vertical = 16.dp)
        ) {
            Text(
                text = "Player Options",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f), modifier = Modifier.padding(vertical = 8.dp))

            PlayerOptionRow(
                icon = Icons.Default.Subtitles,
                title = "Subtitles",
                onClick = {
                    onDismiss()
                    onSubtitlesClick()
                }
            )

            PlayerOptionRow(
                icon = Icons.Default.Info,
                title = "Video Info",
                onClick = {
                    onDismiss()
                    onVideoInfoClick()
                }
            )

            PlayerOptionRow(
                icon = Icons.Default.Share,
                title = "Share Video",
                onClick = {
                    onDismiss()
                    onShareClick()
                }
            )

            PlayerOptionRow(
                icon = Icons.Default.CameraAlt,
                title = "Take Screenshot",
                onClick = {
                    onDismiss()
                    onScreenshotClick()
                }
            )

            PlayerOptionRow(
                icon = Icons.Default.Delete,
                title = "Delete from History",
                tint = Color(0xFFFF5252),
                onClick = {
                    onDismiss()
                    onDeleteFromHistoryClick()
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PlayerOptionRow(
    icon: ImageVector,
    title: String,
    tint: Color = TextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = title, color = tint, fontSize = 15.sp)
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%02d:%02d", minutes, seconds)
}
