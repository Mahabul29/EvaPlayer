package com.example.ui.screens

import android.content.Context
import com.example.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.filled.QrCodeScanner
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Brush
import com.example.data.transfer.Offer
import com.example.data.transfer.OfferState
import com.example.data.transfer.WifiAuto
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.transfer.RemoteFileItem
import com.example.data.transfer.ShareItem
import com.example.data.transfer.ShareKind
import com.example.data.transfer.toShareItem
import com.example.ui.components.EvaTopBar
import com.example.ui.components.QrCodeGenerator
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceContainer
import com.example.ui.theme.DividerDark
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainViewModel
import java.io.File

// ----------------------------------------------------------------------------------------
// Sharing helpers (system intents)
// ----------------------------------------------------------------------------------------

private fun formatTotal(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) String.format("%.2f GB", mb / 1024.0) else String.format("%.1f MB", mb)
}

private fun formatBytes(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format("%.2f GB", gb)
        mb >= 1.0 -> String.format("%.1f MB", mb)
        else -> String.format("%.0f KB", kb)
    }
}

private val DoneGreen = Color(0xFF00C853)
private val FailRed = Color(0xFFFF5252)

// ----------------------------------------------------------------------------------------
// Screen
// ----------------------------------------------------------------------------------------

@Composable
fun FileTransferScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // 0: home, 1: pick files to send, 2: connection / transfer session
    var currentMode by remember { mutableIntStateOf(0) }

    val isServerRunning by viewModel.isServerRunning.collectAsState()
    val peerUrl by viewModel.peerUrl.collectAsState()
    val shareStatus by viewModel.shareStatus.collectAsState()
    val sessionRole by viewModel.sessionRole.collectAsState()

    var showScanner by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var linkInput by remember { mutableStateOf("") }

    // ---- Permissions + Wi-Fi are asked for from inside the app (no trip to Settings)
    var afterPerms by remember { mutableStateOf<(() -> Unit)?>(null) }
    var afterWifi by remember { mutableStateOf<(() -> Unit)?>(null) }
    var askWifiOn by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        val next = afterPerms
        afterPerms = null
        if (res.values.all { it }) next?.invoke()
        else viewModel.showToast("Allow Nearby devices / Location so the phones can connect")
    }
    val wifiPanel = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val next = afterWifi
        afterWifi = null
        if (WifiAuto.isWifiEnabled(context)) next?.invoke() else viewModel.showToast("Wi-Fi is still off")
    }

    fun needWifi(next: () -> Unit) {
        if (WifiAuto.isWifiEnabled(context)) {
            next()
            return
        }
        if (WifiAuto.enableWifi(context)) {
            // Android 9 and older: the app turned Wi-Fi on itself, give it a moment to start
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ next() }, 1500)
            return
        }
        afterWifi = next
        askWifiOn = true
    }

    fun ensureReady(next: () -> Unit) {
        val needed = if (android.os.Build.VERSION.SDK_INT >= 33)
            arrayOf(android.Manifest.permission.NEARBY_WIFI_DEVICES)
        else arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION)
        val missing = needed.filter {
            androidx.core.content.ContextCompat.checkSelfPermission(context, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            needWifi(next)
        } else {
            afterPerms = { needWifi(next) }
            permLauncher.launch(missing.toTypedArray())
        }
    }

    if (askWifiOn) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { askWifiOn = false; afterWifi = null },
            containerColor = DarkSurface,
            title = { Text("Turn on Wi-Fi", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Wi-Fi is needed to connect the two phones. Tap Turn on and switch Wi-Fi on in the small panel.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    askWifiOn = false
                    val i = if (android.os.Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_WIFI)
                    else Intent(Settings.ACTION_WIFI_SETTINGS)
                    try { wifiPanel.launch(i) } catch (e: Exception) { afterWifi = null }
                }) { Text("Turn on", color = GreenAccent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { askWifiOn = false; afterWifi = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (showScanner) {
        com.example.ui.components.QrScannerDialog(
            onResult = { text ->
                showScanner = false
                viewModel.connectAsGuest(text)
                currentMode = 2
            },
            onDismiss = { showScanner = false }
        )
    }

    if (showLinkDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            containerColor = DarkSurface,
            title = { Text("Enter link", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = linkInput,
                    onValueChange = { linkInput = it },
                    placeholder = { Text("http://192.168.x.x:8080", color = TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = GreenAccent,
                        unfocusedBorderColor = DividerDark,
                        cursorColor = GreenAccent
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val link = linkInput.trim()
                    showLinkDialog = false
                    if (link.isNotEmpty()) {
                        ensureReady {
                            viewModel.connectAsGuest(link)
                            currentMode = 2
                        }
                    }
                }) { Text("Connect", color = GreenAccent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showLinkDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    fun goBack() {
        when {
            currentMode == 1 && peerUrl != null -> currentMode = 2
            // Leaving the Receive page (hotspot / QR / waiting) switches everything off by itself
            currentMode == 2 && peerUrl == null -> {
                viewModel.stopSharing()
                currentMode = 0
            }
            currentMode != 0 -> currentMode = 0
            else -> viewModel.navigateBack()
        }
    }

    BackHandler(enabled = currentMode != 0) { goBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        EvaTopBar(
            title = when (currentMode) {
                1 -> "Send files"
                2 -> if (peerUrl != null) "Transfer" else "Receive files"
                else -> "File Share"
            },
            canNavigateBack = true,
            onNavigateBack = { goBack() },
            showSearchAndSort = false
        )

        when (currentMode) {
            0 -> ShareHome(
                onSend = { currentMode = 1 },
                onReceive = {
                    currentMode = 2
                    if (!isServerRunning && shareStatus == null) ensureReady { viewModel.startReceiving() }
                },
                sessionActive = isServerRunning || shareStatus != null,
                onOpenSession = { currentMode = 2 }
            )
            1 -> SendPicker(
                viewModel = viewModel,
                connected = peerUrl != null,
                onSend = { items ->
                    when {
                        peerUrl != null -> {
                            viewModel.sendFiles(items)
                            currentMode = 2
                        }
                        sessionRole == 1 -> {
                            viewModel.showToast("Wait until the other phone is connected")
                            currentMode = 2
                        }
                        else -> {
                            viewModel.setPendingSend(items)
                            ensureReady { showScanner = true }
                        }
                    }
                },
                onEnterLink = { items ->
                    viewModel.setPendingSend(items)
                    linkInput = ""
                    showLinkDialog = true
                }
            )
            2 -> when {
                peerUrl != null -> TransferSession(viewModel = viewModel, onSendMore = { currentMode = 1 })
                shareStatus != null -> ConnectingView(status = shareStatus ?: "", onCancel = { viewModel.stopSharing() })
                isServerRunning && sessionRole == 1 -> HostWaiting(viewModel = viewModel)
                else -> IdleReceive(onStart = { ensureReady { viewModel.startReceiving() } })
            }
        }
    }
}

// ----------------------------------------------------------------------------------------
// Home: Send / Receive tiles
// ----------------------------------------------------------------------------------------

@Composable
private fun ShareHome(onSend: () -> Unit, onReceive: () -> Unit, sessionActive: Boolean, onOpenSession: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
            ModeTile("Send", "Videos, music or any file", Icons.Default.CallMade, GreenAccent, Modifier.weight(1f), onSend)
            ModeTile("Receive", "From another phone", Icons.Default.CallReceived, Color(0xFF00C853), Modifier.weight(1f), onReceive)
        }
        if (sessionActive) {
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onOpenSession) {
                Text("A transfer is active. Tap to open it.", color = GreenAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            "Receive turns on Wi-Fi and shows a QR code. Send: pick files, tap Next, then scan the code on the other phone. Works without internet.",
            color = TextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
        // Ad below the Send / Receive tiles and the text
        Spacer(Modifier.height(20.dp))
        com.example.ads.AdMobBanner(
            unitId = com.example.ads.AdMobUnits.BANNER_3,
            size = com.example.ads.AdMobSize.RECTANGLE
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ModeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(170.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(DarkSurface)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(DarkSurfaceContainer)
        ) {
            Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = TextSecondary, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

// ----------------------------------------------------------------------------------------
// Send: multi-select picker
// ----------------------------------------------------------------------------------------

@Composable
private fun SendPicker(
    viewModel: MainViewModel,
    connected: Boolean,
    onSend: (List<ShareItem>) -> Unit,
    onEnterLink: (List<ShareItem>) -> Unit
) {
    val context = LocalContext.current
    val allVideos by viewModel.allVideosRaw.collectAsState()
    val allAudios by viewModel.allAudiosRaw.collectAsState()
    val picked by viewModel.pickedShareItems.collectAsState()
    val selectedKeys by viewModel.selectedShareKeys.collectAsState()

    var tab by remember { mutableIntStateOf(0) } // 0 videos, 1 audio, 2 storage files, 3 contacts

    val contacts by viewModel.contacts.collectAsState()
    val selectedContactIds by viewModel.selectedContactIds.collectAsState()
    var contactsAllowed by remember {
        mutableStateOf(
            androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    val contactsPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        contactsAllowed = granted
        if (granted) viewModel.loadContacts()
        else viewModel.showToast("Allow Contacts to send contacts")
    }
    LaunchedEffect(tab, contactsAllowed) {
        if (tab == 3 && contactsAllowed && contacts.isEmpty()) viewModel.loadContacts()
    }

    val videoItems = remember(allVideos) { allVideos.filter { !it.path.startsWith("http") }.map { it.toShareItem() } }
    val audioItems = remember(allAudios) { allAudios.map { it.toShareItem() } }
    val everything = remember(videoItems, audioItems, picked) { videoItems + audioItems + picked }
    val selectedItems = remember(everything, selectedKeys) { everything.filter { it.key in selectedKeys } }
    val totalBytes = selectedItems.sumOf { it.sizeBytes }
    val totalSelected = selectedItems.size + selectedContactIds.size

    val tabItems = when (tab) {
        0 -> videoItems
        1 -> audioItems
        else -> picked
    }

    // System file picker: multi-select any files from storage
    val pickFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.addPickedDocuments(uris)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Videos", "Audio", "Files", "Contacts").forEachIndexed { i, label ->
                val sel = tab == i
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(if (sel) GreenAccent else DarkSurfaceContainer)
                        .clickable { tab = i }
                        .padding(horizontal = 14.dp)
                ) {
                    Text(label, color = if (sel) Color.White else TextPrimary, fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }

        // Select all / browse row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (tab == 3) "${contacts.size} contacts" else "${tabItems.size} items",
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            if (tab == 2) {
                TextButton(onClick = { pickFiles.launch(arrayOf("*/*")) }) {
                    Icon(Icons.Default.FolderOpen, null, tint = GreenAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Browse storage", color = GreenAccent, fontSize = 13.sp)
                }
            }
            if (tab == 3 && contacts.isNotEmpty()) {
                val allContacts = contacts.all { it.id in selectedContactIds }
                TextButton(onClick = {
                    val ids = contacts.map { it.id }.toSet()
                    viewModel.setContactSelection(if (allContacts) selectedContactIds - ids else selectedContactIds + ids)
                }) {
                    Text(if (allContacts) "Clear" else "Select all", color = GreenAccent, fontSize = 13.sp)
                }
            }
            if (tab != 3 && tabItems.isNotEmpty()) {
                val allSelected = tabItems.all { it.key in selectedKeys }
                TextButton(onClick = {
                    val keys = tabItems.map { it.key }.toSet()
                    viewModel.setShareSelection(if (allSelected) selectedKeys - keys else selectedKeys + keys)
                }) {
                    Text(if (allSelected) "Clear" else "Select all", color = GreenAccent, fontSize = 13.sp)
                }
            }
        }

        // List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (tab == 3) {
                if (!contactsAllowed) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Send contacts", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text("Allow access to your contacts to pick the ones you want to send.", color = TextSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { contactsPermLauncher.launch(android.Manifest.permission.READ_CONTACTS) },
                            colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = Color.White)
                        ) { Text("Allow contacts") }
                    }
                } else if (contacts.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) { Text("No contacts found", color = TextSecondary, fontSize = 14.sp) }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        items(contacts, key = { it.id }) { c ->
                            ContactRow(
                                name = c.name,
                                phone = c.phone,
                                selected = c.id in selectedContactIds,
                                onToggle = { viewModel.toggleContact(c.id) }
                            )
                        }
                    }
                }
            } else if (tabItems.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (tab == 2) {
                        Text("Send any file from your phone", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text("Photos, documents, APKs, archives, anything.", color = TextSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { pickFiles.launch(arrayOf("*/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Browse storage")
                        }
                    } else {
                        Text(if (tab == 0) "No videos found" else "No audio files found", color = TextSecondary, fontSize = 14.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    items(tabItems, key = { it.key }) { item ->
                        ShareItemRow(
                            item = item,
                            selected = item.key in selectedKeys,
                            onToggle = { viewModel.toggleShareItem(item.key) }
                        )
                    }
                }
            }
        }

        // Bottom action panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = when {
                    totalSelected == 0 -> "Select files to send"
                    selectedItems.isEmpty() -> "$totalSelected selected"
                    else -> "$totalSelected selected • ${formatTotal(totalBytes)}"
                },
                color = if (totalSelected == 0) TextSecondary else GreenAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { viewModel.prepareSend(selectedItems) { onSend(it) } },
                enabled = totalSelected > 0,
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(if (connected) "Send to connected phone" else "Next", fontSize = 15.sp, maxLines = 1, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Icon(if (connected) Icons.Default.CallMade else Icons.Default.ArrowForward, null, modifier = Modifier.size(20.dp))
            }
            if (!connected) {
                Text(
                    "Next: turn on Wi-Fi, then scan the QR code on the other phone",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
            }
            if (!connected && totalSelected > 0) {
                TextButton(
                    onClick = { viewModel.prepareSend(selectedItems) { onEnterLink(it) } },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Enter link instead", color = TextSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ContactRow(name: String, phone: String, selected: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) GreenAccent.copy(alpha = 0.14f) else DarkSurface)
            .clickable(onClick = onToggle)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(46.dp).clip(CircleShape).background(DarkSurfaceContainer)
        ) {
            Icon(Icons.Default.Person, null, tint = GreenAccent, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = TextPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (phone.isNotEmpty()) Text(phone, color = TextSecondary, fontSize = 11.sp, maxLines = 1)
        }
        Icon(
            imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) GreenAccent else TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

@Composable
private fun ShareItemRow(item: ShareItem, selected: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) GreenAccent.copy(alpha = 0.14f) else DarkSurface)
            .clickable(onClick = onToggle)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 64.dp, height = 46.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(DarkSurfaceContainer)
        ) {
            when (item.kind) {
                ShareKind.VIDEO -> AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(item.uriString).crossfade(true).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                ShareKind.AUDIO -> Icon(Icons.Default.MusicNote, null, tint = Color(0xFFE91E63), modifier = Modifier.size(24.dp))
                ShareKind.FILE -> {
                    val ext = item.extension.uppercase().take(4)
                    if (ext.isEmpty()) Icon(Icons.Default.Description, null, tint = TextSecondary)
                    else Text(ext, color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.name, color = TextPrimary, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(item.sizeFormatted, color = TextSecondary, fontSize = 11.sp)
        }
        Icon(
            imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) GreenAccent else TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

// ----------------------------------------------------------------------------------------
// Receive: waiting for the other phone (this phone runs the hotspot)
// ----------------------------------------------------------------------------------------

@Composable
private fun HostWaiting(viewModel: MainViewModel) {
    val url by viewModel.serverUrl.collectAsState()
    val qrPayload by viewModel.qrPayload.collectAsState()
    val hotspotName by viewModel.hotspotName.collectAsState()
    val hotspotPass by viewModel.hotspotPass.collectAsState()
    val qrBitmap = remember(url, qrPayload) { QrCodeGenerator.generateQrBitmap(qrPayload ?: url ?: "", size = 400) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text("Ready to receive", color = GreenAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                "On the other phone open File Share, tap Send, pick the files and tap Send, then scan this code. It joins by itself.",
                color = TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
            if (qrBitmap != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(12.dp)
                ) {
                    Image(bitmap = qrBitmap.asImageBitmap(), contentDescription = "QR Code", modifier = Modifier.size(220.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            if (hotspotName != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(DarkSurface)
                        .padding(14.dp)
                ) {
                    Text("Hotspot", color = TextSecondary, fontSize = 11.sp)
                    Text(hotspotName ?: "", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    if (!hotspotPass.isNullOrEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Password", color = TextSecondary, fontSize = 11.sp)
                        Text(hotspotPass ?: "", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            if (url != null) {
                Text(url ?: "", color = TextSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
            }
            Text("Waiting for the other phone…", color = GreenAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text("Go back to turn this off.", color = TextSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ConnectingView(status: String, onCancel: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = GreenAccent)
        Spacer(Modifier.height(20.dp))
        Text(status, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            "If Android asks to connect to the other phone's Wi-Fi, tap Connect.",
            color = TextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        TextButton(onClick = onCancel) { Text("Cancel", color = TextSecondary) }
    }
}

@Composable
private fun IdleReceive(onStart: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Receive files", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Turns on a hotspot from the app and shows a code for the other phone to scan.",
            color = TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onStart,
            colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.CallReceived, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Start receiving", fontWeight = FontWeight.Bold)
        }
    }
}

// ----------------------------------------------------------------------------------------
// Connected: both phones can send and receive
// ----------------------------------------------------------------------------------------

@Composable
private fun TransferSession(viewModel: MainViewModel, onSendMore: () -> Unit) {
    val offers by viewModel.offers.collectAsState()
    val received by viewModel.clientRemoteFiles.collectAsState()
    val peer by viewModel.peerUrl.collectAsState()
    val context = LocalContext.current

    val sentCount = offers.count { it.state == OfferState.DONE }
    val gotCount = received.count { it.isCompleted }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(DarkSurface)
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(DoneGreen)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Connected", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Sent $sentCount • Received $gotCount", color = TextSecondary, fontSize = 12.sp)
                    }
                    TextButton(onClick = { viewModel.stopSharing() }) {
                        Text("Disconnect", color = FailRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onSendMore,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(Icons.Default.CallMade, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send files", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Text("Sending (${offers.size})", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        }
        if (offers.isEmpty()) {
            item { Text("Tap Send files to send something to the other phone.", color = TextSecondary, fontSize = 12.sp) }
        }
        items(offers, key = { "o${it.id}" }) { offer ->
            OfferCard(offer = offer, onSendAgain = { viewModel.sendAgain(offer.id) })
        }

        item {
            Text("Received (${received.size})", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        }
        if (received.isEmpty()) {
            item { Text("Files the other phone sends appear here and save automatically.", color = TextSecondary, fontSize = 12.sp) }
        }
        items(received, key = { "r${it.id}" }) { file ->
            ReceivedCard(
                item = file,
                onRetry = { val base = peer; if (base != null) viewModel.downloadRemoteFile(base, file) },
                onOpen = {
                    try {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(file.savedPath))
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW)
                                .setDataAndType(uri, "text/x-vcard")
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (e: Exception) {
                        viewModel.showToast("No app found to open contacts. File is in Movies/CastPlayer/Received")
                    }
                }
            )
        }
    }
}

/** Smooth rounded progress bar with a gradient fill. [progress] = null shows a sliding "waiting" bar. */
@Composable
private fun TransferBar(progress: Float?, color: Color) {
    val track = Modifier
        .fillMaxWidth()
        .height(10.dp)
        .clip(RoundedCornerShape(5.dp))
        .background(DarkSurfaceContainer)
    if (progress == null) {
        val t = rememberInfiniteTransition(label = "wait")
        val x by t.animateFloat(
            initialValue = -0.4f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
            label = "waitX"
        )
        BoxWithConstraints(modifier = track) {
            Box(
                modifier = Modifier
                    .offset(x = maxWidth * x)
                    .width(maxWidth * 0.4f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.15f), color, color.copy(alpha = 0.15f))))
            )
        }
    } else {
        val animated by animateFloatAsState(
            targetValue = progress.coerceIn(0f, 1f),
            animationSpec = tween(250, easing = LinearEasing),
            label = "progress"
        )
        Box(modifier = track) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animated)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.65f), color)))
            )
        }
    }
}

private fun formatEta(seconds: Long): String = when {
    seconds < 1 -> "almost done"
    seconds < 60 -> "${seconds}s left"
    seconds < 3600 -> "${seconds / 60}m ${seconds % 60}s left"
    else -> "${seconds / 3600}h ${(seconds % 3600) / 60}m left"
}

/** Big percent on the left; sizes, speed and time left on the right. */
@Composable
private fun TransferStats(progress: Float, done: String, total: String, speed: String, etaSeconds: Long?, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("${(progress * 100).toInt()}%", color = color, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text("$done of $total", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            val extra = listOfNotNull(speed.ifEmpty { null }, etaSeconds?.let { formatEta(it) }).joinToString(" • ")
            if (extra.isNotEmpty()) Text(extra, color = TextSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun OfferCard(offer: Offer, onSendAgain: () -> Unit) {
    val color = when (offer.state) {
        OfferState.DONE -> DoneGreen
        OfferState.FAILED -> FailRed
        else -> GreenAccent
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DarkSurface)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(offer.item.name, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(offer.item.sizeFormatted, color = TextSecondary, fontSize = 12.sp)
            }
            if (offer.state == OfferState.DONE || offer.state == OfferState.FAILED) {
                OutlinedButton(
                    onClick = onSendAgain,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Send again", color = GreenAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        when (offer.state) {
            OfferState.WAITING -> {
                TransferBar(progress = null, color = color)
                Spacer(Modifier.height(4.dp))
                Text("Waiting for the other phone…", color = TextSecondary, fontSize = 11.sp)
            }
            OfferState.SENDING -> {
                TransferStats(
                    progress = offer.progress,
                    done = formatBytes(offer.sentBytes),
                    total = offer.item.sizeFormatted,
                    speed = String.format("%.1f MB/s", offer.speedBps / (1024 * 1024)),
                    etaSeconds = if (offer.speedBps > 1024) ((offer.item.sizeBytes - offer.sentBytes).coerceAtLeast(0) / offer.speedBps).toLong() else null,
                    color = color
                )
                Spacer(Modifier.height(6.dp))
                TransferBar(progress = offer.progress, color = color)
            }
            OfferState.DONE -> {
                TransferBar(progress = 1f, color = color)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = DoneGreen, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sent", color = DoneGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            OfferState.FAILED -> {
                TransferBar(progress = offer.progress, color = color)
                Spacer(Modifier.height(4.dp))
                Text("Stopped. Tap Send again to retry.", color = FailRed, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ReceivedCard(item: RemoteFileItem, onRetry: () -> Unit, onOpen: () -> Unit) {
    val color = when {
        item.isCompleted -> DoneGreen
        item.isFailed -> FailRed
        else -> GreenAccent
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DarkSurface)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${formatBytes(item.sizeBytes)} • ${item.format.uppercase()}", color = TextSecondary, fontSize = 12.sp)
            }
            if (item.isCompleted && item.format.equals("vcf", ignoreCase = true) && item.savedPath.isNotEmpty()) {
                OutlinedButton(
                    onClick = onOpen,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import", color = GreenAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (item.isFailed) {
                OutlinedButton(
                    onClick = onRetry,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = FailRed, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Retry", color = FailRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        when {
            item.isCompleted -> {
                TransferBar(progress = 1f, color = color)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = DoneGreen, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Received • saved in Movies/CastPlayer/Received", color = DoneGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            item.isFailed -> {
                TransferBar(progress = item.progress, color = color)
                Spacer(Modifier.height(4.dp))
                Text("Failed", color = FailRed, fontSize = 11.sp)
            }
            item.queued || item.progress <= 0f -> {
                TransferBar(progress = null, color = color)
                Spacer(Modifier.height(4.dp))
                Text(item.speed.ifEmpty { "Waiting…" }, color = TextSecondary, fontSize = 11.sp)
            }
            else -> {
                val mbps = item.speed.substringBefore(" MB/s").toDoubleOrNull() ?: 0.0
                TransferStats(
                    progress = item.progress,
                    done = formatBytes(item.receivedBytes),
                    total = formatBytes(item.sizeBytes),
                    speed = item.speed,
                    etaSeconds = if (mbps > 0.01) ((item.sizeBytes - item.receivedBytes).coerceAtLeast(0) / (mbps * 1024 * 1024)).toLong() else null,
                    color = color
                )
                Spacer(Modifier.height(6.dp))
                TransferBar(progress = item.progress, color = color)
            }
        }
    }
}
