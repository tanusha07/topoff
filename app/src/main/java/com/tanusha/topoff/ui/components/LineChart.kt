package com.tanusha.topoff.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** A line that draws itself from left to right. Values are plotted in order; y scales to min..max. */
@Composable
fun LineChart(
    values: List<Double>,
    lineColor: Color,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(values) { target = 0f; target = 1f }
    val progress by animateFloatAsState(target, tween(1100), label = "line")

    Canvas(modifier = modifier.fillMaxWidth().height(120.dp)) {
        if (values.size < 2) return@Canvas
        val min = values.min()
        val max = values.max()
        val range = (max - min).takeIf { it > 0.0 } ?: 1.0
        val pad = 12.dp.toPx()
        val w = size.width - pad * 2
        val h = size.height - pad * 2
        val points = values.mapIndexed { i, v ->
            Offset(
                x = pad + w * i / (values.size - 1),
                y = pad + h * (1f - ((v - min) / range).toFloat())
            )
        }
        val visible = (points.size * progress).toInt().coerceIn(1, points.size)
        val path = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until visible) lineTo(points[i].x, points[i].y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        points.take(visible).forEach { drawCircle(dotColor, radius = 6.dp.toPx(), center = it) }
    }
}
