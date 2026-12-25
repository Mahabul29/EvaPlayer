package com.example.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks

internal const val PAGE_MAIN = "main"
private const val PAGE_QUALITY = "quality"
private const val PAGE_AUDIO = "audio"
private const val PAGE_CAPTIONS = "captions"
private const val PAGE_SPEED = "speed"

private val PANEL_SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

private fun speedName(speed: Float) = if (speed == 1.0f) "Normal" else "${speed}x"

/** Plays one exact track; a null group turns that track type off. */
private fun Player.chooseTrack(type: Int, group: Tracks.Group?, index: Int) {
    val builder = trackSelectionParameters.buildUpon()
    if (group == null) {
        builder.setTrackTypeDisabled(type, true)
    } else {
        builder.setTrackTypeDisabled(type, false)
        builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index))
    }
    trackSelectionParameters = builder.build()
}

/** CastFlix-style settings panel on the right side of the player. */
@Composable
internal fun CastFlixSettingsPanel(
    modifier: Modifier,
    page: String,
    onNavigate: (String?) -> Unit,
    player: Player,
    tracks: Tracks,
    speed: Float,
    onSelectSpeed: (Float) -> Unit,
    onTrackChosen: () -> Unit,
    onSkipIntro: () -> Unit,
    onOpenVideoControls: () -> Unit
) {
    fun tracksOf(type: Int) = tracks.groups
        .filter { it.type == type }
        .flatMap { g -> (0 until g.length).map { g to it } }

    val videoTracks = tracksOf(C.TRACK_TYPE_VIDEO)
        .filter { (g, i) -> g.isTrackSupported(i) && g.getTrackFormat(i).height > 0 }
        .sortedByDescending { (g, i) -> g.getTrackFormat(i).height }
    val audioTracks = tracksOf(C.TRACK_TYPE_AUDIO)
    val textTracks = tracksOf(C.TRACK_TYPE_TEXT)

    val autoQuality = player.trackSelectionParameters.overrides.keys.none { it.type == C.TRACK_TYPE_VIDEO }
    val playingHeight = videoTracks.firstOrNull { (g, i) -> g.isTrackSelected(i) }
        ?.let { (g, i) -> g.getTrackFormat(i).height }

    fun audioName(n: Int) = audioTrackLabel(audioTracks[n].first, n).substringAfter(". ")
    fun textName(n: Int) = textTrackLabel(textTracks[n].first, n).substringAfter(". ")

    val audioNow = audioTracks.indexOfFirst { (g, i) -> g.isTrackSelected(i) }
    val textNow = textTracks.indexOfFirst { (g, i) -> g.isTrackSelected(i) }

    fun choose(type: Int, group: Tracks.Group?, index: Int) {
        player.chooseTrack(type, group, index)
        onTrackChosen()
        onNavigate(PAGE_MAIN)
    }

    Column(
        modifier = modifier
            .background(Color(0xF21A1A1E))
            // Taps on the panel must not reach the video gestures underneath
            .pointerInput(Unit) { detectTapGestures { } }
            .displayCutoutPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (page == PAGE_MAIN) 14.dp else 4.dp, end = 4.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (page != PAGE_MAIN) {
                IconButton(onClick = { onNavigate(PAGE_MAIN) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            }
            Text(
                text = when (page) {
                    PAGE_QUALITY -> "Quality"
                    PAGE_AUDIO -> "Audio"
                    PAGE_CAPTIONS -> "Captions"
                    PAGE_SPEED -> "Speed"
                    else -> "Settings"
                },
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { onNavigate(null) }) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            when (page) {
                PAGE_QUALITY -> {
                    item {
                        PanelOption("Auto", autoQuality) {
                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                .build()
                            onNavigate(PAGE_MAIN)
                        }
                    }
                    items(videoTracks) { (g, i) ->
                        val height = g.getTrackFormat(i).height
                        PanelOption("${height}p", !autoQuality && g.isTrackSelected(i)) {
                            choose(C.TRACK_TYPE_VIDEO, g, i)
                        }
                    }
                }

                PAGE_AUDIO -> items(audioTracks.size) { n ->
                    val (g, i) = audioTracks[n]
                    val name = audioName(n) + if (g.isTrackSupported(i)) "" else " (not supported)"
                    PanelOption(name, g.isTrackSelected(i)) { choose(C.TRACK_TYPE_AUDIO, g, i) }
                }

                PAGE_CAPTIONS -> {
                    item { PanelOption("Off", textNow < 0) { choose(C.TRACK_TYPE_TEXT, null, 0) } }
                    items(textTracks.size) { n ->
                        val (g, i) = textTracks[n]
                        PanelOption(textName(n), g.isTrackSelected(i)) { choose(C.TRACK_TYPE_TEXT, g, i) }
                    }
                }

                PAGE_SPEED -> items(PANEL_SPEEDS) { value ->
                    PanelOption(speedName(value), speed == value) {
                        onSelectSpeed(value)
                        onNavigate(PAGE_MAIN)
                    }
                }

                else -> {
                    if (videoTracks.size > 1) {
                        item {
                            val now = playingHeight?.let { "${it}p" }.orEmpty()
                            PanelRow(Icons.Default.Hd, "Quality", if (autoQuality) "Auto $now" else now) {
                                onNavigate(PAGE_QUALITY)
                            }
                        }
                    }
                    item {
                        PanelRow(Icons.Default.VolumeUp, "Audio", if (audioNow >= 0) audioName(audioNow) else "Default") {
                            onNavigate(PAGE_AUDIO)
                        }
                    }
                    item {
                        PanelRow(Icons.Default.ClosedCaption, "Captions", if (textNow >= 0) textName(textNow) else "Off") {
                            onNavigate(PAGE_CAPTIONS)
                        }
                    }
                    item {
                        PanelRow(Icons.Default.Speed, "Speed", speedName(speed)) { onNavigate(PAGE_SPEED) }
                    }
                    item {
                        PanelRow(Icons.Default.FastForward, "Skip intro", "+85 seconds", showChevron = false) {
                            onSkipIntro()
                        }
                    }
                    item {
                        PanelRow(Icons.Default.Tune, "More controls", "Equalizer, night mode, timer") {
                            onOpenVideoControls()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    showChevron: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.sp)
            Text(
                subtitle,
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showChevron) {
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PanelOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            label,
            color = if (selected) MaterialTheme.colorScheme.primary else Color.White,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
