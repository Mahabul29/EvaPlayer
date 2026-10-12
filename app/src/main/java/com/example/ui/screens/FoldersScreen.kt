package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FolderItem
import com.example.data.model.VideoItem
import com.example.ui.components.EvaTopBar
import com.example.ui.components.FolderCard
import com.example.ui.components.HistoryRowSection
import com.example.ui.components.QuickActionRow
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainTab
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenRoute

@Composable
fun FoldersScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val displayedFolders by viewModel.displayedFolders.collectAsState()
    val historyVideos by viewModel.displayedHistoryVideos.collectAsState()
    val isSearchOpen by viewModel.isSearchOpen.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortMode by viewModel.sortMode.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Top Bar
        EvaTopBar(
            title = "EvaPlayer",
            isSearchOpen = isSearchOpen,
            searchQuery = searchQuery,
            onSearchQueryChange = { viewModel.setSearchQuery(it) },
            onSearchToggle = { viewModel.setSearchOpen(it) },
            sortMode = sortMode,
            onSortModeChange = { viewModel.setSortMode(it) },
            onSettingsClick = { viewModel.selectTab(MainTab.SETTINGS) }
        )

        // Quick-action row directly under the title
        QuickActionRow(
            onMusicClick = { viewModel.navigateTo(ScreenRoute.Music) },
            onUrlStreamClick = { viewModel.navigateTo(ScreenRoute.UrlStream) },
            onFileTransferClick = { viewModel.navigateTo(ScreenRoute.FileTransfer) },
            onPlaylistsClick = { viewModel.navigateTo(ScreenRoute.Playlists) },
            onFavoritesClick = { viewModel.navigateTo(ScreenRoute.Favorites) },
            onHideVideosClick = { viewModel.navigateTo(ScreenRoute.HiddenVideos) },
            onPrivacyClick = { viewModel.navigateTo(ScreenRoute.PrivacySettings) },
            onStorageClick = { viewModel.navigateTo(ScreenRoute.Storage) }
        )

        Spacer(modifier = Modifier.height(2.dp))

        // Folders list with History Row at top
        if (displayedFolders.isEmpty() && historyVideos.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 80.dp)
            ) {
                Text(
                    text = if (searchQuery.isNotEmpty()) "No results found" else "No video folders found",
                    color = TextSecondary,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 80.dp // nav height (64dp) + 16dp
                )
            ) {
                // History Row at top
                if (historyVideos.isNotEmpty() && searchQuery.isEmpty()) {
                    item {
                        HistoryRowSection(
                            historyVideos = historyVideos,
                            onVideoClick = { video ->
                                viewModel.navigateTo(ScreenRoute.Player(video = video, playlist = historyVideos))
                            },
                            onClearHistory = { viewModel.clearPlaybackHistory() },
                            onRemoveFromHistory = { video -> viewModel.removeFromHistory(video.uriString) },
                            onPlayFromStart = { video ->
                                viewModel.navigateTo(ScreenRoute.Player(video = video.copy(lastPositionMs = 0L), playlist = historyVideos))
                            }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // Section title
                item {
                    Text(
                        text = "Folders (${displayedFolders.size})",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                // Folder Cards
                items(displayedFolders, key = { it.path }) { folder ->
                    FolderCard(
                        folder = folder,
                        onClick = {
                            viewModel.navigateTo(ScreenRoute.FolderDetail(folder.name, folder.path))
                        },
                        onLongClick = {
                            viewModel.hideFolder(folder.path)
                        },
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
            }
        }
    }
}
