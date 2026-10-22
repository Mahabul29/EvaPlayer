package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SelectionBottomBar
import com.example.ui.components.SortBottomSheet
import com.example.ui.components.VideoGridCard
import com.example.ui.components.VideoListCard
import com.example.ui.components.VideoSelectionTopBar
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenRoute

/**
 * Folder contents. Top action bar (back, title, 3-dot) plus a sub-row with
 * list/grid toggle and the Sort-by sheet (Name / Date / Length / Size, A to Z / Z to A).
 */
@Composable
fun FolderDetailScreen(
    folderName: String,
    folderPath: String,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val displayedVideos by viewModel.displayedVideos.collectAsState()
    val selectedUris by viewModel.selectedUris.collectAsState()
    val sortMode by viewModel.sortMode.collectAsState()
    val isGrid by viewModel.isVideoGrid.collectAsState()
    val isSelecting = selectedUris.isNotEmpty()
    // Storage filter: null = everything, else phone memory or SD card only
    var storage by remember(folderPath) { mutableStateOf<StorageFilter?>(null) }
    val folderVideos = displayedVideos.filter {
        (it.folderPath == folderPath || it.folderName == folderName) &&
            when (storage) {
                StorageFilter.PHONE -> !isOnSdCard(it.path.ifEmpty { it.folderPath })
                StorageFilter.SD -> isOnSdCard(it.path.ifEmpty { it.folderPath })
                null -> true
            }
    }
    val allDownloads by com.example.data.UrlDownloads.items.collectAsState()
    val downloadsHere = allDownloads.filter {
        it.isActive && java.io.File(it.path).parent?.trimEnd('/') == folderPath.trimEnd('/') &&
            when (storage) {
                StorageFilter.PHONE -> !it.onSd
                StorageFilter.SD -> it.onSd
                null -> true
            }
    }

    var showMenu by remember { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        if (isSelecting) {
            VideoSelectionTopBar(viewModel = viewModel, videos = folderVideos)
        } else {
            Surface(
                color = DarkSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(56.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.navigateBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text(
                        text = folderName,
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp)
                    )
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More", tint = TextPrimary)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(DarkSurfaceElevated)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Sort by", color = TextPrimary) },
                                onClick = { showMenu = false; showSort = true }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isGrid) "List view" else "Grid view", color = TextPrimary) },
                                onClick = { showMenu = false; viewModel.toggleVideoGrid() }
                            )
                            DropdownMenuItem(
                                text = { Text("Select all", color = TextPrimary) },
                                onClick = { showMenu = false; viewModel.selectAll(folderVideos) }
                            )
                            DropdownMenuItem(
                                text = { Text("Refresh", color = TextPrimary) },
                                onClick = { showMenu = false; viewModel.refreshMedia() }
                            )
                        }
                    }
                }
            }

            // Sub-row: storage location (phone memory / SD card) + view toggle + sort
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StorageChip(
                        label = "Phone memory",
                        icon = Icons.Default.PhoneAndroid,
                        selected = storage == StorageFilter.PHONE,
                        onClick = { storage = if (storage == StorageFilter.PHONE) null else StorageFilter.PHONE }
                    )
                    StorageChip(
                        label = "SD card",
                        icon = Icons.Default.SdCard,
                        selected = storage == StorageFilter.SD,
                        onClick = { storage = if (storage == StorageFilter.SD) null else StorageFilter.SD }
                    )
                }
                IconButton(onClick = { viewModel.toggleVideoGrid() }) {
                    Icon(
                        imageVector = if (isGrid) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                        contentDescription = "Toggle list / grid",
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(onClick = { showSort = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = "Sort",
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (downloadsHere.isNotEmpty() && !isSelecting) {
            DownloadingHere(
                downloads = downloadsHere,
                onPlay = { d ->
                    val uri = com.example.data.UrlDownloads.playbackUri(d).toString()
                    val video = com.example.data.model.VideoItem(
                        id = "dl_${d.id}",
                        title = d.name,
                        path = uri,
                        uriString = uri,
                        durationMs = 0L,
                        sizeBytes = d.totalBytes.coerceAtLeast(0L),
                        dateModified = System.currentTimeMillis() / 1000,
                        folderName = folderName,
                        folderPath = folderPath,
                        format = d.name.substringAfterLast('.', "mp4").uppercase()
                    )
                    viewModel.navigateTo(ScreenRoute.Player(video = video))
                }
            )
        }

        if (folderVideos.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 80.dp)
            ) {
                Text(
                    when (storage) {
                        StorageFilter.PHONE -> "No videos in phone memory"
                        StorageFilter.SD -> "No videos on the SD card"
                        null -> "No videos in this folder"
                    },
                    color = TextSecondary,
                    fontSize = 15.sp
                )
            }
        } else {
            val bottomPad = if (isSelecting) 16.dp else 80.dp
            val openVideo: (com.example.data.model.VideoItem) -> Unit = { video ->
                viewModel.navigateTo(
                    ScreenRoute.Player(
                        video = video,
                        playlist = folderVideos,
                        startIndex = folderVideos.indexOf(video)
                    )
                )
            }
            val feed = com.example.ads.withAdSlots(folderVideos, com.example.ads.AdMobConfig.FOLDER_VIDEO_EVERY, com.example.ads.AdMobConfig.FOLDER_VIDEO_MAX_ADS)
            if (isGrid) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        feed,
                        key = { e -> when (e) {
                            is com.example.ads.FeedEntry.Item -> e.value.uriString
                            is com.example.ads.FeedEntry.AdSlot -> "folder_grid_ad_${e.index}"
                        } },
                        span = { e -> if (e is com.example.ads.FeedEntry.AdSlot) GridItemSpan(maxLineSpan) else GridItemSpan(1) }
                    ) { entry ->
                        when (entry) {
                            is com.example.ads.FeedEntry.AdSlot ->
                                com.example.ads.InFeedAd(slotKey = "folder_grid_${entry.index}", small = true)
                            is com.example.ads.FeedEntry.Item -> {
                                val video = entry.value
                        VideoGridCard(
                            video = video,
                            isSelectionMode = isSelecting,
                            isSelected = video.uriString in selectedUris,
                            onLongClick = { viewModel.toggleSelection(video) },
                            onClick = {
                                if (isSelecting) viewModel.toggleSelection(video) else openVideo(video)
                            },
                            onMenuClick = { viewModel.openActionSheet(video) }
                        )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad)
                ) {
                    items(
                        feed,
                        key = { e -> when (e) {
                            is com.example.ads.FeedEntry.Item -> e.value.uriString
                            is com.example.ads.FeedEntry.AdSlot -> "folder_list_ad_${e.index}"
                        } }
                    ) { entry ->
                        when (entry) {
                            is com.example.ads.FeedEntry.AdSlot ->
                                com.example.ads.InFeedAd(slotKey = "folder_list_${entry.index}", small = true)
                            is com.example.ads.FeedEntry.Item -> {
                                val video = entry.value
                        VideoListCard(
                            video = video,
                            isSelectionMode = isSelecting,
                            isSelected = video.uriString in selectedUris,
                            onLongClick = { viewModel.toggleSelection(video) },
                            onClick = {
                                if (isSelecting) viewModel.toggleSelection(video) else openVideo(video)
                            },
                            onMenuClick = { viewModel.openActionSheet(video) },
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                            }
                        }
                    }
                }
            }
        }

        if (isSelecting) {
            SelectionBottomBar(viewModel = viewModel, visibleVideos = folderVideos)
        }
    }

    if (showSort) {
        SortBottomSheet(
            current = sortMode,
            onApply = { viewModel.setSortMode(it) },
            onDismiss = { showSort = false }
        )
    }
}

private enum class StorageFilter { PHONE, SD }

/** Anything under /storage/<volume> that is not the phone's own storage is treated as the SD card. */
private fun isOnSdCard(path: String): Boolean =
    path.startsWith("/storage/") && !path.startsWith("/storage/emulated") && !path.startsWith("/storage/self")

@Composable
private fun StorageChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
        color = if (selected) com.example.ui.theme.GreenAccent else DarkSurface,
        modifier = Modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) androidx.compose.ui.graphics.Color.Black else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 5.dp))
            Text(
                label,
                color = if (selected) androidx.compose.ui.graphics.Color.Black else TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

/** Videos that are still downloading into this folder. They can already be played. */
@Composable
private fun DownloadingHere(
    downloads: List<com.example.data.UrlDownloads.Item>,
    onPlay: (com.example.data.UrlDownloads.Item) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        downloads.forEach { d ->
            Surface(
                color = DarkSurface,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(d.name, color = TextPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { d.progress },
                            color = com.example.ui.theme.GreenAccent,
                            trackColor = DarkSurfaceElevated,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
                        )
                        Text(
                            "Downloading ${(d.progress * 100).toInt()}%" + if (d.canPlayNow) "  •  tap play to watch now" else "",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = { onPlay(d) }, enabled = d.canPlayNow) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Play while downloading",
                            tint = if (d.canPlayNow) com.example.ui.theme.GreenAccent else TextSecondary
                        )
                    }
                }
            }
        }
    }
}
