package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AudioItem
import com.example.ui.components.EvaTopBar
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceContainer
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.ProgressTrackDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.RepeatMode

private fun clock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}

@Composable
fun MusicScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val allAudios by viewModel.allAudiosRaw.collectAsState()
    val currentAudio by viewModel.currentAudio.collectAsState()
    val isPlaying by viewModel.isAudioPlaying.collectAsState()
    val positionMs by viewModel.audioPositionMs.collectAsState()
    val durationMs by viewModel.audioDurationMs.collectAsState()
    val showFullSheet by viewModel.showFullMusicSheet.collectAsState()
    val shuffle by viewModel.shuffleEnabled.collectAsState()
    val repeat by viewModel.repeatMode.collectAsState()
    val speed by viewModel.playbackSpeed.collectAsState()
    val sleepMs by viewModel.sleepTimerRemainingMs.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    val tabs = listOf("Songs", "Albums", "Artists")

    val filtered = remember(allAudios, query) {
        if (query.isBlank()) allAudios
        else allAudios.filter {
            it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Top Bar with back button
        EvaTopBar(
            title = "Music",
            canNavigateBack = true,
            onNavigateBack = { viewModel.navigateBack() },
            showSearchAndSort = false
        )

        // Tabs: Songs | Albums | Artists
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = DarkSurface,
            contentColor = GreenAccent,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                    color = GreenAccent,
                    height = 2.dp
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { selectedTabIndex = index },
                    text = {
                        Text(
                            text = title,
                            fontSize = 14.sp,
                            fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTabIndex == index) GreenAccent else TextSecondary
                        )
                    }
                )
            }
        }

        // Search box
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(DarkSurfaceContainer)
                .padding(horizontal = 12.dp)
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text("Search songs, albums, artists", color = TextSecondary, fontSize = 14.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                    cursorBrush = SolidColor(GreenAccent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Tab Content
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTabIndex) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 96.dp)
                    ) {
                        // Play all / Shuffle
                        if (filtered.isNotEmpty()) {
                            item(key = "play_all_row") {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                ) {
                                    PillButton("Play all", Icons.Default.PlayArrow, filled = true, modifier = Modifier.weight(1f)) {
                                        viewModel.playAll(filtered, shuffle = false)
                                    }
                                    PillButton("Shuffle", Icons.Default.Shuffle, filled = false, modifier = Modifier.weight(1f)) {
                                        viewModel.playAll(filtered, shuffle = true)
                                    }
                                }
                            }
                        }
                        items(filtered, key = { it.id }) { audio ->
                            SongRowItem(
                                audio = audio,
                                isCurrent = currentAudio?.id == audio.id,
                                isPlaying = isPlaying,
                                onClick = { viewModel.playAudio(audio, filtered) }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
                1 -> {
                    val albums = filtered.groupBy { it.album }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 96.dp)
                    ) {
                        items(albums.keys.toList()) { albumName ->
                            val tracks = albums[albumName] ?: emptyList()
                            AlbumRowItem(
                                albumName = albumName,
                                trackCount = tracks.size,
                                onClick = { tracks.firstOrNull()?.let { viewModel.playAudio(it, tracks) } }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
                2 -> {
                    val artists = filtered.groupBy { it.artist }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 96.dp)
                    ) {
                        items(artists.keys.toList()) { artistName ->
                            val tracks = artists[artistName] ?: emptyList()
                            ArtistRowItem(
                                artistName = artistName,
                                trackCount = tracks.size,
                                onClick = { tracks.firstOrNull()?.let { viewModel.playAudio(it, tracks) } }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }

        // Mini Player Bar
        currentAudio?.let { audio ->
            MiniPlayerBar(
                audio = audio,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = if (durationMs > 0) durationMs else audio.durationMs,
                onPlayPauseToggle = { viewModel.toggleAudioPlayPause() },
                onNext = { viewModel.playNextAudio() },
                onBarClick = { viewModel.showFullMusicPlayer(true) }
            )
        }
    }

    // Full Player Sheet
    val cur = currentAudio
    if (showFullSheet && cur != null) {
        val total = if (durationMs > 0) durationMs else cur.durationMs
        FullMusicPlayerSheet(
            audio = cur,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = total,
            shuffle = shuffle,
            repeat = repeat,
            speed = speed,
            sleepRemainingMs = sleepMs,
            onDismiss = { viewModel.showFullMusicPlayer(false) },
            onPlayPauseToggle = { viewModel.toggleAudioPlayPause() },
            onSeek = { viewModel.seekAudio(it) },
            onSkipBackward = { viewModel.seekAudio((positionMs - 10000L).coerceAtLeast(0L)) },
            onSkipForward = { viewModel.seekAudio((positionMs + 10000L).coerceAtMost(total.coerceAtLeast(1L))) },
            onNext = { viewModel.playNextAudio() },
            onPrevious = { viewModel.playPreviousAudio() },
            onShuffle = { viewModel.toggleShuffle() },
            onRepeat = { viewModel.cycleRepeatMode() },
            onSpeed = { viewModel.setPlaybackSpeed(it) },
            onSleepTimer = { viewModel.setSleepTimer(it) }
        )
    }
}

@Composable
private fun PillButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (filled) GreenAccent else DarkSurfaceContainer)
            .clickable { onClick() }
    ) {
        Icon(icon, contentDescription = null, tint = if (filled) Color.Black else GreenAccent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = if (filled) Color.Black else TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SongRowItem(
    audio: AudioItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isCurrent) GreenAccent.copy(alpha = 0.2f) else DarkSurfaceContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = if (isCurrent) GreenAccent else TextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = audio.title,
                    color = if (isCurrent) GreenAccent else TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${audio.artist} • ${audio.album}",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = audio.durationFormatted,
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun AlbumRowItem(
    albumName: String,
    trackCount: Int,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DarkSurfaceContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.Album,
                    contentDescription = null,
                    tint = GreenAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = albumName, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(text = "$trackCount songs", color = TextSecondary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ArtistRowItem(
    artistName: String,
    trackCount: Int,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(DarkSurfaceContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = GreenAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = artistName, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(text = "$trackCount songs", color = TextSecondary, fontSize = 12.sp)
            }
        }
    }
}


@Composable
private fun MiniPlayerBar(
    audio: AudioItem,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onPlayPauseToggle: () -> Unit,
    onNext: () -> Unit,
    onBarClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceContainer),
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clickable { onBarClick() }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Thin progress line
            val frac = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
            Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(ProgressTrackDark)) {
                Box(modifier = Modifier.fillMaxWidth(frac).height(2.dp).background(GreenAccent))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(GreenAccent.copy(alpha = 0.2f))
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(22.dp))
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = audio.title,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = audio.artist.ifBlank { "Unknown artist" },
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onPlayPauseToggle) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = GreenAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = TextPrimary, modifier = Modifier.size(26.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullMusicPlayerSheet(
    audio: AudioItem,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    shuffle: Boolean,
    repeat: RepeatMode,
    speed: Float,
    sleepRemainingMs: Long,
    onDismiss: () -> Unit,
    onPlayPauseToggle: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipBackward: () -> Unit,
    onSkipForward: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onSpeed: (Float) -> Unit,
    onSleepTimer: (Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSleepMenu by remember { mutableStateOf(false) }
    val speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkBackground,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Text("Now Playing", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.size(48.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(200.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(DarkSurface)
            ) {
                Icon(Icons.Default.Album, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(90.dp))
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = audio.title,
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = listOf(audio.artist, audio.album).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Unknown artist" },
                color = TextSecondary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Seek slider
            val maxPos = durationMs.coerceAtLeast(1L).toFloat()
            val currentPos = positionMs.toFloat().coerceIn(0f, maxPos)
            Slider(
                value = currentPos,
                onValueChange = { onSeek(it.toLong()) },
                valueRange = 0f..maxPos,
                colors = SliderDefaults.colors(
                    thumbColor = GreenAccent,
                    activeTrackColor = GreenAccent,
                    inactiveTrackColor = ProgressTrackDark
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(clock(positionMs), color = TextSecondary, fontSize = 11.sp)
                Text(if (durationMs > 0) clock(durationMs) else "--:--", color = TextSecondary, fontSize = 11.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main controls: shuffle, previous, play/pause, next, repeat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onShuffle, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.Shuffle, contentDescription = "Shuffle",
                        tint = if (shuffle) GreenAccent else TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = TextPrimary, modifier = Modifier.size(36.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(GreenAccent)
                        .clickable { onPlayPauseToggle() }
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.Black,
                        modifier = Modifier.size(36.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = TextPrimary, modifier = Modifier.size(36.dp))
                }
                IconButton(onClick = onRepeat, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (repeat == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeat == RepeatMode.OFF) TextSecondary else GreenAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Extras: -10s, speed, sleep timer, +10s
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onSkipBackward, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.Replay10, contentDescription = "Skip -10s", tint = TextPrimary, modifier = Modifier.size(28.dp))
                }

                // Speed chip: tap to cycle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (speed != 1f) GreenAccent.copy(alpha = 0.2f) else DarkSurfaceContainer)
                        .clickable {
                            val i = speeds.indexOfFirst { it == speed }
                            onSpeed(speeds[(i + 1) % speeds.size])
                        }
                        .padding(horizontal = 14.dp)
                ) {
                    Text(
                        text = (if (speed % 1f == 0f) speed.toInt().toString() else speed.toString().trimEnd('0')) + "x",
                        color = if (speed != 1f) GreenAccent else TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Sleep timer chip with dropdown
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (sleepRemainingMs > 0) GreenAccent.copy(alpha = 0.2f) else DarkSurfaceContainer)
                            .clickable { showSleepMenu = true }
                            .padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            Icons.Default.Bedtime, contentDescription = "Sleep timer",
                            tint = if (sleepRemainingMs > 0) GreenAccent else TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        if (sleepRemainingMs > 0) {
                            Spacer(Modifier.width(6.dp))
                            Text(clock(sleepRemainingMs), color = GreenAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    DropdownMenu(
                        expanded = showSleepMenu,
                        onDismissRequest = { showSleepMenu = false },
                        modifier = Modifier.background(DarkSurfaceElevated)
                    ) {
                        listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "60 minutes").forEach { (min, label) ->
                            DropdownMenuItem(
                                text = { Text(label, color = TextPrimary) },
                                onClick = { showSleepMenu = false; onSleepTimer(min) }
                            )
                        }
                    }
                }

                IconButton(onClick = onSkipForward, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.Forward10, contentDescription = "Skip +10s", tint = TextPrimary, modifier = Modifier.size(28.dp))
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
