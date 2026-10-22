package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import com.example.ui.theme.DividerDark
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.EvaTopBar
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceContainer
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenRoute
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsState()

    var showDialogType by remember { mutableStateOf<String?>(null) }

    var query by remember { mutableStateOf("") }
    var currentIcon by remember { mutableStateOf(com.example.AppIconManager.current(context)) }

    val secAppearance = stringResource(R.string.section_appearance)
    val secAudio = stringResource(R.string.section_audio)
    val secScreen = stringResource(R.string.section_screen)
    val secMore = "More"
    val secAbout = "About"

    val entries = listOf(
        // === APPEARANCE ===
        SettingEntry(secAppearance, Icons.Default.Palette, stringResource(R.string.theme), stringResource(R.string.theme_sub),
            value = settings.theme, onClick = { showDialogType = "THEME" }),
        SettingEntry(secAppearance, Icons.Default.ColorLens, stringResource(R.string.accent_color), stringResource(R.string.accent_color_sub),
            value = settings.accentColor, onClick = { showDialogType = "ACCENT" }),
        SettingEntry(secAppearance, Icons.Default.Language, stringResource(R.string.display_language), stringResource(R.string.display_language_sub),
            value = settings.displayLanguage, onClick = { showDialogType = "LANGUAGE" }),
        SettingEntry(secAppearance, Icons.Default.Apps, "App Icon", "Change the EvaPlayer icon on your home screen",
            value = currentIcon.label, onClick = { showDialogType = "APP_ICON" }),

        // === AUDIO ===
        SettingEntry(secAudio, Icons.Default.VolumeUp, stringResource(R.string.audio_boost), stringResource(R.string.audio_boost_sub),
            value = "${settings.audioBoostPercent}%", onClick = { showDialogType = "AUDIO_BOOST" }),
        SettingEntry(secAudio, Icons.Default.Timer, stringResource(R.string.audio_delay), stringResource(R.string.audio_delay_sub),
            value = "${settings.audioDelayMs} ms", onClick = { showDialogType = "AUDIO_DELAY" }),
        SettingEntry(secAudio, Icons.Default.Headphones, "Background Playback", "Continue playing audio when screen is off or in background",
            checked = settings.backgroundPlayback,
            onToggle = { coroutineScope.launch { viewModel.settingsRepo.updateBackgroundPlayback(it) } }),
        SettingEntry(secAudio, Icons.Default.Headphones, "Pause When Disconnected", "Pause playback when headphones or Bluetooth disconnect",
            checked = settings.pauseOnHeadphoneDisconnect,
            onToggle = { coroutineScope.launch { viewModel.settingsRepo.updatePauseOnHeadphoneDisconnect(it) } }),
        SettingEntry(secAudio, Icons.Default.Timer, "Skip Duration", "Double-tap seek interval",
            value = "${settings.skipDurationSeconds}s", onClick = { showDialogType = "SKIP_DURATION" }),

        // === SCREEN ===
        SettingEntry(secScreen, Icons.Default.ScreenRotation, "Orientation", "Playback screen orientation",
            value = settings.orientation, onClick = { showDialogType = "ORIENTATION" }),
        SettingEntry(secScreen, Icons.Default.ScreenRotation, "Keep Screen On", "Prevent screen from sleeping during playback",
            checked = settings.keepScreenOn,
            onToggle = { coroutineScope.launch { viewModel.settingsRepo.updateKeepScreenOn(it) } }),
        SettingEntry(secScreen, Icons.Default.PictureInPicture, "Picture-in-Picture", "Floating player when exiting to home",
            checked = settings.pipEnabled,
            onToggle = { coroutineScope.launch { viewModel.settingsRepo.updatePipEnabled(it) } }),
        SettingEntry(secScreen, Icons.Default.Info, "Show Battery & Time", "Display status in player overlay",
            checked = settings.showBatteryAndTime,
            onToggle = { coroutineScope.launch { viewModel.settingsRepo.updateShowBatteryAndTime(it) } }),

        // === MORE ===
        SettingEntry(secMore, Icons.Default.Subtitles, "Subtitles", "Text size, color, background & position",
            value = "Custom", onClick = { viewModel.navigateTo(ScreenRoute.SubtitleSettings) }),
        SettingEntry(secMore, Icons.Default.Security, "Privacy & Storage", "App lock PIN, history & hidden items",
            value = if (settings.appLockEnabled) "Locked" else "Unlocked",
            onClick = { viewModel.navigateTo(ScreenRoute.PrivacySettings) }),

        // === ABOUT ===
        SettingEntry(secAbout, Icons.Default.Info, "EvaPlayer Version", "Native Media3 Android Engine",
            value = "v1.0.0", onClick = { viewModel.showToast("EvaPlayer v1.0.0 - Up to date") }),
        SettingEntry(secAbout, Icons.Default.Star, "Rate App", "Support EvaPlayer development",
            value = "5.0 ★", onClick = { viewModel.showToast("Thank you for your rating!") }),
        SettingEntry(secAbout, Icons.Default.Share, "Share App", "Tell your friends about EvaPlayer",
            onClick = {
                val sendIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, "Check out EvaPlayer - The ultimate native Android media player!")
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share EvaPlayer"))
            })
    )

    // Extra words people may search for (synonyms), keyed by the entry title
    val synonyms = mapOf(
        "Subtitles" to "subtitle caption captions cc srt text size color font",
        "Privacy & Storage" to "privacy storage pin lock password hidden history biometric fingerprint private",
        "App Icon" to "icon launcher logo home screen blue green red dark",
        "Theme" to "dark light amoled black mode appearance",
        "Accent Color" to "colour color blue green red purple orange pink",
        "Display Language" to "language bangla hindi english translate",
        "Audio Boost" to "volume loud sound boost",
        "Audio Delay" to "sync delay lip",
        "Skip Duration" to "seek double tap forward backward",
        "Orientation" to "rotate rotation landscape portrait",
        "Picture-in-Picture" to "pip floating mini window",
        "Keep Screen On" to "awake wake sleep",
        "Show Battery & Time" to "clock battery status",
        "Background Playback" to "background audio screen off",
        "Pause When Disconnected" to "headphone bluetooth earphone disconnect"
    )
    // Every word typed must match the title, subtitle, section or a synonym
    val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val grouped = (if (words.isEmpty()) entries else entries.filter { e ->
        val hay = (e.title + " " + e.subtitle + " " + e.section + " " + (synonyms[e.title] ?: "") + " " + (e.value ?: "")).lowercase()
        words.all { hay.contains(it) }
    }).groupBy { it.section }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 28.dp, start = 16.dp, end = 16.dp, bottom = 24.dp)
        ) {
            item(key = "title") {
                Text(
                    text = "Settings",
                    color = TextPrimary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(start = 4.dp, bottom = 16.dp)
                )
            }
            item(key = "search") {
                SettingsSearchField(query = query, onQueryChange = { query = it })
            }
            item(key = "ad_rect") {
                com.example.ads.AdMobBanner(
                    unitId = com.example.ads.AdMobUnits.BANNER_2,
                    size = com.example.ads.AdMobSize.RECTANGLE,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            grouped.forEach { (section, rows) ->
                item(key = "h_$section") { SectionHeader(section) }
                item(key = "g_$section") { SettingsGroup(rows) }
            }
            if (grouped.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = "No settings found",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }

    // Dialogs for quick single-choice settings
    when (showDialogType) {
        "THEME" -> {
            SingleChoiceDialog(
                title = "Choose Theme",
                options = listOf("Dark", "Light", "AMOLED"),
                selected = settings.theme,
                onSelect = {
                    coroutineScope.launch { viewModel.settingsRepo.updateTheme(it) }
                    showDialogType = null
                },
                onDismiss = { showDialogType = null }
            )
        }
        "ACCENT" -> {
            SingleChoiceDialog(
                title = "Choose Accent Color",
                options = listOf("White", "Green", "Purple", "Blue", "Red", "Orange", "Pink"),
                selected = settings.accentColor,
                onSelect = {
                    coroutineScope.launch { viewModel.settingsRepo.updateAccentColor(it) }
                    showDialogType = null
                },
                onDismiss = { showDialogType = null }
            )
        }
        "LANGUAGE" -> {
            SingleChoiceDialog(
                title = "Display Language",
                options = listOf("English", "Bangla", "Hindi"),
                selected = settings.displayLanguage,
                onSelect = {
                    coroutineScope.launch { viewModel.settingsRepo.updateDisplayLanguage(it) }
                    // MainActivity notices the change, saves the locale and rebuilds the screen
                    showDialogType = null
                },
                onDismiss = { showDialogType = null }
            )
        }
        "SKIP_DURATION" -> {
            SingleChoiceDialog(
                title = "Skip Duration",
                options = listOf("5", "10", "15", "20", "30", "60"),
                selected = settings.skipDurationSeconds.toString(),
                onSelect = {
                    coroutineScope.launch { viewModel.settingsRepo.updateSkipDurationSeconds(it.toInt()) }
                    showDialogType = null
                },
                onDismiss = { showDialogType = null }
            )
        }
        "ORIENTATION" -> {
            SingleChoiceDialog(
                title = "Screen Orientation",
                options = listOf("Auto", "Landscape", "Portrait"),
                selected = settings.orientation,
                onSelect = {
                    coroutineScope.launch { viewModel.settingsRepo.updateOrientation(it) }
                    showDialogType = null
                },
                onDismiss = { showDialogType = null }
            )
        }
        "APP_ICON" -> {
            AppIconDialog(
                selected = currentIcon,
                onSelect = { icon ->
                    com.example.AppIconManager.set(context, icon)
                    currentIcon = icon
                    viewModel.showToast("Icon changed to ${icon.label}. It may take a few seconds to update on your home screen.")
                    showDialogType = null
                },
                onDismiss = { showDialogType = null }
            )
        }
        "AUDIO_BOOST" -> {
            var boostVal by remember { mutableStateOf(settings.audioBoostPercent.toFloat()) }
            AlertDialog(
                onDismissRequest = { showDialogType = null },
                containerColor = DarkSurface,
                title = { Text("Audio Boost (up to 200%)", color = TextPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("${boostVal.toInt()}%", color = GreenAccent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = boostVal,
                            onValueChange = { boostVal = it },
                            valueRange = 100f..200f,
                            steps = 19,
                            colors = SliderDefaults.colors(thumbColor = GreenAccent, activeTrackColor = GreenAccent)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        coroutineScope.launch { viewModel.settingsRepo.updateAudioBoostPercent(boostVal.toInt()) }
                        showDialogType = null
                    }) {
                        Text("Save", color = GreenAccent, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDialogType = null }) {
                        Text("Cancel", color = TextPrimary)
                    }
                }
            )
        }
        "AUDIO_DELAY" -> {
            var delayVal by remember { mutableStateOf(settings.audioDelayMs.toFloat()) }
            AlertDialog(
                onDismissRequest = { showDialogType = null },
                containerColor = DarkSurface,
                title = { Text("Audio Delay", color = TextPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("${delayVal.toInt()} ms", color = GreenAccent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = delayVal,
                            onValueChange = { delayVal = it },
                            valueRange = -500f..500f,
                            steps = 20,
                            colors = SliderDefaults.colors(thumbColor = GreenAccent, activeTrackColor = GreenAccent)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        coroutineScope.launch { viewModel.settingsRepo.updateAudioDelayMs(delayVal.toInt()) }
                        showDialogType = null
                    }) {
                        Text("Save", color = GreenAccent, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDialogType = null }) {
                        Text("Cancel", color = TextPrimary)
                    }
                }
            )
        }
    }
}


private class SettingEntry(
    val section: String,
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val value: String? = null,
    val checked: Boolean? = null,
    val onToggle: ((Boolean) -> Unit)? = null,
    val onClick: () -> Unit = {}
)

@Composable
private fun SettingsSearchField(query: String, onQueryChange: (String) -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(DarkSurface)
            .border(1.dp, DividerDark.copy(alpha = 0.6f), shape)
            .padding(horizontal = 18.dp)
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text("Search settings…", color = TextSecondary, fontSize = 14.sp)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                cursorBrush = SolidColor(GreenAccent),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Clear",
                tint = TextSecondary,
                modifier = Modifier
                    .size(22.dp)
                    .clickable { onQueryChange("") }
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        color = TextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp, start = 4.dp)
    )
}

/** One rounded card holding several rows separated by inset dividers. */
@Composable
private fun SettingsGroup(rows: List<SettingEntry>) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(1.dp, DividerDark.copy(alpha = 0.5f), shape)
    ) {
        rows.forEachIndexed { index, entry ->
            SettingRow(entry)
            if (index < rows.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 68.dp)
                        .height(1.dp)
                        .background(DividerDark.copy(alpha = 0.6f))
                )
            }
        }
    }
}

@Composable
private fun SettingRow(entry: SettingEntry) {
    val isToggle = entry.checked != null && entry.onToggle != null
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (isToggle) entry.onToggle?.invoke(!(entry.checked ?: false)) else entry.onClick()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(DarkSurfaceContainer)
        ) {
            Icon(
                imageVector = entry.icon,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(text = entry.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(
                text = entry.subtitle,
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 1.dp)
            )
        }

        if (isToggle) {
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = entry.checked ?: false,
                onCheckedChange = entry.onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = GreenAccent,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = DarkSurfaceContainer
                )
            )
        } else {
            if (!entry.value.isNullOrEmpty()) {
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = entry.value,
                    color = GreenAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SingleChoiceDialog(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = { Text(title, color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                options.forEach { opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(opt) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = opt.equals(selected, ignoreCase = true),
                            onClick = { onSelect(opt) },
                            colors = RadioButtonDefaults.colors(selectedColor = GreenAccent)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = opt, color = TextPrimary, fontSize = 15.sp)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextPrimary)
            }
        }
    )
}


@Composable
private fun AppIconDialog(
    selected: com.example.AppIcon,
    onSelect: (com.example.AppIcon) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = { Text("App Icon", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                com.example.AppIcon.values().forEach { icon ->
                    val isSelected = icon == selected
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(icon) }
                            .padding(4.dp)
                    ) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(icon.previewRes),
                            contentDescription = icon.label,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .border(
                                    width = if (isSelected) 2.dp else 0.dp,
                                    color = if (isSelected) GreenAccent else Color.Transparent,
                                    shape = RoundedCornerShape(13.dp)
                                )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = icon.label,
                            color = if (isSelected) GreenAccent else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextPrimary) }
        }
    )
}
