package com.example.ui.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceContainer
import com.example.ui.theme.DividerDark
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class LoopMode(val label: String) {
    OFF("Off"),
    ONE("Loop One"),
    ALL("Loop All")
}

data class GridActionItem(
    val title: String,
    val icon: ImageVector,
    val isActive: Boolean = false,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoControlSheet(
    isBackgroundPlayActive: Boolean,
    onToggleBackgroundPlay: () -> Unit,
    onOpenEqualizer: () -> Unit,
    isNightModeActive: Boolean,
    onOpenNightMode: () -> Unit,
    onOpenTimer: () -> Unit,
    abRepeatStateText: String, // "AB Repeat", "A Set", "A-B Active"
    isAbRepeatActive: Boolean,
    onAbRepeatClick: () -> Unit,
    isMirrorActive: Boolean,
    onToggleMirror: () -> Unit,
    isHardwareDecoder: Boolean,
    onToggleDecoder: () -> Unit,
    loopMode: LoopMode,
    onCycleLoop: () -> Unit,
    isShuffleActive: Boolean,
    onToggleShuffle: () -> Unit,
    onOpenProperties: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onScreenshot: () -> Unit,
    onRemoveFromHistory: () -> Unit,
    rotationModeText: String,
    onCycleRotation: () -> Unit,
    isHlsStream: Boolean,
    selectedQuality: String,
    onOpenQuality: () -> Unit,
    onOpenFeedback: () -> Unit,
    onDismiss: () -> Unit,
    // New features in the 3-dot menu
    aspectModeText: String = "Aspect Ratio",
    onCycleAspect: () -> Unit = {},
    onEnterPip: () -> Unit = {},
    onLockScreen: () -> Unit = {},
    onOpenSpeed: () -> Unit = {},
    onResetZoom: () -> Unit = {}
) {
    val gridItems = mutableListOf<GridActionItem>()

    // Row 1: Background Play | Equalizer | Night Mode | Timer
    gridItems.add(
        GridActionItem(
            title = "Background",
            icon = Icons.Default.Headphones,
            isActive = isBackgroundPlayActive,
            onClick = onToggleBackgroundPlay
        )
    )
    gridItems.add(
        GridActionItem(
            title = "Equalizer",
            icon = Icons.Default.Equalizer,
            isActive = false,
            onClick = onOpenEqualizer
        )
    )
    gridItems.add(
        GridActionItem(
            title = "Night Mode",
            icon = Icons.Default.Bedtime,
            isActive = isNightModeActive,
            onClick = onOpenNightMode
        )
    )
    gridItems.add(
        GridActionItem(
            title = "Timer",
            icon = Icons.Default.Timer,
            isActive = false,
            onClick = onOpenTimer
        )
    )

    // Row 2: AB Repeat | Mirror | Decoder (HW/SW) | Loop
    gridItems.add(
        GridActionItem(
            title = abRepeatStateText,
            icon = Icons.Default.Repeat,
            isActive = isAbRepeatActive,
            onClick = onAbRepeatClick
        )
    )
    gridItems.add(
        GridActionItem(
            title = "Mirror",
            icon = Icons.Default.Flip,
            isActive = isMirrorActive,
            onClick = onToggleMirror
        )
    )
    gridItems.add(
        GridActionItem(
            title = if (isHardwareDecoder) "Decoder (HW)" else "Decoder (SW)",
            icon = Icons.Default.Memory,
            isActive = isHardwareDecoder,
            onClick = onToggleDecoder
        )
    )
    gridItems.add(
        GridActionItem(
            title = loopMode.label,
            icon = if (loopMode == LoopMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
            isActive = loopMode != LoopMode.OFF,
            onClick = onCycleLoop
        )
    )

    // Row 3: Shuffle | Properties | Share | Delete
    gridItems.add(
        GridActionItem(
            title = "Shuffle",
            icon = Icons.Default.Shuffle,
            isActive = isShuffleActive,
            onClick = onToggleShuffle
        )
    )
    gridItems.add(
        GridActionItem(
            title = "Properties",
            icon = Icons.Default.Info,
            isActive = false,
            onClick = onOpenProperties
        )
    )
    // Share and Delete were removed from the player on purpose.

    // Row 4: Take Screenshot | Remove from History | Rotation
    gridItems.add(
        GridActionItem(
            title = "Screenshot",
            icon = Icons.Default.CameraAlt,
            isActive = false,
            onClick = onScreenshot
        )
    )
    gridItems.add(
        GridActionItem(
            title = "Remove History",
            icon = Icons.Default.History,
            isActive = false,
            onClick = onRemoveFromHistory
        )
    )
    gridItems.add(
        GridActionItem(
            title = rotationModeText,
            icon = Icons.Default.ScreenRotation,
            isActive = false,
            onClick = onCycleRotation
        )
    )
    // New: moved here from the bottom bar + extra features
    gridItems.add(GridActionItem(title = "Picture in Picture", icon = Icons.Default.PictureInPicture, onClick = onEnterPip))
    gridItems.add(GridActionItem(title = aspectModeText, icon = Icons.Default.AspectRatio, onClick = onCycleAspect))
    gridItems.add(GridActionItem(title = "Playback Speed", icon = Icons.Default.Speed, onClick = onOpenSpeed))
    gridItems.add(GridActionItem(title = "Lock Screen", icon = Icons.Default.Lock, onClick = onLockScreen))
    gridItems.add(GridActionItem(title = "Reset Zoom", icon = Icons.Default.ZoomOutMap, onClick = onResetZoom))
    // Row 5: Feedback
    gridItems.add(
        GridActionItem(
            title = "Feedback",
            icon = Icons.Default.Email,
            isActive = false,
            onClick = onOpenFeedback
        )
    )

    PlayerSidePanel(title = "Video Controls", onDismiss = onDismiss, scrollable = true) {
        // 3-column grid built from plain Rows (not a lazy grid) so the whole panel scrolls up and down.
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            gridItems.chunked(3).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    rowItems.forEach { item ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onDismiss()
                                    item.onClick()
                                }
                                .padding(vertical = 6.dp, horizontal = 2.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (item.isActive) GreenAccent.copy(alpha = 0.28f) else Color(0x24FFFFFF))
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = if (item.isActive) GreenAccent else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.title,
                                color = if (item.isActive) GreenAccent else TextPrimary,
                                fontSize = 10.sp,
                                fontWeight = if (item.isActive) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    // keep the last row's items the same width as the others
                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

// === Sub-dialogs for Video Control Sheet ===

@Composable
fun EqualizerSheet(
    onDismiss: () -> Unit
) {
    val eng = EqualizerEngine
    val maxH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.92f).dp
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        androidx.compose.material3.Surface(
            color = Color(0xFF1A1A1A),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth(0.66f)
                .androidx_widthIn(460)
                .androidx_heightIn(maxH)
        ) {
            Column(
                modifier = Modifier
                    .androidx_scroll()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Equalizer", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Switch(
                        checked = eng.enabled,
                        onCheckedChange = { eng.enabled = it; eng.apply() },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = GreenAccent)
                    )
                }
                if (!eng.available) {
                    Text("This device does not allow equalizer effects for this video.", color = TextSecondary, fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 6.dp))
                }

                // Presets
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    items(eng.presets) { p ->
                        val sel = p == eng.preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (sel) GreenAccent else Color(0xFF2A2A2A))
                                .clickable { eng.applyPreset(p) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(p, color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Vertical band sliders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (i in 0 until eng.bandLevels.size) {
                        BandControl(
                            label = eng.bandLabel(i),
                            levelMb = eng.bandLevels[i],
                            minMb = eng.minLevel,
                            maxMb = eng.maxLevel
                        ) { eng.setBand(i, it) }
                    }
                }
                if (eng.bandLevels.isEmpty()) {
                    Text("Start playing a video to adjust the bands.", color = TextSecondary, fontSize = 12.sp)
                }

                Spacer(Modifier.height(6.dp))
                Text("Bass boost  ${eng.bassPercent.toInt()}%", color = GreenAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Slider(
                    value = eng.bassPercent,
                    onValueChange = { eng.bassPercent = it; eng.apply() },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(thumbColor = GreenAccent, activeTrackColor = GreenAccent)
                )
                Text("Volume boost  ${eng.boostPercent.toInt()}%", color = GreenAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Slider(
                    value = eng.boostPercent,
                    onValueChange = { eng.boostPercent = it; eng.apply() },
                    valueRange = 100f..200f,
                    colors = SliderDefaults.colors(thumbColor = GreenAccent, activeTrackColor = GreenAccent)
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { eng.reset() }) { Text("Reset", color = TextSecondary) }
                    TextButton(onClick = onDismiss) { Text("Done", color = GreenAccent, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

// small helpers so the dialog above stays readable
private fun Modifier.androidx_widthIn(maxDp: Int) = this.then(Modifier.widthIn(max = maxDp.dp))
private fun Modifier.androidx_heightIn(max: androidx.compose.ui.unit.Dp) = this.then(Modifier.heightIn(max = max))
@Composable
private fun Modifier.androidx_scroll() = this.then(Modifier.verticalScroll(rememberScrollState()))

/** One vertical equalizer band: dB value on top, slider, frequency label below. */
@Composable
private fun BandControl(label: String, levelMb: Int, minMb: Int, maxMb: Int, onChange: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(46.dp)) {
        Text("${(levelMb / 100f).let { if (it > 0) "+%.0f".format(it) else "%.0f".format(it) }}dB", color = Color.White, fontSize = 10.sp)
        Box(modifier = Modifier.height(120.dp).width(40.dp), contentAlignment = Alignment.Center) {
            Slider(
                value = levelMb.toFloat().coerceIn(minMb.toFloat(), maxMb.toFloat()),
                onValueChange = { onChange(it.toInt()) },
                valueRange = minMb.toFloat()..maxMb.toFloat(),
                colors = SliderDefaults.colors(thumbColor = GreenAccent, activeTrackColor = GreenAccent),
                modifier = Modifier
                    .graphicsLayer {
                        rotationZ = 270f
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                    }
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(
                            androidx.compose.ui.unit.Constraints(
                                minWidth = constraints.minHeight,
                                maxWidth = constraints.maxHeight,
                                minHeight = constraints.minWidth,
                                maxHeight = constraints.maxWidth
                            )
                        )
                        layout(placeable.height, placeable.width) {
                            placeable.place(-placeable.width, 0)
                        }
                    }
            )
        }
        Text(label, color = TextSecondary, fontSize = 10.sp)
    }
}

@Composable
fun NightModeDialog(
    isActive: Boolean,
    brightnessDim: Float,
    onDimChange: (Float) -> Unit,
    onToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        title = { Text("Night Mode", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Night Mode", color = TextPrimary, fontSize = 15.sp)
                    Switch(
                        checked = isActive,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = GreenAccent)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("Night Screen Dimming", color = GreenAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Slider(
                    value = brightnessDim,
                    onValueChange = onDimChange,
                    valueRange = 0.1f..0.8f,
                    colors = SliderDefaults.colors(thumbColor = GreenAccent, activeTrackColor = GreenAccent)
                )
                Text(
                    "Dims display overlay and softens sound dynamics for comfortable late-night viewing.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = GreenAccent, fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
fun QualitySelectionDialog(
    currentQuality: String,
    onQualitySelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val qualities = listOf("Auto", "1080p", "720p", "480p", "360p")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        title = { Text("Stream Video Quality", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                qualities.forEach { q ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onQualitySelected(q)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = q == currentQuality,
                            onClick = {
                                onQualitySelected(q)
                                onDismiss()
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = GreenAccent)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = q, color = TextPrimary, fontSize = 15.sp)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextPrimary) }
        }
    )
}

@Composable
fun FeedbackDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var feedbackText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        title = { Text("Send Feedback", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Tell us your suggestions or report issues with CastPlayer:", color = TextSecondary, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = feedbackText,
                    onValueChange = { feedbackText = it },
                    placeholder = { Text("Describe your feedback...", color = TextSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = GreenAccent,
                        unfocusedBorderColor = DividerDark
                    ),
                    modifier = Modifier.fillMaxWidth().height(120.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:mahabulbhai201@gmail.com")
                        putExtra(Intent.EXTRA_EMAIL, arrayOf("mahabulbhai201@gmail.com"))
                        putExtra(Intent.EXTRA_SUBJECT, "CastPlayer User Feedback")
                        putExtra(Intent.EXTRA_TEXT, feedbackText)
                    }
                    try {
                        context.startActivity(Intent.createChooser(intent, "Send Feedback"))
                    } catch (e: Exception) {
                        // ignore
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent)
            ) {
                Text("Send", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextPrimary) }
        }
    )
}
