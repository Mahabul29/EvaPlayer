package com.example.ui.components

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.transfer.WifiAuto

private val CardGreen = Color(0xFF4CAF50)

private fun isBluetoothOn(ctx: Context): Boolean = try {
    val bm = ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    // No Bluetooth on this device -> nothing to ask for
    bm?.adapter?.isEnabled ?: true
} catch (e: Exception) { true }

private fun isLocationOn(ctx: Context): Boolean = try {
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    if (Build.VERSION.SDK_INT >= 28) lm.isLocationEnabled
    else lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
} catch (e: Exception) { true }

private fun nearbyPermission(): String =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.NEARBY_WIFI_DEVICES
    else Manifest.permission.ACCESS_FINE_LOCATION

private fun hasNearbyPermission(ctx: Context): Boolean =
    ContextCompat.checkSelfPermission(ctx, nearbyPermission()) == PackageManager.PERMISSION_GRANTED

private fun open(ctx: Context, intent: Intent) {
    try { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { /* ignore */ }
}

/**
 * Three quick cards for the Share page: turn Wi-Fi on, turn Bluetooth on, allow Nearby Wi-Fi
 * (Location on older phones). A card only shows while that thing is missing and disappears by
 * itself once it is fixed (re-checked every time the user comes back to the app).
 */
@Composable
fun ShareReadinessCards(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick++ }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    // `tick` is read so these are checked again after every resume / permission answer
    val wifiOn = tick.let { WifiAuto.isWifiEnabled(context) }
    val btOn = tick.let { isBluetoothOn(context) }
    val locOn = tick.let { isLocationOn(context) }
    val permOk = tick.let { hasNearbyPermission(context) }

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReadyCard(
            visible = !wifiOn,
            icon = Icons.Default.Wifi,
            iconTint = Color(0xFFFFC107),
            text = "Turn ON Wi-Fi?",
            button = "Open",
            onClick = {
                open(context, if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_WIFI) else Intent(Settings.ACTION_WIFI_SETTINGS))
            }
        )
        ReadyCard(
            visible = !btOn,
            icon = Icons.Default.Bluetooth,
            iconTint = Color(0xFF2962FF),
            text = "Need BlueTooth to work, Enable?",
            button = "Open",
            onClick = { open(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
        )
        // Older phones need Location switched on for the hotspot / Wi-Fi scan
        ReadyCard(
            visible = Build.VERSION.SDK_INT < 33 && !locOn,
            icon = Icons.Default.LocationOn,
            iconTint = Color(0xFFE53935),
            text = "Turn ON Location?",
            button = "Open",
            onClick = { open(context, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
        )
        ReadyCard(
            visible = !permOk,
            icon = Icons.Default.NearMe,
            iconTint = Color(0xFF009688),
            text = if (Build.VERSION.SDK_INT >= 33) "Near By Wi-Fi permission is required to scan Wi-Fi near you"
                   else "Location permission is required to scan Wi-Fi near you",
            button = "Allow",
            onClick = { permLauncher.launch(nearbyPermission()) }
        )
    }
}

@Composable
private fun ReadyCard(
    visible: Boolean,
    icon: ImageVector,
    iconTint: Color,
    text: String,
    button: String,
    onClick: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEFEFEF))))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = text,
                color = Color(0xFF111111),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardGreen)
                    .clickable { onClick() }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(button, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
