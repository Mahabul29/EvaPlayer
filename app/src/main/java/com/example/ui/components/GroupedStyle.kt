package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DividerDark

/** Position of a row inside a visually grouped card (rows share one rounded card, like Settings). */
enum class GroupPos { Single, First, Middle, Last }

fun groupPos(prevIsRow: Boolean, nextIsRow: Boolean): GroupPos = when {
    prevIsRow && nextIsRow -> GroupPos.Middle
    prevIsRow -> GroupPos.Last
    nextIsRow -> GroupPos.First
    else -> GroupPos.Single
}

fun GroupPos.shape(radius: Dp = 22.dp): Shape = when (this) {
    GroupPos.Single -> RoundedCornerShape(radius)
    GroupPos.First -> RoundedCornerShape(topStart = radius, topEnd = radius)
    GroupPos.Middle -> RoundedCornerShape(0.dp)
    GroupPos.Last -> RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
}

val GroupPos.hasDividerBelow: Boolean get() = this == GroupPos.First || this == GroupPos.Middle

/** Thin inset divider pinned to the bottom of a grouped row. */
@Composable
fun BoxScope.GroupDivider(pos: GroupPos, inset: Dp = 68.dp) {
    if (pos.hasDividerBelow) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxWidth()
                .padding(start = inset)
                .height(1.dp)
                .background(DividerDark.copy(alpha = 0.6f))
        )
    }
}

/**
 * Frosted "glass" card look: a light translucent gradient with a thin bright edge, drawn over the
 * dark page background (works on every Android version, no blur needed).
 */
fun Modifier.glass(shape: Shape, selected: Boolean = false): Modifier = this
    .background(
        brush = if (selected)
            Brush.linearGradient(listOf(Color(0x3300E676), Color(0x1A00E676)))
        else
            Brush.linearGradient(listOf(Color(0x2AFFFFFF), Color(0x0DFFFFFF))),
        shape = shape
    )
    .border(
        width = 0.8.dp,
        brush = Brush.linearGradient(listOf(Color(0x40FFFFFF), Color(0x0FFFFFFF))),
        shape = shape
    )
