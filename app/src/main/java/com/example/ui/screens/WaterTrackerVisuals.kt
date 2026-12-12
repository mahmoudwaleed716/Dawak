package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.water.WaterDailyLog
import com.example.data.water.WaterTrackerConstants
import com.example.ui.components.RoyalGlassCard
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun formatLiters(value: Double, isArabic: Boolean): String {
    val rounded = (value * 10.0).roundToInt() / 10.0
    val numberStr = if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
    return if (isArabic) "$numberStr لتر" else "$numberStr L"
}

internal fun formatLitersShort(value: Double): String {
    val rounded = (value * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
}

/**
 * Interactive Royal Blue glass water bottle visualization with smooth liquid fill
 * and a very light gentle surface wave animation.
 */
@Composable
fun WaterBottleFillVisual(
    intakeLiters: Double,
    goalLiters: Double,
    isDark: Boolean,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val seniorMode = LocalSeniorMode.current
    val safeGoal = goalLiters.coerceAtLeast(WaterTrackerConstants.MIN_DAILY_GOAL_LITERS)
    val rawFraction = (intakeLiters / safeGoal).toFloat().coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "waterBottleFill"
    )

    val wavePhase: Float = if (!seniorMode && intakeLiters > 0.0) {
        val infinite = rememberInfiniteTransition(label = "waterWave")
        val phase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "waterWavePhase"
        )
        phase
    } else {
        0f
    }

    val percent = ((intakeLiters / safeGoal) * 100.0).roundToInt().coerceIn(0, 200)
    val goalReached = intakeLiters >= safeGoal - 0.001

    val glassTop = if (isDark) Color(0x331E78C8) else Color(0x99FFFFFF)
    val glassBottom = if (isDark) Color(0x4D061F3E) else Color(0xB8DCEEFF)
    val glassBorder = if (isDark) Color(0x709EE4FF) else Color(0xFF7CB4F0)
    val capColor = if (isDark) DawakBrightBlue else DawakPrimaryBlue
    val waterTopColor = if (goalReached) AccentTurquoise else AccentCyan
    val waterMidColor = DawakBrightBlue
    val waterBottomColor = if (isDark) Color(0xFF0E4A8A) else DawakPrimaryBlue

    Box(
        modifier = modifier
            .size(width = 164.dp, height = 224.dp)
            .testTag("water_bottle_visual"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Bottle cap
            val capWidth = w * 0.34f
            val capHeight = h * 0.08f
            val capLeft = (w - capWidth) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(AccentCyan.copy(alpha = 0.9f), capColor)
                ),
                topLeft = Offset(capLeft, h * 0.02f),
                size = Size(capWidth, capHeight),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )

            // Bottle neck
            val neckWidth = w * 0.28f
            val neckTop = h * 0.095f
            val neckHeight = h * 0.065f
            val neckLeft = (w - neckWidth) / 2f
            drawRoundRect(
                color = glassTop,
                topLeft = Offset(neckLeft, neckTop),
                size = Size(neckWidth, neckHeight + 8.dp.toPx()),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )

            // Main glass bottle body
            val bodyLeft = w * 0.14f
            val bodyRight = w * 0.86f
            val bodyTop = h * 0.155f
            val bodyBottom = h * 0.96f
            val bodyWidth = bodyRight - bodyLeft
            val bodyHeight = bodyBottom - bodyTop
            val bodyRadius = 28.dp.toPx()

            val bodyPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(bodyLeft, bodyTop, bodyRight, bodyBottom),
                        topLeft = CornerRadius(bodyRadius, bodyRadius),
                        topRight = CornerRadius(bodyRadius, bodyRadius),
                        bottomLeft = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                        bottomRight = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                    )
                )
            }

            // Soft outer glow behind bottle
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (goalReached) AccentTurquoise else DawakBrightBlue).copy(
                            alpha = if (isDark) 0.24f else 0.16f
                        ),
                        Color.Transparent
                    ),
                    center = Offset(w / 2f, bodyTop + bodyHeight * 0.58f),
                    radius = w * 0.65f
                ),
                topLeft = Offset(0f, bodyTop * 0.6f),
                size = Size(w, bodyHeight + 16.dp.toPx()),
                cornerRadius = CornerRadius(32.dp.toPx(), 32.dp.toPx())
            )

            // Bottle translucent shell
            drawPath(
                path = bodyPath,
                brush = Brush.verticalGradient(
                    colors = listOf(glassTop, glassBottom),
                    startY = bodyTop,
                    endY = bodyBottom
                )
            )

            // Clipped animated liquid inside bottle
            clipPath(bodyPath) {
                if (animatedFill > 0.005f) {
                    val fillHeight = bodyHeight * animatedFill.coerceIn(0.04f, 1f)
                    val waterTopY = (bodyBottom - fillHeight).coerceIn(bodyTop + 2f, bodyBottom)
                    val amplitude = if (animatedFill >= 0.99f || seniorMode) 0f else 4.5.dp.toPx()

                    val wavePath = Path().apply {
                        moveTo(bodyLeft, bodyBottom)
                        lineTo(bodyLeft, waterTopY)
                        val steps = 28
                        for (i in 0..steps) {
                            val t = i.toFloat() / steps.toFloat()
                            val x = bodyLeft + t * bodyWidth
                            val y = waterTopY + sin(t * 2f * PI.toFloat() + wavePhase) * amplitude
                            lineTo(x, y)
                        }
                        lineTo(bodyRight, bodyBottom)
                        close()
                    }

                    drawPath(
                        path = wavePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                waterTopColor.copy(alpha = 0.88f),
                                waterMidColor.copy(alpha = 0.92f),
                                waterBottomColor.copy(alpha = 0.96f)
                            ),
                            startY = waterTopY,
                            endY = bodyBottom
                        )
                    )

                    // Subtle surface foam highlight
                    val surfacePath = Path().apply {
                        val steps = 28
                        for (i in 0..steps) {
                            val t = i.toFloat() / steps.toFloat()
                            val x = bodyLeft + t * bodyWidth
                            val y = waterTopY + sin(t * 2f * PI.toFloat() + wavePhase) * amplitude
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    drawPath(
                        path = surfacePath,
                        color = DawakWhite.copy(alpha = 0.55f),
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Vertical glass specular highlight on left side
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            DawakWhite.copy(alpha = if (isDark) 0.26f else 0.55f),
                            DawakWhite.copy(alpha = 0.04f)
                        ),
                        startY = bodyTop + 14.dp.toPx(),
                        endY = bodyBottom - 16.dp.toPx()
                    ),
                    topLeft = Offset(bodyLeft + 10.dp.toPx(), bodyTop + 14.dp.toPx()),
                    size = Size(8.dp.toPx(), bodyHeight - 30.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                // Measurement ticks on right inner edge
                val tickXEnd = bodyRight - 8.dp.toPx()
                for (level in 1..3) {
                    val tickY = bodyBottom - bodyHeight * (level / 4f)
                    val tickLen = if (level == 2) 14.dp.toPx() else 9.dp.toPx()
                    drawLine(
                        color = DawakWhite.copy(alpha = if (isDark) 0.35f else 0.55f),
                        start = Offset(tickXEnd - tickLen, tickY),
                        end = Offset(tickXEnd, tickY),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Crisp bottle rim outline
            drawPath(
                path = bodyPath,
                color = glassBorder,
                style = Stroke(width = 1.8.dp.toPx())
            )
        }

        // Centered readability pill inside bottle
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isDark) {
                DawakDarkNavy.copy(alpha = 0.72f)
            } else {
                DawakWhite.copy(alpha = 0.88f)
            },
            modifier = Modifier.padding(top = 24.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (goalReached) {
                        if (isDark) AccentTurquoise else AccentEmerald
                    } else {
                        dawakHeadingColor(isDark)
                    }
                )
                Text(
                    text = "${formatLitersShort(intakeLiters)} / ${formatLiters(safeGoal, isArabic)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = dawakSecondaryTextColor(isDark)
                )
            }
        }
    }
}

/**
 * Compact 7-day bar chart built from saved Firestore daily intake logs.
 */
@Composable
fun WaterSevenDayBarChartCard(
    logsByDate: Map<String, WaterDailyLog>,
    currentGoalLiters: Double,
    isDark: Boolean,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val todayIso = remember { WaterTrackerConstants.todayIsoDate() }
    val dates = remember(todayIso) { WaterTrackerConstants.last7DaysIsoDates() }

    val dayBars = remember(dates, logsByDate, currentGoalLiters, isArabic) {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("EEE", if (isArabic) Locale("ar") else Locale.US)
        dates.map { iso ->
            val log = logsByDate[iso]
            val intake = log?.intakeLiters ?: 0.0
            val goal = log?.goalLiters ?: currentGoalLiters
            val shortLabel = runCatching {
                val parsed = parser.parse(iso)
                if (parsed != null) dayFmt.format(parsed) else iso.takeLast(2)
            }.getOrElse { iso.takeLast(2) }
            DayWaterBar(
                isoDate = iso,
                label = shortLabel,
                intakeLiters = intake,
                goalLiters = goal,
                isToday = iso == todayIso
            )
        }
    }

    val safeGoal = currentGoalLiters.coerceAtLeast(WaterTrackerConstants.MIN_DAILY_GOAL_LITERS)
    val maxScale = remember(dayBars, safeGoal) {
        val peak = dayBars.maxOfOrNull { it.intakeLiters } ?: 0.0
        maxOf(safeGoal, peak, 3.0) * 1.12
    }
    val goalDaysCount = dayBars.count { it.intakeLiters >= it.goalLiters - 0.001 }

    RoyalGlassCard(
        cornerRadius = DawakTokens.RadiusCard,
        accentColor = AccentCyan,
        modifier = modifier
            .fillMaxWidth()
            .testTag("water_7day_chart_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.BarChart,
                        contentDescription = null,
                        tint = if (isDark) AccentCyan else DawakPrimaryBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isArabic) "آخر 7 أيام" else "Last 7 Days",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = (if (goalDaysCount > 0) AccentTurquoise else DawakBrightBlue).copy(
                        alpha = if (isDark) 0.18f else 0.12f
                    )
                ) {
                    Text(
                        text = if (isArabic) "$goalDaysCount / 7 حققت الهدف" else "$goalDaysCount / 7 goal met",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (goalDaysCount > 0) {
                            if (isDark) AccentTurquoise else AccentEmerald
                        } else {
                            if (isDark) AccentCyan else DawakPrimaryBlue
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Chart area in LTR chronological order (oldest -> today)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                ) {
                    val goalRatio = (safeGoal / maxScale).toFloat().coerceIn(0.1f, 0.95f)
                    val goalLineColor = if (isDark) AccentCyan.copy(alpha = 0.45f) else DawakPrimaryBlue.copy(alpha = 0.4f)

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 18.dp, bottom = 24.dp)
                    ) {
                        val goalY = size.height * (1f - goalRatio)
                        drawLine(
                            color = goalLineColor,
                            start = Offset(0f, goalY),
                            end = Offset(size.width, goalY),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        dayBars.forEach { bar ->
                            val targetFraction = (bar.intakeLiters / maxScale).toFloat().coerceIn(0f, 1f)
                            val animFraction by animateFloatAsState(
                                targetValue = targetFraction,
                                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                                label = "bar_${bar.isoDate}"
                            )
                            val metGoal = bar.intakeLiters >= bar.goalLiters - 0.001
                            val barBrush = when {
                                bar.intakeLiters <= 0.0 -> Brush.verticalGradient(
                                    colors = listOf(
                                        if (isDark) Color(0x2293C5FD) else Color(0x337CB4F0),
                                        if (isDark) Color(0x1493C5FD) else Color(0x227CB4F0)
                                    )
                                )

                                metGoal -> Brush.verticalGradient(
                                    colors = listOf(AccentTurquoise, DawakBrightBlue)
                                )

                                else -> Brush.verticalGradient(
                                    colors = listOf(AccentCyan, DawakPrimaryBlue)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(142.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    text = if (bar.intakeLiters > 0.0) formatLitersShort(bar.intakeLiters) else "",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (bar.isToday) {
                                        if (isDark) AccentCyan else DawakPrimaryBlue
                                    } else {
                                        dawakSecondaryTextColor(isDark)
                                    },
                                    maxLines = 1,
                                    modifier = Modifier.height(16.dp)
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    val barHeightDp = (94f * animFraction).dp.coerceAtLeast(
                                        if (bar.intakeLiters > 0.0) 8.dp else 4.dp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(if (bar.isToday) 22.dp else 18.dp)
                                            .height(barHeightDp)
                                            .background(
                                                brush = barBrush,
                                                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                                            )
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = if (bar.isToday) {
                                        if (isArabic) "اليوم" else "Today"
                                    } else {
                                        bar.label
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = if (bar.isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = if (bar.isToday) {
                                        if (isDark) AccentCyan else DawakPrimaryBlue
                                    } else {
                                        dawakSecondaryTextColor(isDark)
                                    },
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.height(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = if (isArabic) {
                    "الخط المتقطع يمثل هدفك اليومي (${formatLiters(safeGoal, true)})"
                } else {
                    "Dashed line shows your daily goal (${formatLiters(safeGoal, false)})"
                },
                style = MaterialTheme.typography.labelSmall,
                color = dawakSecondaryTextColor(isDark)
            )
        }
    }
}

private data class DayWaterBar(
    val isoDate: String,
    val label: String,
    val intakeLiters: Double,
    val goalLiters: Double,
    val isToday: Boolean
)
