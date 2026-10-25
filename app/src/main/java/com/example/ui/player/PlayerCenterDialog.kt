package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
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
 * It slides in from the right edge, full height; tapping outside or "Close" slides it back out.
 * [scrollable] = false lets the content manage its own scrolling (e.g. a lazy grid or list).
 */
@Composable
fun PlayerSidePanel(
    title: String,
    onDismiss: () -> Unit,
    panelWidth: Dp = Dp.Unspecified,
    scrollable: Boolean = true,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    LaunchedEffect(Unit) { visible = true }
    // Slide back out first, then tell the caller to remove the panel
    val close: () -> Unit = {
        if (visible) {
            visible = false
            scope.launch { delay(220); onDismiss() }
        }
    }
    BackHandler(onBack = close)

    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        // Make the dialog window cover the whole screen so the panel is pinned to the real right edge
        val view = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.SideEffect {
            (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.apply {
                setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundDrawableResource(android.R.color.transparent)
                setGravity(android.view.Gravity.END or android.view.Gravity.TOP)
                addFlags(android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
                if (android.os.Build.VERSION.SDK_INT >= 28) {
                    attributes = attributes.apply {
                        layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
            }
        }
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() }
        ) {
            // Landscape: half of the screen. Portrait: most of the width.
            val panelW = if (panelWidth != Dp.Unspecified) panelWidth
                else maxWidth * (if (maxWidth > maxHeight) 0.5f else 0.85f) // exactly the right half in landscape
            val glassShape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp)
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(
                    visible = visible,
                    enter = slideInHorizontally(tween(220)) { it + 200 },
                    exit = slideOutHorizontally(tween(200)) { it + 200 },
                    // Pinned to the RIGHT edge of the screen
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(panelW)
                            // Glass panel: rounded inner edge, soft white-tinted gradient and a light rim,
                            // translucent so the video shows through
                            .clip(glassShape)
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0xB8383C40), Color(0xA6202326), Color(0xB3181A1C))
                                )
                            )
                            .border(
                                1.dp,
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0x55FFFFFF), Color(0x14FFFFFF), Color(0x33FFFFFF))
                                ),
                                glassShape
                            )
                            // swallow taps so touching the panel does not close it
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                            // The window is full-screen (NO_LIMITS), so keep the content clear of the
                            // status / navigation bars; otherwise the last rows are hidden under them.
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        // Header: back arrow + title
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() }
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Icon(Icons.Default.ArrowBackIosNew, contentDescription = stringResource(R.string.close), tint = TextPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = true)
                                .fillMaxWidth()
                                .then(if (scrollable) Modifier.verticalScroll(scrollState) else Modifier)
                        ) {
                            content()
                            // Extra room at the end so the last item can always be scrolled fully into view
                            if (scrollable) Spacer(Modifier.height(32.dp))
                        }
                    }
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
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    color = if (selected) GreenAccent else TextPrimary,
                    fontSize = 17.sp,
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
