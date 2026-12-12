package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentOrangeBottom
import com.example.ui.theme.AccentOrangeTop
import com.example.ui.theme.AccentPurpleBottom
import com.example.ui.theme.AccentPurpleTop
import com.example.ui.theme.AccentSkyLightBottom
import com.example.ui.theme.AccentSkyLightTop
import com.example.ui.theme.AccentTealDeep
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakPriceColor
import com.example.ui.theme.dawakSecondaryTextColor
import java.util.Locale

data class ChartPoint(
    val label: String,
    val value: Double
)

@Composable
fun SalesLineChart(
    points: List<ChartPoint>,
    currency: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val isDark = LocalIsDarkTheme.current
    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(points) { animateTrigger = true }
    val progress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 650),
        label = "lineChartProgress"
    )

    val lineStart = if (isDark) AccentCyan else DawakPrimaryBlue
    val lineEnd = if (isDark) AccentTurquoise else AccentCyan
    val glowFillTop = (if (isDark) AccentCyan else DawakBrightBlue).copy(alpha = if (isDark) 0.30f else 0.22f)
    val gridColor = if (isDark) DawakSkyBlue.copy(alpha = 0.14f) else DawakPrimaryBlue.copy(alpha = 0.12f)
    val maxVal = (points.maxOfOrNull { it.value } ?: 1.0).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            val w = size.width
            val h = size.height
            for (g in 0..3) {
                val y = h * g / 3f
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size == 1) w / 2f else (idx.toFloat() / (points.size - 1)) * w
                val ratio = (pt.value / maxVal).toFloat().coerceIn(0f, 1f)
                val y = h - (ratio * h * 0.88f) - h * 0.06f
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val cx = (prev.x + curr.x) / 2f
                        val interpolatedY = prev.y + (curr.y - prev.y) * progress
                        val prevY = prev.y
                        cubicTo(cx, prevY, cx, interpolatedY, curr.x, interpolatedY)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, h)
                    lineTo(coords.first().x, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(glowFillTop, Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(colors = listOf(lineStart, lineEnd)),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            coords.forEach { pt ->
                val animatedY = h - (h - pt.y) * progress
                drawCircle(
                    color = AccentCyan.copy(alpha = 0.25f),
                    radius = 8.dp.toPx(),
                    center = Offset(pt.x, animatedY)
                )
                drawCircle(
                    color = DawakWhite,
                    radius = 5.dp.toPx(),
                    center = Offset(pt.x, animatedY)
                )
                drawCircle(
                    color = lineEnd,
                    radius = 3.2.dp.toPx(),
                    center = Offset(pt.x, animatedY)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                    Text(
                        text = String.format(Locale.US, "%.0f", pt.value),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakPriceColor(isDark)
                    )
                }
            }
        }
    }
}

@Composable
fun TopMedicinesBarChart(
    items: List<ChartPoint>,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val isDark = LocalIsDarkTheme.current
    val maxVal = (items.maxOfOrNull { it.value } ?: 1.0).coerceAtLeast(1.0)
    val barPalettes = listOf(
        AccentCyan to DawakPrimaryBlue,
        AccentTurquoise to AccentTealDeep,
        AccentSkyLightTop to AccentSkyLightBottom,
        AccentPurpleTop to AccentPurpleBottom,
        AccentOrangeTop to AccentOrangeBottom
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEachIndexed { idx, item ->
            val fraction = (item.value / maxVal).toFloat().coerceIn(0.08f, 1f)
            val (topC, bottomC) = barPalettes[idx % barPalettes.size]
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${idx + 1}. ${item.label}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = dawakHeadingColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${item.value.toInt()}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) topC else bottomC
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(topC.copy(alpha = if (isDark) 0.16f else 0.13f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(bottomC, topC)
                                )
                            )
                    )
                }
            }
        }
    }
}
