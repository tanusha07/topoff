package com.tanusha.topoff.ui.car

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanusha.topoff.data.SampleData
import com.tanusha.topoff.model.FillUp
import com.tanusha.topoff.model.Insights
import com.tanusha.topoff.model.InsightsCalculator
import com.tanusha.topoff.ui.components.FuelGauge
import com.tanusha.topoff.ui.home.CarState
import com.tanusha.topoff.ui.home.MyCarCard
import com.tanusha.topoff.ui.home.PriceDialog
import com.tanusha.topoff.ui.home.SpendingCard
import com.tanusha.topoff.ui.home.StatsGrid
import com.tanusha.topoff.ui.home.SurfaceCard
import com.tanusha.topoff.ui.theme.Amber
import com.tanusha.topoff.ui.theme.TopoffTheme
import java.util.Locale

/**
 * The in-car view (Android Automotive OS). A wide, landscape screen in two columns:
 * left = what each mile costs + the car's tank; right = the stat tiles and monthly spending.
 * Glanceable: big numbers, few words, big buttons. The only taps are Sync now and Set price
 * (both meant for when the car is parked); there's no typing form here.
 */
@Composable
fun CarDashboardScreen(
    fillUps: List<FillUp>,
    carState: CarState,
    onConnectCar: () -> Unit,
    onSyncCar: () -> Unit,
    onSetPrice: (FillUp, Double) -> Unit,
    onLoadSample: () -> Unit = {},
    priceRequestId: Long? = null,
    onPriceRequestHandled: () -> Unit = {},
    askNotifications: Boolean = false,
    onNotificationsAsked: () -> Unit = {}
) {
    val insights = remember(fillUps) { InsightsCalculator.from(fillUps) }
    val needsPrice = remember(fillUps) { fillUps.filter { it.needsPrice }.maxByOrNull { it.odometerMiles } }
    var pricing by remember { mutableStateOf<FillUp?>(null) }
    pricing?.let { f -> PriceDialog(fillUp = f, onDismiss = { pricing = null }, onConfirm = { onSetPrice(f, it); pricing = null }) }
    LaunchedEffect(priceRequestId, fillUps) {
        val target = priceRequestId?.let { id -> fillUps.firstOrNull { it.id == id } } ?: return@LaunchedEffect
        if (target.needsPrice) pricing = target
        onPriceRequestHandled()
    }

    // Car screens are viewed from farther away than a phone, so draw everything 35% bigger.
    // Doing it once here scales the reused phone cards (tiles, chart) along with the rest.
    val base = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(base.density * CAR_SCALE, base.fontScale)) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)   // stay clear of the car's status bar and dock
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // ---- left: cost per mile + my car ----
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BigCostGauge(insights)
                if (fillUps.isEmpty()) {
                    Button(
                        onClick = onLoadSample,
                        modifier = Modifier.fillMaxWidth().height(72.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = MaterialTheme.colorScheme.onPrimary)
                    ) { Text("Load sample data", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                }
                if (needsPrice != null) {
                    Button(
                        onClick = { pricing = needsPrice },
                        modifier = Modifier.fillMaxWidth().height(72.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = MaterialTheme.colorScheme.onPrimary)
                    ) {
                        Text(
                            String.format(Locale.US, "Set price · %.1f gal", needsPrice.gallons),
                            fontSize = 26.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                MyCarCard(
                    state = carState,
                    onConnect = onConnectCar,
                    onSync = onSyncCar,
                    onDisconnect = {},
                    askNotifications = askNotifications,
                    onNotificationsAsked = onNotificationsAsked,
                    showDisconnect = false
                )
            }

            // ---- right: stat tiles + monthly spending ----
            Column(
                modifier = Modifier.weight(1.2f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatsGrid(insights)
                SpendingCard(insights, chartHeight = 90.dp)
            }
        }
    }
    }
}

private const val CAR_SCALE = 1.35f

/** The headline number, sized to read at a glance from the driver's seat. */
@Composable
private fun BigCostGauge(insights: Insights) {
    var targetCents by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(insights.costPerMile) { targetCents = (insights.costPerMile * 100).toFloat() }
    val cents by animateFloatAsState(targetCents, tween(1400), label = "cents")
    val gaugeLevel = (insights.costPerMile / 0.30).toFloat().coerceIn(0.05f, 1f)

    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FuelGauge(
                level = gaugeLevel,
                size = 210.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                fillColor = Amber
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        String.format(Locale.US, "%.1f¢", cents),
                        fontSize = 60.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text("per mile", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Preview(widthDp = 1280, heightDp = 720, showBackground = true)
@Composable
private fun CarDashboardPreview() {
    TopoffTheme {
        CarDashboardScreen(SampleData.fillUps, CarState.NotConnected, {}, {}, { _, _ -> })
    }
}
