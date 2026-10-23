package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import com.example.R
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Right-side panel used by every player popup (audio, subtitles, speed, queue, video controls...).
 *
 * PlayIt style: a compact dark panel that slides in from the RIGHT edge and slides back out.
 * It is drawn inside the player's own layout (NOT in a separate Dialog window), so it opens
 * instantly with no window-creation lag. Tap the dim area outside, the back arrow or press Back to close.
 * It must be called from inside a Box that fills the player (EvaVideoPlayer does this).
 */
@Composable
fun PlayerSidePanel(
    title: String,
    onDismiss: () -> Unit,
    panelWidth: Dp = Dp.Unspecified,
    scrollable: Boolean = true,
    content: @Composable () -> Unit
) {
    val cfg = LocalConfiguration.current
    val landscape = cfg.screenWidthDp > cfg.screenHeightDp
    // Landscape: a slim panel (about 40% of the screen, 300-380dp). Portrait: most of the width.
    val width = if (panelWidth != Dp.Unspecified) panelWidth
        else if (landscape) (cfg.screenWidthDp * 0.40f).coerceIn(300f, 380f).dp
        else (cfg.screenWidthDp * 0.88f).dp
    var visible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { visible = true }
    // Slide back out first, then tell the caller to remove the panel
    val close: () -> Unit = {
        if (visible) {
            visible = false
            scope.launch { delay(180); onDismiss() }
        }
    }
    BackHandler(onBack = close)

    Box(modifier = Modifier.fillMaxSize()) {
        // Dim area: tapping it closes the panel (also swallows touches so the video below is not touched)
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() }
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(tween(180)) { it },
            exit = slideOutHorizontally(tween(160)) { it },
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(width)
                    .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                    .background(Color(0xF2202020))
                    // swallow taps so touching the panel does not close it
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .displayCutoutPadding()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header: back arrow + title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = stringResource(R.string.close), tint = TextPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(title, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // Body. Always scrollable so long lists / the video-controls grid can be pulled up.
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                ) {
                    content()
                }
            }
        }
    }
}

/** Kept under the old name so every existing popup now opens as the right-side panel. */
@Composable
fun PlayerCenterDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) = PlayerSidePanel(title = title, onDismiss = onDismiss, content = content)

@Composable
fun PlayerChoiceRow(
    label: String,
    selected: Boolean,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 13.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    color = if (selected) GreenAccent else TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) Text(subtitle, color = TextSecondary, fontSize = 12.sp)
            }
            if (selected) Icon(Icons.Default.Check, null, tint = GreenAccent, modifier = Modifier.size(20.dp))
        }
        androidx.compose.material3.HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 1.dp)
    }
}
