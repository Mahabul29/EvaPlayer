package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FolderItem
import com.example.data.model.VideoItem
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/** "Move to…" dialog for one or many videos: phone folders, or the SD card. */
@Composable
fun VideoMoveDialog(
    videos: List<VideoItem>,
    destinations: List<FolderItem>,
    hasSdCard: Boolean,
    savedSdLabel: String?,
    onSelectFolder: (FolderItem) -> Unit,
    onSdCard: (forcePick: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val title = if (videos.size == 1) "Move video to…" else "Move ${videos.size} videos to…"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = { Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column {
                if (hasSdCard) {
                    MoveRow(
                        icon = { Icon(Icons.Default.SdCard, null, tint = GreenAccent) },
                        title = "SD card",
                        subtitle = savedSdLabel ?: "Choose a folder on the SD card",
                        titleColor = GreenAccent,
                        onClick = { onSdCard(false) }
                    )
                    if (savedSdLabel != null) {
                        MoveRow(
                            icon = { Icon(Icons.Default.SdCard, null, tint = TextSecondary) },
                            title = "Choose another SD card folder…",
                            subtitle = null,
                            titleColor = TextPrimary,
                            onClick = { onSdCard(true) }
                        )
                    }
                } else {
                    Text(
                        "No SD card detected. Insert one to move videos there.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Text(
                    "PHONE STORAGE",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                )
                if (destinations.isEmpty()) {
                    Text("No other folder available.", color = TextSecondary, fontSize = 13.sp)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(destinations, key = { it.path }) { dest ->
                            MoveRow(
                                icon = { Icon(Icons.Default.Folder, null, tint = TextSecondary) },
                                title = dest.name,
                                subtitle = dest.path,
                                titleColor = TextPrimary,
                                onClick = { onSelectFolder(dest) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) } }
    )
}

@Composable
private fun MoveRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String?,
    titleColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        icon()
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = titleColor, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
