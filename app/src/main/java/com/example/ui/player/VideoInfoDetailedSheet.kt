package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import com.example.data.model.VideoItem
import com.example.ui.theme.DividerDark
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val InfoLabel = Color(0xFF8FA6D6)

private fun codecName(f: Format?): String? {
    val mime = f?.sampleMimeType ?: return null
    return when (mime) {
        MimeTypes.VIDEO_H264 -> "H.264 (AVC)"
        MimeTypes.VIDEO_H265 -> "H.265 (HEVC)"
        MimeTypes.VIDEO_VP9 -> "VP9"
        MimeTypes.VIDEO_AV1 -> "AV1"
        MimeTypes.VIDEO_MP4V -> "MPEG-4"
        MimeTypes.AUDIO_AAC -> "AAC"
        MimeTypes.AUDIO_AC3 -> "Dolby Digital (AC-3)"
        MimeTypes.AUDIO_E_AC3 -> "Dolby Digital Plus"
        MimeTypes.AUDIO_OPUS -> "Opus"
        MimeTypes.AUDIO_MPEG -> "MP3"
        MimeTypes.AUDIO_VORBIS -> "Vorbis"
        MimeTypes.AUDIO_FLAC -> "FLAC"
        else -> mime.substringAfter('/').uppercase()
    }
}

private fun bitrateText(bps: Int): String? =
    if (bps <= 0) null else if (bps >= 1_000_000) "%.1f Mbps".format(bps / 1_000_000f) else "${bps / 1000} kbps"

/** Compact "Video Information" card: file details plus real codec / bitrate / frame-rate info from the player. */
@Composable
fun VideoInfoDetailedSheet(
    video: VideoItem,
    videoFormat: Format? = null,
    audioFormat: Format? = null,
    onDismiss: () -> Unit
) {
    val maxH = (LocalConfiguration.current.screenHeightDp * 0.9f).dp
    val file = File(video.path)
    val modified = if (video.dateModified > 0)
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(video.dateModified * 1000)) else null
    val resolution = if (videoFormat != null && videoFormat.width > 0 && videoFormat.height > 0)
        "${videoFormat.width} × ${videoFormat.height}" else video.resolution
    val fps = videoFormat?.frameRate?.takeIf { it > 0f }?.let { "%.2f fps".format(it).replace(".00 fps", " fps") }
    val channels = audioFormat?.channelCount?.takeIf { it > 0 }?.let {
        when (it) { 1 -> "Mono"; 2 -> "Stereo"; 6 -> "5.1"; 8 -> "7.1"; else -> "$it ch" }
    }
    val sampleRate = audioFormat?.sampleRate?.takeIf { it > 0 }?.let { "${it / 1000f} kHz".replace(".0 kHz", " kHz") }

    val rows = listOf(
        "Format" to video.format,
        "Size" to video.sizeFormatted,
        "Duration" to video.durationFormatted,
        "Resolution" to resolution,
        "Frame rate" to fps,
        "Video codec" to codecName(videoFormat),
        "Video bitrate" to videoFormat?.let { bitrateText(if (it.averageBitrate > 0) it.averageBitrate else it.bitrate) },
        "Audio codec" to codecName(audioFormat),
        "Audio" to listOfNotNull(channels, sampleRate, audioFormat?.let { bitrateText(if (it.averageBitrate > 0) it.averageBitrate else it.bitrate) })
            .joinToString(" • ").ifBlank { null },
        "Modified" to modified
    ).filter { !it.second.isNullOrBlank() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = Color(0xFA0E1630),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color(0xFF2A3F73)),
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .widthIn(max = 520.dp)
                .heightIn(max = maxH)
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Video Information", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.padding(top = 6.dp))
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    InfoCell("Title", video.title)
                    HorizontalDivider(color = DividerDark)
                    InfoCell("File path", video.path.ifBlank { video.uriString })
                    HorizontalDivider(color = DividerDark)
                    if (file.parent != null) {
                        InfoCell("Folder", video.folderName.ifBlank { file.parentFile?.name ?: "" })
                        HorizontalDivider(color = DividerDark)
                    }
                    rows.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { (l, v) -> InfoCell(l, v ?: "", Modifier.weight(1f)) }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                        HorizontalDivider(color = DividerDark)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close", color = GreenAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
                }
            }
        }
    }
}

@Composable
private fun InfoCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 6.dp)) {
        Text(label, color = InfoLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Text(value.ifBlank { "—" }, color = TextPrimary, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}
