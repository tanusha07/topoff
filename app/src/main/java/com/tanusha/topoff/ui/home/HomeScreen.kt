package com.tanusha.topoff.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanusha.topoff.data.SampleData
import com.tanusha.topoff.model.FillUp
import com.tanusha.topoff.model.Insights
import com.tanusha.topoff.model.InsightsCalculator
import com.tanusha.topoff.ui.components.FuelGauge
import com.tanusha.topoff.ui.theme.Amber
import com.tanusha.topoff.ui.theme.Mint
import com.tanusha.topoff.ui.theme.TopoffTheme
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    fillUps: List<FillUp>,
    onAddClick: () -> Unit = {},
    onLoadSample: () -> Unit = {}
) {
    val insights = remember(fillUps) { InsightsCalculator.from(fillUps) }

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
            EmptyState(modifier = Modifier.padding(padding), onLoadSample = onLoadSample)
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Header() }
            item { CostPerMileCard(insights) }
            item { StatsRow(insights) }
            item {
                Text(
                    text = "Recent fill-ups",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(fillUps.sortedByDescending { it.date }) { FillUpRow(it) }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier, onLoadSample: () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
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
private fun Header() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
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
            modifier = Modifier
                .size(44.dp)
                .background(Amber, CircleShape),
            contentAlignment = Alignment.Center
        ) { Text("⛽", fontSize = 22.sp) }
    }
}

@Composable
private fun CostPerMileCard(insights: Insights) {
    // Count the number up from 0 the first time the card appears — a small "wow" moment.
    var targetCents by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(insights.costPerMile) { targetCents = (insights.costPerMile * 100).toFloat() }
    val animatedCents by animateFloatAsState(
        targetValue = targetCents,
        animationSpec = tween(durationMillis = 1400),
        label = "cents"
    )

    // Gauge level: 0¢ = empty, 30¢/mile or more = full (bad). Purely visual.
    val gaugeLevel = (insights.costPerMile / 0.30).toFloat().coerceIn(0.05f, 1f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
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
                        text = "per mile",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = String.format(
                    Locale.US,
                    "%,d miles tracked · $%.0f spent",
                    insights.totalMiles, insights.totalSpent
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StatsRow(insights: Insights) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatTile(
            modifier = Modifier.weight(1f),
            emoji = "🚗",
            value = String.format(Locale.US, "%.1f", insights.milesPerGallon),
            label = "MPG"
        )
        StatTile(
            modifier = Modifier.weight(1f),
            emoji = "📅",
            value = String.format(Locale.US, "$%.0f", insights.spentThisMonth),
            label = "this month"
        )
        StatTile(
            modifier = Modifier.weight(1f),
            emoji = "🏷️",
            value = insights.cheapestStation ?: "—",
            label = insights.cheapestStationPrice?.let { String.format(Locale.US, "$%.2f/gal", it) }
                ?: "cheapest",
            valueColor = Mint
        )
    }
}

@Composable
private fun StatTile(
    modifier: Modifier = Modifier,
    emoji: String,
    value: String,
    label: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(emoji, fontSize = 18.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)

@Composable
private fun FillUpRow(fillUp: FillUp) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) { Text("⛽", fontSize = 18.sp) }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fillUp.station,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = String.format(
                        Locale.US, "%s · %.1f gal @ $%.2f",
                        fillUp.date.format(dateFormat), fillUp.gallons, fillUp.pricePerGallon
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = String.format(Locale.US, "$%.2f", fillUp.totalCost),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomePreview() {
    TopoffTheme { HomeScreen(SampleData.fillUps) }
}
