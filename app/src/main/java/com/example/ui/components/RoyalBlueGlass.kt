package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Glowing translucent glass surface built for Dawak:
 * - No backdrop blur (high performance & crisp readability)
 * - 0.dp Material shadow elevation with custom soft drawBehind drop shadow
 * - Subtle vertical translucent gradient + category-tinted 1.dp rim + 1.dp inner top glint
 */
@Composable
fun RoyalGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = DawakTokens.RadiusCard,
    isHighlighted: Boolean = false,
    accentGlow: Boolean = isHighlighted,
    accentColor: Color = DawakBrightBlue,
    elevatedSurface: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val hasCustomAccent = accentColor != DawakBrightBlue
    val colorAnimDuration = if (seniorMode) 500 else 300

    val topColor by animateColorAsState(
        targetValue = when {
            seniorMode && isDark && elevatedSurface -> DawakTokens.SeniorDarkSurfaceElevated
            seniorMode && isDark -> DawakTokens.SeniorDarkSurface
            seniorMode -> DawakTokens.SeniorLightSurface
            isDark && elevatedSurface -> DawakTokens.DarkGlassElevated
            isDark -> DawakTokens.DarkGlassTop
            elevatedSurface -> DawakTokens.LightGlassElevated
            else -> DawakTokens.LightGlassTop
        },
        animationSpec = tween(colorAnimDuration, easing = FastOutSlowInEasing),
        label = "glassTop"
    )
    val bottomColor by animateColorAsState(
        targetValue = when {
            seniorMode && isDark && elevatedSurface -> DawakTokens.SeniorDarkSurfaceElevated
            seniorMode && isDark -> DawakTokens.SeniorDarkSurface
            seniorMode -> DawakTokens.SeniorLightSurface
            isDark && elevatedSurface -> Color(0xCC06213F)
            isDark -> DawakTokens.DarkGlassBottom
            elevatedSurface -> Color(0xF5F6FAFF)
            else -> DawakTokens.LightGlassBottom
        },
        animationSpec = tween(colorAnimDuration, easing = FastOutSlowInEasing),
        label = "glassBottom"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            seniorMode && isHighlighted -> if (isDark) DawakWhite else DawakDarkNavy
            seniorMode && isDark -> DawakTokens.SeniorDarkBorder
            seniorMode -> DawakTokens.SeniorLightBorder
            isHighlighted -> accentColor.copy(alpha = if (isDark) 0.68f else 0.58f)
            hasCustomAccent -> accentColor.copy(alpha = if (isDark) 0.36f else 0.36f)
            isDark -> DawakTokens.DarkGlassBorder
            else -> DawakTokens.LightGlassBorder
        },
        animationSpec = tween(if (seniorMode) 420 else 260),
        label = "glassBorder"
    )
    val innerHighlight = if (isDark) DawakTokens.DarkInnerHighlight else DawakTokens.LightInnerHighlight
    val glowColor = when {
        seniorMode -> Color.Transparent
        accentGlow -> accentColor.copy(alpha = if (isDark) 0.18f else 0.14f)
        hasCustomAccent -> accentColor.copy(alpha = if (isDark) 0.08f else 0.07f)
        else -> Color.Transparent
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && !seniorMode) 0.985f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "cardPressScale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                val radiusPx = cornerRadius.toPx()
                if (!seniorMode) {
                    // Soft ambient card elevation shadow (blue-tinted in Light Mode)
                    drawRoundRect(
                        color = if (isDark) Color(0x3D020D1C) else Color(0xFF1E6FD9).copy(alpha = 0.18f),
                        topLeft = Offset(0f, 3.dp.toPx()),
                        size = size,
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                }
                if (glowColor.alpha > 0f) {
                    drawRoundRect(
                        color = glowColor,
                        topLeft = Offset(-2.5.dp.toPx(), -1.dp.toPx()),
                        size = size.copy(
                            width = size.width + 5.dp.toPx(),
                            height = size.height + 5.dp.toPx()
                        ),
                        cornerRadius = CornerRadius(radiusPx + 2.5.dp.toPx(), radiusPx + 2.5.dp.toPx())
                    )
                }
            }
            .clip(shape)
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(listOf(topColor, bottomColor))
                val inset = cornerRadius.toPx().coerceAtMost(size.width * 0.25f)
                val glintColor = if (hasCustomAccent) {
                    accentColor.copy(alpha = if (isDark) 0.42f else 0.30f)
                } else {
                    innerHighlight
                }
                val glintBrush = Brush.horizontalGradient(
                    listOf(Color.Transparent, glintColor, Color.Transparent)
                )
                val strokePx = 1.dp.toPx()
                val glintStart = Offset(inset * 0.45f, strokePx)
                val glintEnd = Offset(size.width - inset * 0.45f, strokePx)
                onDrawWithContent {
                    drawRect(brush = bgBrush)
                    drawContent()
                    if (!seniorMode) {
                        // 1.dp soft top inner light glint tinted subtly by accent
                        drawLine(
                            brush = glintBrush,
                            start = glintStart,
                            end = glintEnd,
                            strokeWidth = strokePx
                        )
                    }
                }
            }
            .border(
                width = when {
                    seniorMode -> 2.dp
                    isHighlighted -> 1.25.dp
                    else -> 1.dp
                },
                color = borderColor,
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier
                        .defaultMinSize(minHeight = if (seniorMode) 56.dp else 0.dp)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(
                                color = accentColor
                            ),
                            onClick = onClick
                        )
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Clean thin divider for separating card headers, settings groups, and screen sections.
 */
@Composable
fun RoyalSectionDivider(
    modifier: Modifier = Modifier,
    accentColor: Color? = null
) {
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    if (seniorMode) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    if (isDark) DawakTokens.SeniorDarkDividerColor else DawakTokens.SeniorLightDividerColor
                )
        )
        return
    }
    val lineColor = when {
        accentColor != null -> accentColor.copy(alpha = if (isDark) 0.26f else 0.20f)
        isDark -> DawakTokens.DarkDividerColor
        else -> DawakTokens.LightDividerColor
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, lineColor, lineColor, Color.Transparent)
                )
            )
    )
}

/**
 * Primary Royal Medical Blue CTA Button:
 * Horizontal gradient #258BE8 -> #1264A3, subtle blue glow, press scale 0.97, >=48.dp touch height (>=56.dp in Senior Mode).
 */
@Composable
fun RoyalGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    customGradientColors: List<Color>? = null,
    content: @Composable RowScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !isLoading && !seniorMode) 0.97f else 1f,
        animationSpec = spring(stiffness = 550f),
        label = "btnPressScale"
    )
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val gradientBrush = remember(enabled, customGradientColors, seniorMode, isDark) {
        val gradientColors = when {
            !enabled -> listOf(
                DawakPrimaryBlue.copy(alpha = 0.35f),
                DawakDarkNavy.copy(alpha = 0.45f)
            )
            customGradientColors != null && customGradientColors.size >= 2 -> customGradientColors
            seniorMode && !isDark -> listOf(DawakPrimaryBlue, DawakDarkNavy)
            else -> listOf(DawakBrightBlue, DawakPrimaryBlue)
        }
        Brush.horizontalGradient(gradientColors)
    }
    val minTouch = if (seniorMode) 56.dp else 48.dp

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = minTouch, minHeight = minTouch)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (enabled && !seniorMode) {
                    val r = cornerRadius.toPx()
                    drawRoundRect(
                        color = DawakBrightBlue.copy(alpha = if (isDark) 0.28f else 0.20f),
                        topLeft = Offset(-2.dp.toPx(), 3.dp.toPx()),
                        size = size.copy(
                            width = size.width + 4.dp.toPx(),
                            height = size.height + 3.dp.toPx()
                        ),
                        cornerRadius = CornerRadius(r + 2.dp.toPx(), r + 2.dp.toPx())
                    )
                }
            }
            .clip(shape)
            .background(gradientBrush)
            .border(
                width = if (seniorMode) 2.dp else 1.dp,
                color = when {
                    !enabled -> Color.Transparent
                    seniorMode && isDark -> DawakSkyBlue
                    seniorMode -> DawakDarkNavy
                    else -> DawakSkyBlue.copy(alpha = 0.32f)
                },
                shape = shape
            )
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = DawakWhite),
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = DawakWhite,
                strokeWidth = if (seniorMode) 3.dp else 2.dp,
                modifier = Modifier.size(if (seniorMode) 24.dp else 20.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

/**
 * Semantic status pill badge with translucent tint fill and 1.dp rim (high-contrast solid border in Senior Mode).
 */
@Composable
fun RoyalStatusBadge(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = when {
            seniorMode && isDark -> DawakTokens.SeniorDarkSurfaceElevated
            seniorMode -> DawakSkyBlue
            else -> color.copy(alpha = if (isDark) 0.20f else 0.14f)
        },
        border = BorderStroke(
            width = if (seniorMode) 1.5.dp else 1.dp,
            color = when {
                seniorMode && isDark -> DawakSkyBlue
                seniorMode -> DawakPrimaryBlue
                else -> color.copy(alpha = if (isDark) 0.45f else 0.34f)
            }
        ),
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (seniorMode) 12.dp else 10.dp,
                vertical = if (seniorMode) 6.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            leadingIcon?.invoke()
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = when {
                    seniorMode && isDark -> DawakWhite
                    seniorMode -> DawakDarkNavy
                    isDark && (color == DawakPrimaryBlue || color == DawakDarkNavy) -> DawakSkyBlue
                    isDark -> androidx.compose.ui.graphics.lerp(color, DawakWhite, 0.22f)
                    else -> color
                }
            )
        }
    }
}

/**
 * Blue-tinted shimmer skeleton placeholder for loading cards.
 */
@Composable
fun RoyalSkeletonCard(
    modifier: Modifier = Modifier,
    height: Dp = 96.dp
) {
    val isDark = LocalIsDarkTheme.current
    val seniorMode = LocalSeniorMode.current
    val pulse = if (seniorMode) {
        0.24f
    } else {
        val transition = rememberInfiniteTransition(label = "royalSkeleton")
        transition.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.34f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "skeletonAlpha"
        ).value
    }
    RoyalGlassCard(modifier = modifier.fillMaxWidth().height(height)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val barColor = if (isDark) DawakBrightBlue.copy(alpha = pulse) else DawakPrimaryBlue.copy(alpha = pulse * 0.65f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(barColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(barColor.copy(alpha = barColor.alpha * 0.7f))
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .width(90.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(barColor.copy(alpha = barColor.alpha * 0.85f))
            )
        }
    }
}

/**
 * GPU-friendly transform+opacity staggered entrance animation for list/grid items.
 */
@Composable
fun Modifier.royalStaggeredEntrance(
    index: Int,
    reducedMotion: Boolean = rememberPrefersReducedMotion()
): Modifier {
    val alpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val offsetY = remember { Animatable(if (reducedMotion) 0f else 18f) }

    LaunchedEffect(index, reducedMotion) {
        if (reducedMotion) {
            alpha.snapTo(1f)
            offsetY.snapTo(0f)
        } else {
            val staggerMs = (index.coerceAtMost(8) * 32L)
            delay(staggerMs)
            launch { alpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
            launch { offsetY.animateTo(0f, tween(260, easing = FastOutSlowInEasing)) }
        }
    }

    return this.graphicsLayer {
        this.alpha = alpha.value
        this.translationY = offsetY.value
    }
}
