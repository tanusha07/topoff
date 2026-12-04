package com.tanusha.topoff.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tanusha.topoff.model.SpendBucket

/** Simple animated bar chart. Bars grow from the bottom when the data changes. */
@Composable
fun BarChart(
    buckets: List<SpendBucket>,
    barColor: Color,
    highlightColor: Color,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 140.dp
) {
    var progressTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(buckets) { progressTarget = 0f; progressTarget = 1f }
    val progress by animateFloatAsState(progressTarget, tween(900), label = "bars")

    val max = (buckets.maxOfOrNull { it.amount } ?: 0.0).coerceAtLeast(1.0)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            val n = buckets.size
            if (n == 0) return@Canvas
            val slot = size.width / n
            val barWidth = slot * 0.55f
            buckets.forEachIndexed { i, b ->
                val h = (b.amount / max).toFloat() * size.height * progress
                val left = i * slot + (slot - barWidth) / 2
                val isLast = i == n - 1
                drawRoundRect(
                    color = if (isLast) highlightColor else barColor,
                    topLeft = Offset(left, size.height - h),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            buckets.forEach { b ->
                Text(
                    text = b.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
