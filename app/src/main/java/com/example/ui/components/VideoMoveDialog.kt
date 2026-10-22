package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.theme.DarkSurfaceContainer
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * "Move to…" dialog: pick the storage (Phone memory / SD card), pick an existing folder or create a
 * new one, then tap "Move here".
 */
@Composable
fun VideoMoveDialog(
    videos: List<VideoItem>,
    destinations: List<FolderItem>,
    hasSdCard: Boolean,
    savedSdLabel: String?,
    phoneRoot: String,
    onSelectFolder: (FolderItem) -> Unit,
    onSdCard: (forcePick: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val title = if (videos.size == 1) "Move video to…" else "Move ${videos.size} videos to…"
    var sdTab by remember { mutableStateOf(false) }
    var selectedPath by remember { mutableStateOf<String?>(null) }
    var newFolders by remember { mutableStateOf<List<FolderItem>>(emptyList()) }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    val allDest = newFolders + destinations
    val chosen = allDest.firstOrNull { it.path == selectedPath }
    val canMove = if (sdTab) hasSdCard else chosen != null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = { Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column {
                // Storage selector
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StorageTab("Phone memory", Icons.Default.PhoneAndroid, !sdTab, true, Modifier.weight(1f)) { sdTab = false }
                    StorageTab("SD card", Icons.Default.SdCard, sdTab, hasSdCard, Modifier.weight(1f)) { sdTab = true }
                }
                Spacer(Modifier.height(8.dp))

                if (sdTab) {
                    MoveRow(
                        icon = { Icon(Icons.Default.Folder, null, tint = GreenAccent) },
                        title = savedSdLabel ?: "No folder chosen yet",
                        subtitle = if (savedSdLabel != null) "Videos will be moved here" else "Tap below to pick a folder",
                        titleColor = GreenAccent,
                        onClick = {}
                    )
                    MoveRow(
                        icon = { Icon(Icons.Default.CreateNewFolder, null, tint = TextPrimary) },
                        title = "Choose or create folder…",
                        subtitle = "Opens the SD card folder picker",
                        titleColor = TextPrimary,
                        onClick = { onSdCard(true) }
                    )
                } else {
                    MoveRow(
                        icon = { Icon(Icons.Default.CreateNewFolder, null, tint = GreenAccent) },
                        title = "Create new folder",
                        subtitle = null,
                        titleColor = GreenAccent,
                        onClick = { newName = ""; showCreate = true }
                    )
                    if (allDest.isEmpty()) {
                        Text("No other folder available.", color = TextSecondary, fontSize = 13.sp,
                            modifier = Modifier.padding(top = 6.dp))
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                            items(allDest, key = { it.path }) { dest ->
                                val sel = dest.path == selectedPath
                                MoveRow(
                                    icon = { Icon(Icons.Default.Folder, null, tint = if (sel) GreenAccent else TextSecondary) },
                                    title = dest.name,
                                    subtitle = dest.path,
                                    titleColor = if (sel) GreenAccent else TextPrimary,
                                    selected = sel,
                                    onClick = { selectedPath = dest.path }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canMove,
                onClick = {
                    if (sdTab) onSdCard(savedSdLabel == null) else chosen?.let(onSelectFolder)
                },
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, disabledContainerColor = TextSecondary.copy(alpha = 0.3f))
            ) { Text("Move here", color = androidx.compose.ui.graphics.Color.Black, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) } }
    )

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = DarkSurface,
            title = { Text("New folder", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    placeholder = { Text("Folder name", color = TextSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                        focusedBorderColor = GreenAccent, cursorColor = GreenAccent
                    )
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        val clean = newName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
                        val path = "$phoneRoot/$clean"
                        if (newFolders.none { it.path == path } && destinations.none { it.path == path }) {
                            newFolders = listOf(FolderItem(path = path, name = clean, videoCount = 0, totalSizeBytes = 0L)) + newFolders
                        }
                        selectedPath = path
                        showCreate = false
                    }
                ) { Text("Create", color = GreenAccent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }
}

@Composable
private fun StorageTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint = if (!enabled) TextSecondary.copy(alpha = 0.4f) else if (selected) GreenAccent else TextPrimary
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) GreenAccent.copy(alpha = 0.15f) else DarkSurfaceContainer)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = tint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun MoveRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String?,
    titleColor: androidx.compose.ui.graphics.Color,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) GreenAccent.copy(alpha = 0.12f) else androidx.compose.ui.graphics.Color.Transparent)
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
