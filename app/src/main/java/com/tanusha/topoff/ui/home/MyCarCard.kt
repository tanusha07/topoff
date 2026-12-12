package com.tanusha.topoff.ui.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanusha.topoff.ui.theme.Amber
import com.tanusha.topoff.ui.theme.Coral
import com.tanusha.topoff.ui.theme.Mint
import java.util.Locale

/** The "zero typing" part of the home screen: connect a car, see its tank, sync. */
@Composable
fun MyCarCard(
    state: CarState,
    onConnect: () -> Unit,
    onSync: () -> Unit,
    onDisconnect: () -> Unit,
    askNotifications: Boolean = false,
    onNotificationsAsked: () -> Unit = {},
    showDisconnect: Boolean = true        // the car dashboard hides it: fewer, bigger buttons
) {
    if (state is CarState.Connected && askNotifications) {
        AskNotificationPermissionOnce(onNotificationsAsked)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🚘", fontSize = 20.sp)
                Spacer(Modifier.padding(4.dp))
                Text("My car", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.height(10.dp))

            when (state) {
                CarState.NotConfigured -> Hint("Add your Smartcar keys to local.properties to enable automatic tracking.")

                CarState.NotConnected -> {
                    Hint("Connect your car and TopOff will notice fill-ups by itself — no typing.")
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onConnect, colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = MaterialTheme.colorScheme.onPrimary)) {
                        Text("Connect your car", fontWeight = FontWeight.SemiBold)
                    }
                }

                CarState.Connecting -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.height(18.dp), strokeWidth = 2.dp, color = Amber)
                    Spacer(Modifier.padding(6.dp))
                    Hint("Waiting for you to finish in the browser…")
                }

                is CarState.Error -> {
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = Coral)
                    Spacer(Modifier.height(8.dp))
                    Row {
                        OutlinedButton(onClick = onSync) { Text("Retry") }
                        if (showDisconnect) {
                            Spacer(Modifier.padding(4.dp))
                            TextButton(onClick = onDisconnect) { Text("Disconnect") }
                        }
                    }
                }

                is CarState.Connected -> ConnectedBody(state, onSync, onDisconnect, showDisconnect)
            }
        }
    }
}

@Composable
private fun ConnectedBody(state: CarState.Connected, onSync: () -> Unit, onDisconnect: () -> Unit, showDisconnect: Boolean) {
    val s = state.status
    if (s != null) {
        Text(
            "${s.year} ${s.make} ${s.model}".trim(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(10.dp))
        FuelBar(percent = s.fuelPercent ?: 0f)
        Spacer(Modifier.height(6.dp))
        Text(
            String.format(Locale.US, "%s · %,d mi on the odometer%s", s.fuelPercent?.let { String.format(Locale.US, "%.0f%% tank", it) } ?: "No fuel reading", s.odometerMiles,
                s.rangeMiles?.let { String.format(Locale.US, " · ~%.0f mi range", it) } ?: ""),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        Hint("Connected. Reading your car…")
    }
    state.message?.let {
        Spacer(Modifier.height(8.dp))
        Text(it, style = MaterialTheme.typography.bodySmall, color = Mint, fontWeight = FontWeight.Medium)
    }
    Spacer(Modifier.height(12.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Button(
            onClick = onSync,
            enabled = !state.syncing,
            colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = MaterialTheme.colorScheme.onPrimary)
        ) {
            if (state.syncing) CircularProgressIndicator(modifier = Modifier.height(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            else Text("Sync now", fontWeight = FontWeight.SemiBold)
        }
        if (showDisconnect) {
            Spacer(Modifier.padding(4.dp))
            TextButton(onClick = onDisconnect) { Text("Disconnect") }
        }
    }
}

/**
 * Android 13+ shows a system "Allow notifications?" popup. We ask once, right after the car connects,
 * because that's when the user understands why TopOff wants to notify them.
 */
@Composable
private fun AskNotificationPermissionOnce(onAsked: () -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        LaunchedEffect(Unit) { onAsked() }   // older Android: allowed by default
        return
    }
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onAsked() }
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) onAsked() else launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

@Composable
private fun FuelBar(percent: Float) {
    val animated by animateFloatAsState(percent.coerceIn(0f, 100f) / 100f, tween(900), label = "fuel")
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(7.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .background(if (percent < 20f) Coral else Amber, RoundedCornerShape(7.dp))
        )
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
