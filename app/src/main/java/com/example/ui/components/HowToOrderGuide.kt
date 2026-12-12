package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.Strings
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldDeep
import com.example.ui.theme.AccentTealDeep
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor

private enum class GuideStepVisual {
    BROWSE,
    CART,
    REVIEW,
    CONFIRM
}

private data class HowToOrderStepSpec(
    val number: Int,
    val title: String,
    val description: String,
    val topColor: Color,
    val bottomColor: Color,
    val goldAccent: Boolean = false,
    val visual: GuideStepVisual
)

/**
 * Illustrated 4-step "How to order from Dawak" guide shown when orders history is empty.
 * Uses only transform/opacity staggered animations (no blur) and follows existing theme tokens.
 */
@Composable
fun HowToOrderGuide(
    strings: Strings,
    onStartShopping: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val scrollState = rememberScrollState()
    val steps = listOf(
        HowToOrderStepSpec(
            number = 1,
            title = strings.howToOrderStep1Title,
            description = strings.howToOrderStep1Desc,
            topColor = DawakBrightBlue,
            bottomColor = DawakPrimaryBlue,
            visual = GuideStepVisual.BROWSE
        ),
        HowToOrderStepSpec(
            number = 2,
            title = strings.howToOrderStep2Title,
            description = strings.howToOrderStep2Desc,
            topColor = AccentCyan,
            bottomColor = Color(0xFF0284C7),
            visual = GuideStepVisual.CART
        ),
        HowToOrderStepSpec(
            number = 3,
            title = strings.howToOrderStep3Title,
            description = strings.howToOrderStep3Desc,
            topColor = AccentTurquoise,
            bottomColor = AccentTealDeep,
            visual = GuideStepVisual.REVIEW
        ),
        HowToOrderStepSpec(
            number = 4,
            title = strings.howToOrderStep4Title,
            description = strings.howToOrderStep4Desc,
            topColor = DawakBrightBlue,
            bottomColor = DawakDarkNavy,
            goldAccent = true,
            visual = GuideStepVisual.CONFIRM
        )
    )

    val bottomNavPadding = LocalBottomNavContentPadding.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(
                start = 16.dp,
                top = 10.dp,
                end = 16.dp,
                bottom = maxOf(bottomNavPadding, 16.dp)
            )
            .testTag("how_to_order_guide"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Card
        RoyalGlassCard(
            cornerRadius = 24.dp,
            isHighlighted = true,
            accentColor = DawakBrightBlue,
            modifier = Modifier
                .fillMaxWidth()
                .royalStaggeredEntrance(0)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                DawakBrandPattern(
                    modifier = Modifier.matchParentSize(),
                    onDarkSurface = isDark
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DawakIconLogo(
                            size = 42.dp,
                            cornerRadius = 12.dp,
                            contentDescription = strings.pharmacyName
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.howToOrderTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark),
                                modifier = Modifier.testTag("how_to_order_title")
                            )
                            Text(
                                text = strings.howToOrderSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }
                    }
                    RoyalSectionDivider(accentColor = DawakBrightBlue)
                }
            }
        }

        // 4 Connected Steps
        RoyalGlassCard(
            cornerRadius = 24.dp,
            accentColor = AccentCyan,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                steps.forEachIndexed { idx, step ->
                    val nextStep = steps.getOrNull(idx + 1)
                    HowToOrderStepRow(
                        step = step,
                        nextTopColor = nextStep?.let { if (it.goldAccent) AccentGold else it.topColor },
                        isDark = isDark,
                        index = idx + 1
                    )
                }
            }
        }

        // Prominent Start Shopping CTA
        RoyalGradientButton(
            onClick = onStartShopping,
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .royalStaggeredEntrance(5)
                .testTag("start_shopping_button")
        ) {
            Icon(
                imageVector = Icons.Filled.ShoppingBag,
                contentDescription = null,
                tint = DawakWhite,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = strings.startShopping,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DawakWhite
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun HowToOrderStepRow(
    step: HowToOrderStepSpec,
    nextTopColor: Color?,
    isDark: Boolean,
    index: Int
) {
    val badgeAccent = if (step.goldAccent) AccentGold else step.topColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .royalStaggeredEntrance(index)
            .testTag("how_to_order_step_${step.number}"),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Icon + subtle dashed vertical connector column (auto-mirrors in RTL/LTR)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(56.dp)
        ) {
            Step3DVectorBadge(
                visual = step.visual,
                topColor = step.topColor,
                bottomColor = step.bottomColor,
                goldAccent = step.goldAccent
            )
            if (nextTopColor != null) {
                val startConnectorColor = badgeAccent.copy(alpha = if (isDark) 0.65f else 0.52f)
                val endConnectorColor = nextTopColor.copy(alpha = if (isDark) 0.55f else 0.45f)
                Canvas(
                    modifier = Modifier
                        .width(4.dp)
                        .height(34.dp)
                        .padding(vertical = 4.dp)
                ) {
                    val x = size.width / 2f
                    drawLine(
                        brush = Brush.verticalGradient(listOf(startConnectorColor, endConnectorColor)),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
                    )
                }
            }
        }

        // Number badge + Title + 1-line Description
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 2.dp, bottom = if (nextTopColor != null) 14.dp else 2.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeAccent.copy(alpha = if (isDark) 0.22f else 0.14f),
                    border = BorderStroke(1.dp, badgeAccent.copy(alpha = if (isDark) 0.55f else 0.42f))
                ) {
                    Box(
                        modifier = Modifier.size(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${step.number}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) {
                                lerp(badgeAccent, DawakWhite, 0.28f)
                            } else if (step.goldAccent) {
                                AccentGoldDeep
                            } else {
                                step.bottomColor
                            }
                        )
                    }
                }
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = step.description,
                style = MaterialTheme.typography.bodySmall,
                color = dawakBodyColor(isDark)
            )
        }
    }
}

/**
 * Custom 3D vector Canvas icon badge matching Dawak's squircle lighting grammar:
 * multi-stop linear gradient, radial top-left specular sheen, soft bottom rim, and vector illustration.
 */
@Composable
private fun Step3DVectorBadge(
    visual: GuideStepVisual,
    topColor: Color,
    bottomColor: Color,
    goldAccent: Boolean
) {
    val midColor = lerp(topColor, bottomColor, 0.50f)
    val rimLight = if (goldAccent) AccentGold else DawakWhite.copy(alpha = 0.58f)

    Box(
        modifier = Modifier
            .size(54.dp)
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(17.dp),
                ambientColor = topColor.copy(alpha = 0.42f),
                spotColor = bottomColor.copy(alpha = 0.58f)
            )
            .clip(RoundedCornerShape(17.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(topColor, midColor, bottomColor),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-left 4D specular lighting bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DawakWhite.copy(alpha = 0.46f),
                        DawakWhite.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.24f, h * 0.18f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = Offset(w * 0.24f, h * 0.18f)
            )
            // Bottom-right ambient bounce highlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (goldAccent) AccentGold else topColor).copy(alpha = 0.30f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.84f, h * 0.86f),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(w * 0.84f, h * 0.86f)
            )
            // Inner bevel rim
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        rimLight,
                        if (goldAccent) AccentGoldDeep.copy(alpha = 0.72f) else DawakDarkNavy.copy(alpha = 0.26f)
                    )
                ),
                topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                size = Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
                cornerRadius = CornerRadius(17.dp.toPx(), 17.dp.toPx()),
                style = Stroke(width = if (goldAccent) 1.7.dp.toPx() else 1.4.dp.toPx())
            )

            // Foreground 3D vector artwork per step
            when (visual) {
                GuideStepVisual.BROWSE -> {
                    // Shadow + 3D Magnifying glass over a pill capsule
                    rotate(degrees = -28f, pivot = Offset(w * 0.44f, h * 0.45f)) {
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(DawakWhite, DawakSkyBlue)
                            ),
                            topLeft = Offset(w * 0.28f, h * 0.36f),
                            size = Size(w * 0.32f, h * 0.16f),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                    // Magnifier rim shadow
                    drawCircle(
                        color = DawakDeepestNavy.copy(alpha = 0.28f),
                        radius = w * 0.22f,
                        center = Offset(w * 0.46f, h * 0.46f + 1.5.dp.toPx()),
                        style = Stroke(width = 3.2.dp.toPx())
                    )
                    // Magnifier rim
                    drawCircle(
                        brush = Brush.linearGradient(listOf(DawakWhite, DawakSkyBlue)),
                        radius = w * 0.22f,
                        center = Offset(w * 0.45f, h * 0.45f),
                        style = Stroke(width = 3.2.dp.toPx())
                    )
                    // Magnifier handle
                    drawLine(
                        brush = Brush.linearGradient(listOf(DawakWhite, DawakSkyBlue)),
                        start = Offset(w * 0.60f, h * 0.60f),
                        end = Offset(w * 0.77f, h * 0.77f),
                        strokeWidth = 3.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                GuideStepVisual.CART -> {
                    // 3D Shopping cart with gradient basket and glowing wheels
                    val basketPath = Path().apply {
                        moveTo(w * 0.20f, h * 0.31f)
                        lineTo(w * 0.30f, h * 0.31f)
                        lineTo(w * 0.38f, h * 0.60f)
                        lineTo(w * 0.74f, h * 0.60f)
                        lineTo(w * 0.81f, h * 0.38f)
                        lineTo(w * 0.33f, h * 0.38f)
                    }
                    drawPath(
                        path = basketPath,
                        color = DawakDeepestNavy.copy(alpha = 0.24f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = basketPath,
                        brush = Brush.verticalGradient(listOf(DawakWhite, DawakSkyBlue)),
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Small capsule inside basket
                    drawRoundRect(
                        color = DawakWhite.copy(alpha = 0.88f),
                        topLeft = Offset(w * 0.47f, h * 0.43f),
                        size = Size(w * 0.19f, h * 0.10f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    // Cart wheels
                    drawCircle(color = DawakWhite, radius = 3.2.dp.toPx(), center = Offset(w * 0.43f, h * 0.73f))
                    drawCircle(color = DawakWhite, radius = 3.2.dp.toPx(), center = Offset(w * 0.69f, h * 0.73f))
                }

                GuideStepVisual.REVIEW -> {
                    // 3D Checklist card with luminous checkmarks
                    drawRoundRect(
                        color = DawakDeepestNavy.copy(alpha = 0.25f),
                        topLeft = Offset(w * 0.27f, h * 0.24f + 1.5.dp.toPx()),
                        size = Size(w * 0.48f, h * 0.56f),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(DawakWhite, DawakSkyBlue.copy(alpha = 0.92f))),
                        topLeft = Offset(w * 0.26f, h * 0.23f),
                        size = Size(w * 0.48f, h * 0.56f),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                    // Top clipboard clip
                    drawRoundRect(
                        color = AccentTealDeep,
                        topLeft = Offset(w * 0.41f, h * 0.19f),
                        size = Size(w * 0.18f, h * 0.08f),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    // Checklist lines
                    val lineBrush = Brush.horizontalGradient(listOf(AccentTealDeep, AccentTurquoise))
                    drawLine(
                        brush = lineBrush,
                        start = Offset(w * 0.36f, h * 0.42f),
                        end = Offset(w * 0.64f, h * 0.42f),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        brush = lineBrush,
                        start = Offset(w * 0.36f, h * 0.54f),
                        end = Offset(w * 0.64f, h * 0.54f),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        brush = lineBrush,
                        start = Offset(w * 0.36f, h * 0.66f),
                        end = Offset(w * 0.55f, h * 0.66f),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                GuideStepVisual.CONFIRM -> {
                    // Gold-accented 3D confirmation seal with bold check
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(AccentGold.copy(alpha = 0.45f), Color.Transparent)
                        ),
                        radius = w * 0.36f,
                        center = Offset(w * 0.50f, h * 0.50f)
                    )
                    drawCircle(
                        brush = Brush.linearGradient(listOf(AccentGold, AccentGoldDeep)),
                        radius = w * 0.28f,
                        center = Offset(w * 0.50f, h * 0.50f)
                    )
                    drawCircle(
                        color = DawakWhite.copy(alpha = 0.65f),
                        radius = w * 0.28f,
                        center = Offset(w * 0.50f, h * 0.50f),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    val checkPath = Path().apply {
                        moveTo(w * 0.38f, h * 0.51f)
                        lineTo(w * 0.46f, h * 0.60f)
                        lineTo(w * 0.63f, h * 0.41f)
                    }
                    drawPath(
                        path = checkPath,
                        color = DawakDeepestNavy.copy(alpha = 0.25f),
                        style = Stroke(width = 3.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = checkPath,
                        color = DawakWhite,
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}
