package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.config.PharmacyConfig
import com.example.data.local.UserEntity
import com.example.i18n.Strings
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldDeep
import com.example.ui.theme.AccentOrangeBottom
import com.example.ui.theme.AccentOrangeTop
import com.example.ui.theme.AccentPurpleBottom
import com.example.ui.theme.AccentPurpleTop
import com.example.ui.theme.AccentRoseBottom
import com.example.ui.theme.AccentRoseTop
import com.example.ui.theme.AccentSkyLightBottom
import com.example.ui.theme.AccentSkyLightTop
import com.example.ui.theme.AccentTealDeep
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSeniorMode
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.dawakDividerColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSubheadingColor

enum class DrawerSquircleGlyph {
    VECTOR,
    SHIELD_LOCK,
    GLASS_CAPSULE,
    MOON_SUN
}

/**
 * Harmonized multi-category 3D/4D drawer icon palette aligned with Royal Medical Blue.
 */
object Drawer3DTokens {
    // Language / Orders / Sky Blue
    val TealTop = AccentSkyLightTop
    val TealBottom = AccentSkyLightBottom

    // Light Theme / Sun: Warm Gold & Orange
    val AmberTop = AccentGold
    val AmberBottom = AccentOrangeBottom

    // Account & Dark Theme: Royal Blue + Gold Accent
    val IndigoTop = DawakBrightBlue
    val IndigoBottom = DawakDarkNavy

    // Medical Services / Bookings: Green & Turquoise
    val EmeraldTop = AccentTurquoise
    val EmeraldBottom = AccentTealDeep

    // Contact / Care: Emerald Green
    val FreshGreenTop = Color(0xFF34D399)
    val FreshGreenBottom = Color(0xFF059669)

    // Privacy / Supplies: Purple
    val VioletBlueTop = AccentPurpleTop
    val VioletBlueBottom = AccentPurpleBottom

    // Import / Cosmetics: Warm Orange
    val OrangeTop = AccentOrangeTop
    val OrangeBottom = AccentOrangeBottom

    // Images / Favorites: Calm Rose
    val PinkCoralTop = AccentRoseTop
    val PinkCoralBottom = AccentRoseBottom

    // My Medicines (Favorites): Calm Teal / Turquoise
    val CalmTealTop = AccentTurquoise
    val CalmTealBottom = Color(0xFF0E7490)

    // Logout: Calm Red
    val SoftRedTop = StatusError
    val SoftRedBottom = Color(0xFF9F1D35)
}

@Composable
fun Drawer3DSquircleIcon(
    topColor: Color,
    bottomColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    glyph: DrawerSquircleGlyph = DrawerSquircleGlyph.VECTOR,
    size: Dp = 44.dp,
    cornerRadius: Dp = 14.dp,
    pressed: Boolean = false,
    selected: Boolean = false,
    goldAccent: Boolean = false,
    contentDescription: String? = null
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val tiltDeg by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) -5f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "squircleTilt"
    )
    val scale by animateFloatAsState(
        targetValue = when {
            pressed && !reducedMotion -> 1.06f
            selected && !reducedMotion -> 1.04f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "squircleScale"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = tiltDeg
            }
            .drawBehind {
                val r = cornerRadius.toPx()
                drawRoundRect(
                    color = (if (goldAccent) AccentGold else topColor).copy(alpha = if (selected) 0.36f else 0.24f),
                    topLeft = Offset(-1.5.dp.toPx(), 2.dp.toPx()),
                    size = this.size.copy(
                        width = this.size.width + 3.dp.toPx(),
                        height = this.size.height + 2.dp.toPx()
                    ),
                    cornerRadius = CornerRadius(r + 2.dp.toPx(), r + 2.dp.toPx())
                )
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(topColor, bottomColor),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DawakWhite.copy(alpha = 0.45f),
                        DawakWhite.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(this.size.width * 0.24f, this.size.height * 0.18f),
                    radius = this.size.minDimension * 0.65f
                ),
                radius = this.size.minDimension * 0.65f,
                center = Offset(this.size.width * 0.24f, this.size.height * 0.18f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        if (goldAccent) AccentGold else DawakWhite.copy(alpha = 0.50f),
                        if (goldAccent) AccentGoldDeep.copy(alpha = 0.65f) else Color.Transparent
                    )
                ),
                topLeft = Offset(0.75.dp.toPx(), 0.75.dp.toPx()),
                size = Size(this.size.width - 1.5.dp.toPx(), this.size.height - 1.5.dp.toPx()),
                cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                style = Stroke(width = if (goldAccent) 1.5.dp.toPx() else 1.dp.toPx())
            )
        }

        val seniorMode = LocalSeniorMode.current
        when (glyph) {
            DrawerSquircleGlyph.SHIELD_LOCK -> {
                ShieldLock3DGlyph(modifier = Modifier.size(if (seniorMode) 28.dp else 23.dp))
            }

            DrawerSquircleGlyph.GLASS_CAPSULE -> {
                GlassCapsule3DGlyph(modifier = Modifier.size(if (seniorMode) 28.dp else 23.dp))
            }

            DrawerSquircleGlyph.MOON_SUN -> {
                MoonSun3DGlyph(modifier = Modifier.size(if (seniorMode) 28.dp else 23.dp))
            }

            DrawerSquircleGlyph.VECTOR -> {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = if (goldAccent) Color(0xFFFFFBEB) else DawakWhite,
                        modifier = Modifier.size(if (seniorMode) 28.dp else 22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShieldLock3DGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.86f, h * 0.22f)
            lineTo(w * 0.86f, h * 0.52f)
            cubicTo(w * 0.86f, h * 0.74f, w * 0.68f, h * 0.87f, w * 0.5f, h * 0.94f)
            cubicTo(w * 0.32f, h * 0.87f, w * 0.14f, h * 0.74f, w * 0.14f, h * 0.52f)
            lineTo(w * 0.14f, h * 0.22f)
            close()
        }
        drawPath(path = shield, color = DawakWhite.copy(alpha = 0.24f))
        drawPath(
            path = shield,
            color = DawakWhite,
            style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
        )
        val lockW = w * 0.30f
        val lockH = h * 0.23f
        val lockLeft = (w - lockW) / 2f
        val lockTop = h * 0.48f
        drawArc(
            color = DawakWhite,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.40f, h * 0.34f),
            size = Size(w * 0.20f, h * 0.24f),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = DawakWhite,
            topLeft = Offset(lockLeft, lockTop),
            size = Size(lockW, lockH),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
        )
    }
}

@Composable
private fun GlassCapsule3DGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val capsuleW = w * 0.48f
        val capsuleH = h * 0.86f
        val left = (w - capsuleW) / 2f
        val top = (h - capsuleH) / 2f
        val corner = capsuleW / 2f

        // Upper translucent glass half
        drawRoundRect(
            color = DawakWhite.copy(alpha = 0.28f),
            topLeft = Offset(left, top),
            size = Size(capsuleW, capsuleH),
            cornerRadius = CornerRadius(corner, corner)
        )
        // Lower frosted filled half of the capsule
        drawRoundRect(
            color = DawakWhite.copy(alpha = 0.78f),
            topLeft = Offset(left, top + capsuleH * 0.48f),
            size = Size(capsuleW, capsuleH * 0.52f),
            cornerRadius = CornerRadius(corner, corner)
        )
        // Center seam line
        drawLine(
            color = DawakWhite,
            start = Offset(left + 1.dp.toPx(), top + capsuleH * 0.50f),
            end = Offset(left + capsuleW - 1.dp.toPx(), top + capsuleH * 0.50f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Crisp glass capsule outline
        drawRoundRect(
            color = DawakWhite,
            topLeft = Offset(left, top),
            size = Size(capsuleW, capsuleH),
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = 1.8.dp.toPx())
        )
        // Specular glass highlight streak on upper left
        drawLine(
            color = DawakWhite.copy(alpha = 0.90f),
            start = Offset(left + capsuleW * 0.28f, top + capsuleH * 0.16f),
            end = Offset(left + capsuleW * 0.28f, top + capsuleH * 0.38f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun MoonSun3DGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = 1.7.dp.toPx()

        // Crescent moon on top-left
        val moonPath = Path().apply {
            moveTo(w * 0.44f, h * 0.14f)
            cubicTo(w * 0.22f, h * 0.16f, w * 0.12f, h * 0.38f, w * 0.22f, h * 0.56f)
            cubicTo(w * 0.31f, h * 0.72f, w * 0.52f, h * 0.72f, w * 0.60f, h * 0.62f)
            cubicTo(w * 0.44f, h * 0.64f, w * 0.32f, h * 0.52f, w * 0.34f, h * 0.34f)
            cubicTo(w * 0.35f, h * 0.25f, w * 0.39f, h * 0.19f, w * 0.44f, h * 0.14f)
            close()
        }
        drawPath(path = moonPath, color = DawakWhite.copy(alpha = 0.92f))

        // Mini radiant sun on bottom-right
        val sunCenter = Offset(w * 0.72f, h * 0.68f)
        val sunRadius = w * 0.14f
        drawCircle(
            color = Color(0xFFFFF7CC),
            radius = sunRadius,
            center = sunCenter
        )
        val rayInner = sunRadius + 2.2.dp.toPx()
        val rayOuter = rayInner + 2.4.dp.toPx()
        for (i in 0 until 8) {
            val angle = Math.toRadians(i * 45.0)
            val cosA = kotlin.math.cos(angle).toFloat()
            val sinA = kotlin.math.sin(angle).toFloat()
            drawLine(
                color = Color(0xFFFFF7CC).copy(alpha = 0.92f),
                start = Offset(sunCenter.x + cosA * rayInner, sunCenter.y + sinA * rayInner),
                end = Offset(sunCenter.x + cosA * rayOuter, sunCenter.y + sinA * rayOuter),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun DrawerSectionTitle(
    title: String,
    isDark: Boolean,
    entranceAlpha: Float,
    entranceTranslationY: Float
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.3.sp,
        color = dawakSubheadingColor(isDark),
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .graphicsLayer {
                alpha = entranceAlpha
                translationY = entranceTranslationY
            }
    )
}

@Composable
fun DrawerSolidGroupCard(
    isDark: Boolean,
    entranceAlpha: Float,
    entranceTranslationY: Float,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val seniorMode = LocalSeniorMode.current
    val shape = RoundedCornerShape(20.dp)
    val surfaceColor = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSurface
        seniorMode -> DawakTokens.SeniorLightSurface
        isDark -> Color(0xFF0A3260)
        else -> DawakWhite
    }
    val borderColor = when {
        seniorMode && isDark -> DawakTokens.SeniorDarkBorder
        seniorMode -> DawakTokens.SeniorLightBorder
        isDark -> DawakSkyBlue.copy(alpha = 0.20f)
        else -> DawakTokens.LightGlassBorder
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = entranceAlpha
                translationY = entranceTranslationY
            }
            .clip(shape)
            .background(surfaceColor)
            .border(width = if (seniorMode) 2.dp else 1.dp, color = borderColor, shape = shape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (seniorMode) 8.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (seniorMode) 4.dp else 2.dp),
            content = content
        )
    }
}

@Composable
fun DrawerGroupDivider(isDark: Boolean) {
    val seniorMode = LocalSeniorMode.current
    HorizontalDivider(
        thickness = if (seniorMode) 1.5.dp else 0.8.dp,
        color = dawakDividerColor(isDark),
        modifier = Modifier.padding(horizontal = 12.dp, vertical = if (seniorMode) 4.dp else 2.dp)
    )
}

@Composable
fun DrawerInteractiveRow(
    title: String,
    isDark: Boolean,
    topColor: Color,
    bottomColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    glyph: DrawerSquircleGlyph = DrawerSquircleGlyph.VECTOR,
    selected: Boolean = false,
    dangerStyle: Boolean = false,
    goldAccent: Boolean = false,
    badgeCount: Int = 0,
    badgeColor: Color = StatusError,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val seniorMode = LocalSeniorMode.current
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "drawerRowScale"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = when {
            isPressed -> 1f
            selected -> 0.85f
            else -> 0f
        },
        animationSpec = tween(150),
        label = "drawerRowGlow"
    )

    val rowShape = RoundedCornerShape(15.dp)
    val rowBg = when {
        dangerStyle && isPressed -> StatusError.copy(alpha = if (isDark) 0.24f else 0.14f)
        dangerStyle -> StatusError.copy(alpha = if (isDark) 0.12f else 0.08f)
        selected -> topColor.copy(alpha = if (isDark) 0.22f else 0.12f)
        isPressed -> topColor.copy(alpha = if (isDark) 0.16f else 0.09f)
        else -> Color.Transparent
    }
    val glowColor = if (dangerStyle) StatusError else topColor
    val titleColor = when {
        dangerStyle -> if (isDark) Color(0xFFFFB4BE) else Color(0xFFB4233C)
        selected -> if (isDark) DawakWhite else DawakDarkNavy
        isDark -> DawakWhite
        else -> DawakDarkNavy
    }
    val subtitleColor = when {
        dangerStyle -> if (isDark) Color(0xFFFFB4BE) else Color(0xFFB4233C)
        else -> dawakSecondaryTextColor(isDark)
    }

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (seniorMode) 60.dp else 54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(rowShape)
            .background(rowBg)
            .then(
                if (glowAlpha > 0.02f) {
                    Modifier.border(
                        width = if (seniorMode) 2.dp else 1.dp,
                        color = glowColor.copy(alpha = 0.62f * glowAlpha),
                        shape = rowShape
                    )
                } else {
                    Modifier
                }
            )
            .then(clickableMod)
            .padding(horizontal = if (seniorMode) 12.dp else 10.dp, vertical = if (seniorMode) 10.dp else 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (seniorMode) 14.dp else 12.dp)
        ) {
            Drawer3DSquircleIcon(
                icon = icon,
                glyph = glyph,
                topColor = topColor,
                bottomColor = bottomColor,
                size = if (seniorMode) 48.dp else 42.dp,
                cornerRadius = 13.dp,
                pressed = isPressed,
                selected = selected,
                goldAccent = goldAccent
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (seniorMode) 4.dp else 2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected || seniorMode) FontWeight.Bold else FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = if (seniorMode) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = subtitleColor,
                        maxLines = if (seniorMode) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = badgeColor
                ) {
                    Text(
                        text = "$badgeCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            if (trailing != null) {
                trailing()
            } else if (onClick != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = when {
                        dangerStyle -> titleColor
                        seniorMode && isDark -> DawakSkyBlue
                        seniorMode -> DawakDarkNavy
                        isDark -> DawakSkyBlue.copy(alpha = 0.65f)
                        else -> DawakPrimaryBlue.copy(alpha = 0.58f)
                    },
                    modifier = Modifier.size(if (seniorMode) 26.dp else 20.dp)
                )
            }
        }
    }
}

@Composable
fun DrawerHeroAccountCard(
    currentUser: UserEntity?,
    isDark: Boolean,
    strings: Strings,
    entranceAlpha: Float,
    entranceTranslationY: Float,
    onOpenAccount: () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current

    var touchTiltX by remember { mutableFloatStateOf(0f) }
    var touchTiltY by remember { mutableFloatStateOf(0f) }

    val avatarOffsetX by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else touchTiltX * with(density) { 4.dp.toPx() },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "avatarOffsetX"
    )
    val avatarOffsetY by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else touchTiltY * with(density) { 4.dp.toPx() },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "avatarOffsetY"
    )
    val avatarRotY by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else touchTiltX * 6f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "avatarRotY"
    )
    val avatarRotX by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else -touchTiltY * 6f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "avatarRotX"
    )

    val cardShape = RoundedCornerShape(22.dp)
    val cardBg = if (isDark) {
        Brush.verticalGradient(colors = listOf(Color(0xFF104076), Color(0xFF0A2A52)))
    } else {
        Brush.verticalGradient(colors = listOf(DawakWhite, DawakSkyBlue.copy(alpha = 0.55f)))
    }
    val borderColor = if (isDark) {
        DawakBrightBlue.copy(alpha = 0.34f)
    } else {
        DawakPrimaryBlue.copy(alpha = 0.18f)
    }

    val isOwner = currentUser?.role == "owner"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = entranceAlpha
                translationY = entranceTranslationY
            }
            .clip(cardShape)
            .background(cardBg)
            .border(1.dp, borderColor, cardShape)
            .pointerInput(reducedMotion) {
                if (!reducedMotion) {
                    detectDragGestures(
                        onDragEnd = {
                            touchTiltX = 0f
                            touchTiltY = 0f
                        },
                        onDragCancel = {
                            touchTiltX = 0f
                            touchTiltY = 0f
                        },
                        onDrag = { _, dragAmount ->
                            touchTiltX = (touchTiltX + dragAmount.x / 56f).coerceIn(-0.7f, 0.7f)
                            touchTiltY = (touchTiltY + dragAmount.y / 56f).coerceIn(-0.7f, 0.7f)
                        }
                    )
                }
            }
            .then(
                if (currentUser != null) {
                    Modifier.clickable { onOpenAccount() }
                } else {
                    Modifier
                }
            )
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .graphicsLayer {
                            translationX = avatarOffsetX
                            translationY = avatarOffsetY
                            rotationX = avatarRotX
                            rotationY = avatarRotY
                            cameraDistance = 12f * density.density
                        },
                    contentAlignment = Alignment.Center
                ) {
                    DawakUserAvatar(
                        user = currentUser,
                        size = 58.dp,
                        borderWidth = 2.5.dp,
                        contentDescription = currentUser?.name ?: strings.guestUserLabel,
                        testTagPrefix = "drawer_hero_avatar"
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(if (currentUser != null) StatusSuccess else Color(0xFF94A3B8))
                            .border(2.dp, if (isDark) DawakDarkNavy else DawakWhite, CircleShape)
                    )
                }

                val currentLang = if (strings.switchLanguage == "EN") {
                    com.example.ui.theme.AppLanguage.AR
                } else {
                    com.example.ui.theme.AppLanguage.EN
                }
                val resolvedDisplayName = currentUser?.let {
                    com.example.data.resolveUserDisplayName(it, currentLang)
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = resolvedDisplayName ?: strings.guestUserLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) DawakWhite else DawakDarkNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = currentUser?.identifier ?: strings.guestSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val chipBg = if (currentUser != null) {
                            AccentGold.copy(alpha = if (isDark) 0.18f else 0.14f)
                        } else {
                            if (isDark) DawakWhite.copy(alpha = 0.10f) else DawakDarkNavy.copy(alpha = 0.08f)
                        }
                        val chipTextColor = if (currentUser != null) {
                            if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E)
                        } else {
                            dawakSecondaryTextColor(isDark)
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = chipBg,
                            border = BorderStroke(
                                0.8.dp,
                                if (currentUser != null) AccentGold.copy(alpha = 0.55f) else Color.Gray.copy(alpha = 0.25f)
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                if (currentUser != null) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = if (isDark) AccentGold else AccentGoldDeep,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = if (currentUser != null) strings.verifiedAccount else strings.guestUserLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = chipTextColor
                                )
                            }
                        }

                        if (isOwner) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AccentGold.copy(alpha = if (isDark) 0.22f else 0.16f),
                                border = BorderStroke(0.8.dp, AccentGold.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = strings.ownerPortal,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFFFEF3C7) else AccentGoldDeep,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (currentUser == null) {
                RoyalGradientButton(
                    onClick = onOpenAccount,
                    cornerRadius = 15.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawer_login_item")
                ) {
                    Text(
                        text = strings.signInCreateAccountCta,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite
                    )
                }
            }
        }
    }
}

@Composable
fun DrawerContactExpansionCard(
    visible: Boolean,
    isDark: Boolean,
    language: AppLanguage,
    strings: Strings,
    context: Context,
    ownerUser: UserEntity? = null
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
    ) {
        val innerBg = if (isDark) DawakDarkNavy.copy(alpha = 0.72f) else Color(0xFFF0FDF4)
        val innerBorder = Drawer3DTokens.FreshGreenTop.copy(alpha = if (isDark) 0.36f else 0.28f)

        Surface(
            shape = RoundedCornerShape(15.dp),
            color = innerBg,
            border = BorderStroke(1.dp, innerBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, bottom = 6.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DawakUserAvatar(
                        user = ownerUser,
                        size = 46.dp,
                        borderWidth = 2.dp,
                        ringAccentColor = Drawer3DTokens.FreshGreenTop,
                        contentDescription = PharmacyConfig.OWNER_NAME,
                        testTagPrefix = "drawer_contact_avatar"
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.yourPharmacist,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Drawer3DTokens.FreshGreenTop else Drawer3DTokens.FreshGreenBottom
                        )
                        Text(
                            text = if (language == AppLanguage.AR) PharmacyConfig.OWNER_NAME_AR else PharmacyConfig.OWNER_NAME,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) DawakWhite else DawakDarkNavy
                        )
                    }
                }

                RoyalSectionDivider(accentColor = Drawer3DTokens.FreshGreenTop)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Drawer3DTokens.FreshGreenTop.copy(alpha = if (isDark) 0.16f else 0.10f),
                    border = BorderStroke(0.8.dp, Drawer3DTokens.FreshGreenTop.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            safeStartActivity(
                                context,
                                Intent(Intent.ACTION_DIAL, Uri.parse("tel:${PharmacyConfig.OWNER_PHONE}"))
                            )
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = strings.tapToCall,
                            tint = if (isDark) Drawer3DTokens.FreshGreenTop else Drawer3DTokens.FreshGreenBottom,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = PharmacyConfig.OWNER_PHONE,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) DawakWhite else DawakDarkNavy
                            )
                            Text(
                                text = strings.tapToCall,
                                style = MaterialTheme.typography.labelSmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerPrivacyPolicyDialog(
    strings: Strings,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current

    Dialog(onDismissRequest = onDismiss) {
        SolidDrawerDialogSurface(isDark = isDark, testTag = "drawer_privacy_policy_dialog") {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Drawer3DSquircleIcon(
                        glyph = DrawerSquircleGlyph.SHIELD_LOCK,
                        topColor = Drawer3DTokens.VioletBlueTop,
                        bottomColor = Drawer3DTokens.VioletBlueBottom,
                        size = 42.dp,
                        cornerRadius = 13.dp
                    )
                    Text(
                        text = strings.privacyPolicyTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) DawakWhite else DawakDarkNavy
                    )
                }

                RoyalSectionDivider(accentColor = Drawer3DTokens.VioletBlueTop)

                strings.privacyPolicySections.forEach { (heading, body) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Drawer3DTokens.VioletBlueTop.copy(alpha = if (isDark) 0.14f else 0.08f),
                        border = BorderStroke(
                            0.8.dp,
                            Drawer3DTokens.VioletBlueTop.copy(alpha = if (isDark) 0.30f else 0.22f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakSubheadingColor(isDark)
                            )
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 18.sp,
                                color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)
                            )
                        }
                    }
                }

                RoyalGradientButton(
                    onClick = onDismiss,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("close_privacy_dialog_button")
                ) {
                    Text(
                        text = strings.close,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = DawakWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun SolidDrawerDialogSurface(
    isDark: Boolean,
    testTag: String,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(DawakTokens.RadiusDialog)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 400.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (isDark) listOf(Color(0xFF0A3260), DawakDeepestNavy)
                    else listOf(DawakWhite, Color(0xFFF3F9FF))
                )
            )
            .border(
                width = 1.dp,
                color = if (isDark) DawakSkyBlue.copy(alpha = 0.22f) else DawakPrimaryBlue.copy(alpha = 0.18f),
                shape = shape
            )
            .testTag(testTag),
        content = content
    )
}

@Composable
fun DrawerChevronIndicator(expanded: Boolean, isDark: Boolean) {
    val seniorMode = LocalSeniorMode.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(if (seniorMode) 320 else 200),
        label = "chevronRotation"
    )
    Icon(
        imageVector = Icons.Filled.ExpandMore,
        contentDescription = null,
        tint = when {
            seniorMode && isDark -> DawakSkyBlue
            seniorMode -> DawakDarkNavy
            isDark -> DawakSkyBlue.copy(alpha = 0.78f)
            else -> DawakPrimaryBlue.copy(alpha = 0.68f)
        },
        modifier = Modifier
            .size(if (seniorMode) 26.dp else 20.dp)
            .graphicsLayer { rotationZ = rotation }
    )
}

private fun safeStartActivity(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}
