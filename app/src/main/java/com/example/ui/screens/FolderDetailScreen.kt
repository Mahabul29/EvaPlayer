package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.ui.components.SelectionBottomBar
import com.example.ui.components.SelectionTopBar
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VideoItem
import com.example.ui.components.EvaTopBar
import com.example.ui.components.VideoListCard
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenRoute

@Composable
fun FolderDetailScreen(
    folderName: String,
    folderPath: String,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val displayedVideos by viewModel.displayedVideos.collectAsState()
    val selectedUris by viewModel.selectedUris.collectAsState()
    val isSelecting = selectedUris.isNotEmpty()
    val folderVideos = displayedVideos.filter {
        it.folderPath == folderPath || it.folderName == folderName
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        if (isSelecting) {
            SelectionTopBar(
                selectedCount = selectedUris.size,
                totalCount = folderVideos.size,
                onClose = { viewModel.clearSelection() },
                onSelectAll = { viewModel.selectAll(folderVideos) }
            )
        } else {
            EvaTopBar(
                title = folderName,
                canNavigateBack = true,
                onNavigateBack = { viewModel.navigateBack() },
                showSearchAndSort = false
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
                    text = "No videos in this folder",
                    color = TextSecondary,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(
                    top = 16.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = if (isSelecting) 16.dp else 80.dp
                )
            ) {
                items(folderVideos, key = { it.uriString }) { video ->
                    VideoListCard(
                        video = video,
                        isSelectionMode = isSelecting,
                        isSelected = video.uriString in selectedUris,
                        onLongClick = { viewModel.toggleSelection(video) },
                        onClick = {
                            if (isSelecting) { viewModel.toggleSelection(video); return@VideoListCard }
                            viewModel.navigateTo(
                                ScreenRoute.Player(
                                    video = video,
                                    playlist = folderVideos,
                                    startIndex = folderVideos.indexOf(video)
                                )
                            )
                        },
                        onMenuClick = { viewModel.openActionSheet(video) },
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
            }
        }

        if (isSelecting) {
            SelectionBottomBar(viewModel = viewModel)
        }
    }
}
