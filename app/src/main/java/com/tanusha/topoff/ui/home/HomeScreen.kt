package com.tanusha.topoff.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanusha.topoff.data.SampleData
import com.tanusha.topoff.model.FillUp
import com.tanusha.topoff.model.Insights
import com.tanusha.topoff.model.InsightsCalculator
import com.tanusha.topoff.ui.components.BarChart
import com.tanusha.topoff.ui.components.FuelGauge
import com.tanusha.topoff.ui.components.LineChart
import com.tanusha.topoff.ui.theme.Amber
import com.tanusha.topoff.ui.theme.Coral
import com.tanusha.topoff.ui.theme.Mint
import com.tanusha.topoff.ui.theme.TopoffTheme
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    fillUps: List<FillUp>,
    onAddClick: () -> Unit = {},
    onLoadSample: () -> Unit = {},
    onDelete: (FillUp) -> Unit = {},
    onSetPrice: (FillUp, Double) -> Unit = { _, _ -> },
    carState: CarState = CarState.NotConfigured,
    onConnectCar: () -> Unit = {},
    onSyncCar: () -> Unit = {},
    onDisconnectCar: () -> Unit = {},
    priceRequestId: Long? = null,
    onPriceRequestHandled: () -> Unit = {},
    askNotifications: Boolean = false,
    onNotificationsAsked: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    val insights = remember(fillUps) { InsightsCalculator.from(fillUps) }
    // Keep only the id so the open dialog survives rotation; the fill-up itself is looked up from the list.
    var pricingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val pricing = pricingId?.let { id -> fillUps.firstOrNull { it.id == id } }
    // Came from a notification tap: open the price dialog once that fill-up has loaded from the database.
    LaunchedEffect(priceRequestId, fillUps) {
        val target = priceRequestId?.let { id -> fillUps.firstOrNull { it.id == id } } ?: return@LaunchedEffect
        if (target.needsPrice) pricingId = target.id
        onPriceRequestHandled()
    }
    pricing?.let { f ->
        PriceDialog(fillUp = f, onDismiss = { pricingId = null }, onConfirm = { onSetPrice(f, it); pricingId = null })
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = Amber,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Default.Add, contentDescription = "Add fill-up") }
        }
    ) { padding ->
        if (fillUps.isEmpty()) {
            Column(modifier = Modifier.padding(padding).padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(12.dp))
                Header(onSettingsClick)
                Spacer(Modifier.height(16.dp))
                MyCarCard(carState, onConnectCar, onSyncCar, onDisconnectCar, askNotifications, onNotificationsAsked)
                EmptyState(onLoadSample = onLoadSample)
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Header(onSettingsClick) }
            item { MyCarCard(carState, onConnectCar, onSyncCar, onDisconnectCar, askNotifications, onNotificationsAsked) }
            item { CostPerMileCard(insights) }
            item { StatsGrid(insights) }
            item { SpendingCard(insights) }
            if (insights.mpgTrend.size >= 2) item { MpgTrendCard(insights) }
            item { SectionTitle("Recent fill-ups") }
            items(fillUps.sortedByDescending { it.odometerMiles }, key = { it.id }) { fillUp ->
                SwipeToDeleteRow(onDelete = { onDelete(fillUp) }) {
                    FillUpRow(fillUp, onClick = { if (fillUp.needsPrice) pricingId = fillUp.id })
                }
            }
            item {
                Text(
                    "Swipe a fill-up left to delete it",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier, onLoadSample: () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("⛽", fontSize = 56.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = "No fill-ups yet",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Tap + after your next trip to the pump. TopOff needs two fill-ups to start measuring cost per mile.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onLoadSample) { Text("Load sample data") }
    }
}

@Composable
private fun Header(onSettingsClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "TopOff",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "What each mile really costs you",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier.size(44.dp).background(Amber, CircleShape),
            contentAlignment = Alignment.Center
        ) { Text("⛽", fontSize = 22.sp) }
        IconButton(onClick = onSettingsClick) {
            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CostPerMileCard(insights: Insights) {
    var targetCents by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(insights.costPerMile) { targetCents = (insights.costPerMile * 100).toFloat() }
    val animatedCents by animateFloatAsState(targetCents, tween(1400), label = "cents")
    val gaugeLevel = (insights.costPerMile / 0.30).toFloat().coerceIn(0.05f, 1f)

    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FuelGauge(
                level = gaugeLevel,
                size = 200.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                fillColor = Amber
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(Locale.US, "%.1f¢", animatedCents),
                        fontSize = 44.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "per mile",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (insights.totalMiles == 0) "Add one more fill-up to start measuring"
                else String.format(Locale.US, "%,d miles tracked · $%.0f spent", insights.totalMiles, insights.totalSpent),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun StatsGrid(insights: Insights) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(Modifier.weight(1f), "🚗", String.format(Locale.US, "%.1f", insights.milesPerGallon), "MPG")
            StatTile(Modifier.weight(1f), "📅", String.format(Locale.US, "$%.0f", insights.spentThisMonth), "this month")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                Modifier.weight(1f), "🏷️",
                insights.cheapestStation ?: "—",
                insights.cheapestStationPrice?.let { String.format(Locale.US, "cheapest · $%.2f/gal", it) } ?: "cheapest station",
                valueColor = Mint
            )
            StatTile(
                Modifier.weight(1f), "🗓️",
                insights.cheapestDay ?: "—",
                insights.cheapestDayPrice?.let { String.format(Locale.US, "best day · $%.2f/gal", it) } ?: "best day to fill",
                valueColor = Mint
            )
        }
    }
}

@Composable
private fun StatTile(
    modifier: Modifier = Modifier,
    emoji: String,
    value: String,
    label: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    SurfaceCard(modifier = modifier, corner = 20.dp) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(emoji, fontSize = 18.sp)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = valueColor, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
internal fun SpendingCard(insights: Insights, chartHeight: androidx.compose.ui.unit.Dp = 140.dp) {
    var monthly by rememberSaveable { mutableStateOf(true) }
    val buckets = if (monthly) insights.monthlySpend else insights.weeklySpend
    val total = buckets.sumOf { it.amount }

    SurfaceCard {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Spending", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        String.format(Locale.US, "$%.0f in the last %s", total, if (monthly) "6 months" else "8 weeks"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ToggleChip("Weekly", !monthly) { monthly = false }
                Spacer(Modifier.width(6.dp))
                ToggleChip("Monthly", monthly) { monthly = true }
            }
            Spacer(Modifier.height(16.dp))
            BarChart(
                buckets = buckets,
                barColor = MaterialTheme.colorScheme.surfaceVariant,
                highlightColor = Amber,
                chartHeight = chartHeight
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ToggleChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Amber,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@Composable
private fun MpgTrendCard(insights: Insights) {
    val values = insights.mpgTrend.map { it.mpg }
    val first = values.first()
    val last = values.last()
    val change = if (first > 0) (last - first) / first * 100 else 0.0
    val verdict = when {
        change <= -5 -> "Getting less efficient" to Coral
        change >= 5 -> "Getting more efficient" to Mint
        else -> "Holding steady" to MaterialTheme.colorScheme.onSurfaceVariant
    }

    SurfaceCard {
        Column(modifier = Modifier.padding(18.dp)) {
            Text("Efficiency over time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(
                String.format(Locale.US, "%s · %.1f → %.1f MPG", verdict.first, first, last),
                style = MaterialTheme.typography.bodySmall,
                color = verdict.second
            )
            Spacer(Modifier.height(12.dp))
            LineChart(values = values, lineColor = Mint, dotColor = MaterialTheme.colorScheme.surface)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteRow(onDelete: () -> Unit, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) { onDelete(); true } else false
        }
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Coral, RoundedCornerShape(18.dp))
                    .padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) { Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White) }
        }
    ) { content() }
}

private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)

@Composable
private fun FillUpRow(fillUp: FillUp, onClick: () -> Unit = {}) {
    SurfaceCard(corner = 18.dp) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) { Text("⛽", fontSize = 18.sp) }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(fillUp.station, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    String.format(Locale.US, "%s · %.1f gal @ $%.2f · %,d mi", fillUp.date.format(dateFormat), fillUp.gallons, fillUp.pricePerGallon, fillUp.odometerMiles),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (fillUp.needsPrice) {
                Text("Set price", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Amber)
            } else {
                Text(String.format(Locale.US, "$%.2f", fillUp.totalCost), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

/** The single tap we can't remove: the price per gallon the car can't know. */
@Composable
internal fun PriceDialog(fillUp: FillUp, onDismiss: () -> Unit, onConfirm: (Double) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val value = com.tanusha.topoff.ui.add.FillUpInput.price(text)
    val error = com.tanusha.topoff.ui.add.FillUpInput.priceError(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Price per gallon") },
        text = {
            Column {
                Text(String.format(Locale.US, "%s · %.1f gal", fillUp.station, fillUp.gallons), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("$ per gallon") },
                    isError = error != null,
                    supportingText = { error?.let { Text(it) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = { TextButton(onClick = { value?.let(onConfirm) }, enabled = value != null) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun SurfaceCard(
    modifier: Modifier = Modifier,
    corner: androidx.compose.ui.unit.Dp = 28.dp,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(corner),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) { content() }
}

@Preview(showBackground = true)
@Composable
private fun HomePreview() {
    TopoffTheme { HomeScreen(SampleData.fillUps) }
}
