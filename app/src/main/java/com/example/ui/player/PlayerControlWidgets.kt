package com.example.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Replay30
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Thin seek / volume bar (3dp track, small thumb), same look as the CastFlix player.
 * [markers] are positions (0..1) drawn on the track, used for A-B repeat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CompactSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    markers: List<Float> = emptyList()
) {
    val v = value.coerceIn(0f, 1f)
    Slider(
        value = v,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        modifier = modifier.height(20.dp),
        thumb = {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        },
        track = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .drawWithContent {
                        drawContent()
                        markers.forEach { m ->
                            drawRect(
                                color = Color.Yellow,
                                topLeft = Offset(size.width * m.coerceIn(0f, 1f) - 1.dp.toPx(), -3.dp.toPx()),
                                size = Size(2.dp.toPx(), size.height + 6.dp.toPx())
                            )
                        }
                    }
                    .background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(v)
                        .height(3.dp)
                        .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.75f), accent)))
                )
            }
        }
    )
}

/** Big dark round skip button. 5 / 10 / 30 seconds have their own icons, other values show a number. */
@Composable
internal fun SkipRoundButton(seconds: Int, isForward: Boolean, box: Dp, onClick: () -> Unit) {
    val exact = when (seconds) {
        5 -> if (isForward) Icons.Default.Forward5 else Icons.Default.Replay5
        10 -> if (isForward) Icons.Default.Forward10 else Icons.Default.Replay10
        30 -> if (isForward) Icons.Default.Forward30 else Icons.Default.Replay30
        else -> null
    }
    val description = (if (isForward) "Forward " else "Back ") + "$seconds seconds"
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(box)
            .clip(CircleShape)
            .background(Color(0xFF0A0F1E).copy(alpha = 0.85f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = exact ?: Icons.Default.Replay,
                contentDescription = description,
                tint = Color.White,
                modifier = Modifier
                    .size(box * 0.62f)
                    .graphicsLayer { scaleX = if (exact == null && isForward) -1f else 1f }
            )
            if (exact == null) {
                Text("$seconds", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Plain icon button used in the bottom control row. */
@Composable
internal fun BareControl(
    icon: ImageVector,
    description: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(44.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(26.dp)
        )
    }
}
