package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.sin

/**
 * Standard sizes for [PillLoader]:
 * - [Small] (28dp): bottom of lists (pagination) and under the search bar while searching.
 * - [Medium] (56dp): first load and while retrying after an error.
 * - [Large] (88dp): full empty-state loading.
 */
enum class PillLoaderSize(val sizeDp: Dp) {
    Small(28.dp),
    Medium(56.dp),
    Large(88.dp)
}

/**
 * Reusable capsule-shaped loader composable ("PillLoader"):
 * - A capsule split into two halves:
 *   - Dark mode: turquoise gradient (#19F0D0 -> #1AA7F0) + white half, with a thin glossy highlight
 *     and soft pulsing turquoise glow.
 *   - Light mode: royal blue gradient (#258BE8 -> #1264A3) + white half with a light gray-blue
 *     outline (#8FB0D4) so the white half stays clearly visible.
 * - Loops smoothly (~1.6s per cycle): the pill rotates slowly while the colored half fills from
 *   empty to full, then resets, with a soft pulsing glow.
 * - Respects the device's "reduce motion" setting (static pill with a simple opacity pulse).
 * - Accessibility description: "جاري التحميل" (AR) / "Loading" (EN).
 */
@Composable
fun PillLoader(
    size: PillLoaderSize = PillLoaderSize.Medium,
    language: AppLanguage = AppLanguage.AR,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val reducedMotion = rememberPrefersReducedMotion()
    val a11yDescription = if (language == AppLanguage.AR) "جاري التحميل" else "Loading"

    val infiniteTransition = rememberInfiniteTransition(label = "pillLoaderTransition")

    // Main 1.6s (1600ms) loop progress [0f..1f]
    val cycleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (reducedMotion) 0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pillCycleProgress"
    )

    // Reduce-motion simple opacity pulse
    val reducedMotionAlpha by infiniteTransition.animateFloat(
        initialValue = if (reducedMotion) 0.48f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pillReducedMotionAlpha"
    )

    val coloredStart = if (isDark) Color(0xFF19F0D0) else Color(0xFF258BE8)
    val coloredEnd = if (isDark) Color(0xFF1AA7F0) else Color(0xFF1264A3)
    val glowColor = if (isDark) Color(0xFF19F0D0) else Color(0xFF258BE8)
    val whiteHalfTop = Color(0xFFFFFFFF)
    val whiteHalfBottom = if (isDark) Color(0xFFE4F0FF) else Color(0xFFF2F7FD)
    val whiteHalfOutlineColor = if (isDark) {
        Color.White.copy(alpha = 0.50f)
    } else {
        Color(0xFF8AAAD0) // Light gray-blue outline so the white half stays clearly visible in light mode
    }

    Canvas(
        modifier = modifier
            .size(size.sizeDp)
            .graphicsLayer {
                alpha = if (reducedMotion) reducedMotionAlpha else 1f
            }
            .semantics {
                contentDescription = a11yDescription
            }
            .testTag("pill_loader_${size.name.lowercase()}")
    ) {
        val canvasDim = this.size.minDimension
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // Pill dimensions fit comfortably inside the square bounds at any rotation angle
        val pillWidth = canvasDim * 0.76f
        val pillHeight = canvasDim * 0.35f
        val pillRadius = pillHeight / 2f
        val pillLeft = center.x - pillWidth / 2f
        val pillTop = center.y - pillHeight / 2f
        val pillRight = center.x + pillWidth / 2f
        val pillBottom = center.y + pillHeight / 2f

        // Smooth rotation and fill cycle over 1.6s:
        // - Fills from 0 -> 1 during 0.00..0.76, holds full 0.76..0.86, resets 1 -> 0 during 0.86..1.00
        val fillFraction = if (reducedMotion) {
            1f
        } else {
            when {
                cycleProgress < 0.76f -> {
                    val t = (cycleProgress / 0.76f).coerceIn(0f, 1f)
                    // Ease out cubic
                    1f - (1f - t) * (1f - t) * (1f - t)
                }
                cycleProgress < 0.86f -> 1f
                else -> {
                    val t = ((cycleProgress - 0.86f) / 0.14f).coerceIn(0f, 1f)
                    (1f - t).coerceIn(0f, 1f)
                }
            }
        }

        val rotationDegrees = if (reducedMotion) {
            -28f
        } else {
            -28f + (cycleProgress * 360f)
        }

        val glowPulse = if (reducedMotion) {
            0.55f
        } else {
            (0.35f + 0.65f * sin(cycleProgress * PI).toFloat()).coerceIn(0.25f, 1f)
        }

        rotate(degrees = rotationDegrees, pivot = center) {
            // 1) Soft pulsing turquoise/blue glow behind the pill
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = (if (isDark) 0.42f else 0.24f) * glowPulse),
                        glowColor.copy(alpha = (if (isDark) 0.14f else 0.08f) * glowPulse),
                        Color.Transparent
                    ),
                    center = center,
                    radius = canvasDim * 0.48f
                ),
                radius = canvasDim * 0.48f,
                center = center
            )

            val capsulePath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(pillLeft, pillTop, pillRight, pillBottom),
                        cornerRadius = CornerRadius(pillRadius, pillRadius)
                    )
                )
            }

            val halfWidth = pillWidth / 2f

            clipPath(capsulePath) {
                // 2) Left half: colored half track + animated fill from empty to full
                drawRect(
                    color = if (isDark) {
                        Color(0xFF07225C).copy(alpha = 0.88f)
                    } else {
                        Color(0xFFDCEBFA)
                    },
                    topLeft = Offset(pillLeft, pillTop),
                    size = Size(halfWidth, pillHeight)
                )

                val filledW = (halfWidth * fillFraction).coerceIn(0f, halfWidth)
                if (filledW > 0.5f) {
                    // Fill grows smoothly from the center seam toward the outer cap
                    val fillStartX = center.x - filledW
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(coloredStart, coloredEnd),
                            startX = pillLeft,
                            endX = center.x
                        ),
                        topLeft = Offset(fillStartX, pillTop),
                        size = Size(filledW, pillHeight)
                    )
                }

                // 3) Right half: crisp white half with subtle 3D cylinder shading
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(whiteHalfTop, whiteHalfBottom),
                        startY = pillTop,
                        endY = pillBottom
                    ),
                    topLeft = Offset(center.x, pillTop),
                    size = Size(halfWidth, pillHeight)
                )

                // Center seam divider between the two halves
                drawLine(
                    color = if (isDark) {
                        Color.White.copy(alpha = 0.55f)
                    } else {
                        Color(0xFF8AAAD0)
                    },
                    start = Offset(center.x, pillTop),
                    end = Offset(center.x, pillBottom),
                    strokeWidth = (canvasDim * 0.024f).coerceAtLeast(1.dp.toPx())
                )

                // 4) Thin glossy highlight along the top curve of the capsule
                val highlightInsetX = pillRadius * 0.55f
                val highlightTopY = pillTop + pillHeight * 0.16f
                val highlightHeight = (pillHeight * 0.20f).coerceAtLeast(1.5.dp.toPx())
                val highlightWidth = (pillWidth - highlightInsetX * 2f).coerceAtLeast(2f)
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.72f else 0.85f),
                            Color.White.copy(alpha = if (isDark) 0.45f else 0.55f),
                            Color.White.copy(alpha = if (isDark) 0.72f else 0.85f)
                        ),
                        startX = pillLeft + highlightInsetX,
                        endX = pillRight - highlightInsetX
                    ),
                    topLeft = Offset(pillLeft + highlightInsetX, highlightTopY),
                    size = Size(highlightWidth, highlightHeight),
                    cornerRadius = CornerRadius(highlightHeight / 2f, highlightHeight / 2f)
                )
            }

            // 5) Capsule outline (light gray-blue in light mode so the white half stays clearly visible)
            val strokePx = (canvasDim * 0.026f).coerceIn(1.dp.toPx(), 2.dp.toPx())
            drawRoundRect(
                color = whiteHalfOutlineColor,
                topLeft = Offset(pillLeft, pillTop),
                size = Size(pillWidth, pillHeight),
                cornerRadius = CornerRadius(pillRadius, pillRadius),
                style = Stroke(width = strokePx)
            )
        }
    }
}
