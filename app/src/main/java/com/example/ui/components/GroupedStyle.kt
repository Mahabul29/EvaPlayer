package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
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
