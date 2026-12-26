package com.example.ui.components

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SdCardStorage
import com.example.data.UrlDownloads
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Asks where a URL download should be saved (phone storage or SD card), then starts it.
 * [onMessage] receives a short status text to show as a toast.
 */
@Composable
fun DownloadLocationDialog(
    url: String,
    title: String,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val hasSd = SdCardStorage.hasSdCard(context)
    val savedTree = SdCardStorage.savedTree(context)

    fun begin(toSd: Boolean) {
        val err = UrlDownloads.start(context, url, title, toSd)
        onMessage(err ?: if (toSd) "Download started (saving to SD card)" else "Download started")
        onDismiss()
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            SdCardStorage.saveTree(context, uri)
            begin(true)
        }
    }
    fun pickSdFolder() {
        onMessage("Pick or create a folder on the SD card, then tap \"Use this folder\"")
        try {
            picker.launch(SdCardStorage.pickerIntent(context))
        } catch (_: Exception) {
            onMessage("Could not open the folder picker")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = { Text("Save download to", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column {
                LocationRow(
                    icon = { Icon(Icons.Default.PhoneAndroid, null, tint = GreenAccent) },
                    title = "Phone storage",
                    subtitle = "Movies/CastPlayer/Downloads",
                    onClick = { begin(false) }
                )
                if (hasSd) {
                    LocationRow(
                        icon = { Icon(Icons.Default.SdCard, null, tint = GreenAccent) },
                        title = "SD card",
                        subtitle = savedTree?.let { SdCardStorage.treeLabel(it) } ?: "Choose a folder on the SD card",
                        onClick = { if (savedTree != null) begin(true) else pickSdFolder() }
                    )
                    if (savedTree != null) {
                        LocationRow(
                            icon = { Icon(Icons.Default.SdCard, null, tint = TextSecondary) },
                            title = "Choose another SD card folder…",
                            subtitle = null,
                            onClick = { pickSdFolder() }
                        )
                    }
                } else {
                    Text(
                        "No SD card detected.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) } }
    )
}

@Composable
private fun LocationRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(subtitle, color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
