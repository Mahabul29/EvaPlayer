package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.decode.VideoFrameDecoder
import coil.request.videoFrameMillis
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import coil.request.ImageRequest
import com.example.data.model.VideoItem
import com.example.ui.theme.DarkSurfaceContainer
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.ProgressTrackDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoListCard(
    video: VideoItem,
    onClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: () -> Unit = {},
    position: GroupPos = GroupPos.Single,
    glass: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(position.shape())
            .then(
                if (glass) Modifier.glass(position.shape(), isSelected)
                else Modifier.background(if (isSelected) GreenAccent.copy(alpha = 0.18f) else DarkSurface)
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail with Duration badge and 2dp resume bar
            Box(
                modifier = Modifier
                    .width(104.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DarkSurfaceContainer)
            ) {
                VideoThumbnail(video)

                // Duration badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = if (video.progressFraction > 0f) 3.dp else 4.dp, end = 4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = video.durationFormatted,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // 2dp resume progress bar along bottom of thumbnail
                if (video.progressFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(ProgressTrackDark)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(video.progressFraction)
                                .height(2.dp)
                                .background(GreenAccent)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Metadata: full-width title, size/format below it, and the 3-dot menu pinned to the
            // bottom-right corner (same height as the size line) like the reference design.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = video.title,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "${video.sizeFormatted} • ${video.format}",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 28.dp)
                    )
                }

                if (isSelectionMode) {
                    SelectionIndicator(
                        isSelected,
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 4.dp, bottom = 4.dp)
                    )
                } else {
                    IconButton(
                        onClick = onMenuClick,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        GroupDivider(position, inset = 124.dp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoGridCard(
    video: VideoItem,
    onClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: () -> Unit = {},
    glass: Boolean = false
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (glass) Color.Transparent
            else if (isSelected) GreenAccent.copy(alpha = 0.18f) else DarkSurface
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(if (glass) Modifier.glass(RoundedCornerShape(10.dp), isSelected) else Modifier)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                    .background(DarkSurfaceContainer)
            ) {
                VideoThumbnail(video)

                if (isSelectionMode) {
                    SelectionIndicator(
                        isSelected,
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    )
                }

                // Duration badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = if (video.progressFraction > 0f) 4.dp else 6.dp, end = 6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = video.durationFormatted,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // 2dp resume progress bar
                if (video.progressFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(ProgressTrackDark)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(video.progressFraction)
                                .height(2.dp)
                                .background(GreenAccent)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${video.sizeFormatted} • ${video.format}",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isSelectionMode) {
                    IconButton(
                        onClick = onMenuClick,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionIndicator(isSelected: Boolean, modifier: Modifier = Modifier) {
    Icon(
        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
        contentDescription = if (isSelected) "Selected" else "Not selected",
        tint = if (isSelected) GreenAccent else Color.White.copy(alpha = 0.8f),
        modifier = modifier.size(24.dp)
    )
}

/** In-memory thumbnail cache (about 1/10 of the app heap) so scrolling back is instant. */
private object ThumbCache {
    val cache = object : android.util.LruCache<String, android.graphics.Bitmap>(
        (Runtime.getRuntime().maxMemory() / 10).toInt().coerceAtLeast(8 * 1024 * 1024)
    ) {
        override fun sizeOf(key: String, value: android.graphics.Bitmap) = value.byteCount
    }
    /** At most 3 frames are decoded at the same time, so fast scrolling never freezes the phone. */
    val gate = kotlinx.coroutines.sync.Semaphore(3)
}

private fun frameBrightness(b: android.graphics.Bitmap): Float {
    var sum = 0f
    var n = 0
    val stepX = (b.width / 12).coerceAtLeast(1)
    val stepY = (b.height / 8).coerceAtLeast(1)
    var y = 0
    while (y < b.height) {
        var x = 0
        while (x < b.width) {
            val c = b.getPixel(x, y)
            sum += 0.299f * android.graphics.Color.red(c) + 0.587f * android.graphics.Color.green(c) + 0.114f * android.graphics.Color.blue(c)
            n++
            x += stepX
        }
        y += stepY
    }
    return if (n == 0) 0f else sum / n
}

/**
 * Grabs a representative frame: tries several points of the video (10%, 25%, 50%, 2%) and keeps the first one
 * that is not (almost) black, otherwise the brightest. Many videos start with a black intro, which is why some
 * thumbnails used to look empty.
 */
private fun extractThumbnail(context: android.content.Context, video: VideoItem): android.graphics.Bitmap? {
    val r = android.media.MediaMetadataRetriever()
    try {
        val file = java.io.File(video.path)
        if (video.path.isNotEmpty() && file.exists()) r.setDataSource(video.path)
        else r.setDataSource(context, android.net.Uri.parse(video.uriString.ifEmpty { video.path }))
        val durationMs = video.durationMs.takeIf { it > 0 }
            ?: r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val fractions = if (durationMs > 0) listOf(0.10, 0.25, 0.50, 0.02) else listOf(0.0)
        var best: android.graphics.Bitmap? = null
        var bestLuma = -1f
        for (f in fractions) {
            val us = (durationMs * 1000L * f).toLong()
            val raw: android.graphics.Bitmap? = try {
                if (android.os.Build.VERSION.SDK_INT >= 27) {
                    r.getScaledFrameAtTime(us, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 360, 220)
                } else {
                    r.getFrameAtTime(us, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let {
                        android.graphics.Bitmap.createScaledBitmap(it, 360, (360f * it.height / it.width).toInt().coerceAtLeast(1), true)
                    }
                }
            } catch (e: Exception) { null }
            if (raw == null) continue
            val luma = frameBrightness(raw)
            if (luma >= 28f) return raw
            if (luma > bestLuma) { bestLuma = luma; best = raw }
        }
        return best
    } catch (e: Exception) {
        return null
    } finally {
        try { r.release() } catch (_: Exception) { }
    }
}

/** Real video-frame thumbnail (skips black frames). Shows the play-icon placeholder until a frame is ready. */
@Composable
fun VideoThumbnail(video: VideoItem, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val key = "thumb:${video.uriString.ifEmpty { video.path }}"
    val bitmap by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(ThumbCache.cache.get(key), key) {
        if (value == null) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                ThumbCache.gate.acquire()
                try {
                    extractThumbnail(context, video)?.also { ThumbCache.cache.put(key, it) }
                } finally {
                    ThumbCache.gate.release()
                }
            }
        }
    }
    val loaded = bitmap != null
    Box(modifier = modifier.fillMaxSize()) {
        bitmap?.let { bmp ->
            androidx.compose.foundation.Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (!loaded) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
