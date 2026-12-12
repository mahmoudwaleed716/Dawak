package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.Strings
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.DawakPrimaryBlue
import kotlin.math.max

enum class HealthBarTab {
    WOMEN,
    PROFILE,
    TRACKING,
    REFILLS,
    MEDICATIONS,
    WATER
}

@Stable
object MaleHealthColors {
    val DarkBgTop = Color(0xFF0F2D5C)
    val DarkBgBase = Color(0xFF06142B)
    val DarkGlass = Color(0x8C122C5A)
    val DarkBorder = Color(0x2E8CB9FF)
    val DarkBarBg = Color(0xC70C2044)
    val DarkText = Color(0xFFEAF2FF)
    val DarkMuted = Color(0xFF8AA3C9)
    val DarkSelectedText = Color(0xFFD6E8FF)

    val LightBgTop = Color(0xFFF4F8FF)
    val LightBgMid = Color(0xFFEBF3FF)
    val LightBgBottom = Color(0xFFE2ECFF)
    val LightGlass = Color(0xD9FFFFFF)
    val LightBorder = Color(0x383B8CFF)
    val LightBarBg = Color(0xDBFFFFFF)
    val LightText = Color(0xFF0F2A56)
    val LightMuted = Color(0xFF4E6892)
    val LightUnselectedText = Color(0xFF5D7294)

    val AccentBlue = Color(0xFF3B8CFF)
    val BadgeTop = Color(0xFF3B8CFF)
    val BadgeBottom = Color(0xFF1A5FD0)

    val ChipProfile = Color(0xFF4A74E8)
    val ChipTracking = Color(0xFF2FA5C9)
    val ChipMeds = Color(0xFF3B8CFF)
    val ChipWater = Color(0xFF19B8A6)
}

@Composable
fun HealthTabIconCanvas(
    tab: HealthBarTab,
    tint: Color,
    glowColor: Color? = null,
    strokeWidthDp: Dp = 1.8.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val u = size.width / 24f
        val strokePx = strokeWidthDp.toPx()

        if (glowColor != null) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = 0.40f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width / 2f, size.height / 2f)
            )
        }

        val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tab) {
            HealthBarTab.WOMEN -> {
                val p = Path().apply {
                    moveTo(19.5f * u, 12.572f * u)
                    lineTo(12f * u, 20f * u)
                    lineTo(4.5f * u, 12.572f * u)
                    cubicTo(2.4f * u, 10.4f * u, 2.7f * u, 6.7f * u, 5.2f * u, 5.0f * u)
                    cubicTo(7.4f * u, 3.6f * u, 10.4f * u, 4.2f * u, 12f * u, 6.006f * u)
                    cubicTo(13.6f * u, 4.2f * u, 16.6f * u, 3.6f * u, 18.8f * u, 5.0f * u)
                    cubicTo(21.3f * u, 6.7f * u, 21.6f * u, 10.4f * u, 19.5f * u, 12.572f * u)
                    close()
                }
                drawPath(p, color = tint, style = strokeStyle)
            }

            HealthBarTab.PROFILE -> {
                val shield = Path().apply {
                    moveTo(11.46f * u, 20.846f * u)
                    cubicTo(6.2f * u, 19.2f * u, 3.5f * u, 13.5f * u, 3.5f * u, 6f * u)
                    cubicTo(6.8f * u, 6f * u, 9.8f * u, 4.8f * u, 12f * u, 3f * u)
                    cubicTo(14.2f * u, 4.8f * u, 17.2f * u, 6f * u, 20.5f * u, 6f * u)
                    cubicTo(20.6f * u, 8.6f * u, 20.5f * u, 10.9f * u, 20.41f * u, 13.06f * u)
                }
                drawPath(shield, color = tint, style = strokeStyle)
                val check = Path().apply {
                    moveTo(15f * u, 19f * u)
                    lineTo(17f * u, 21f * u)
                    lineTo(21f * u, 17f * u)
                }
                drawPath(check, color = tint, style = strokeStyle)
            }

            HealthBarTab.TRACKING -> {
                drawLine(
                    color = tint,
                    start = Offset(4f * u, 19f * u),
                    end = Offset(20f * u, 19f * u),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                val line = Path().apply {
                    moveTo(4f * u, 15f * u)
                    lineTo(8f * u, 9f * u)
                    lineTo(12f * u, 11f * u)
                    lineTo(16f * u, 6f * u)
                    lineTo(20f * u, 10f * u)
                }
                drawPath(line, color = tint, style = strokeStyle)
            }

            HealthBarTab.REFILLS -> {
                drawLine(color = tint, start = Offset(4f * u, 6f * u), end = Offset(20f * u, 6f * u), strokeWidth = strokePx, cap = StrokeCap.Round)
                drawLine(color = tint, start = Offset(4f * u, 12f * u), end = Offset(20f * u, 12f * u), strokeWidth = strokePx, cap = StrokeCap.Round)
                drawLine(color = tint, start = Offset(4f * u, 18f * u), end = Offset(14f * u, 18f * u), strokeWidth = strokePx, cap = StrokeCap.Round)
            }

            HealthBarTab.MEDICATIONS -> {
                rotate(degrees = -45f, pivot = Offset(12f * u, 12f * u)) {
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(3.5f * u, 7.5f * u),
                        size = Size(17f * u, 9f * u),
                        cornerRadius = CornerRadius(4.5f * u, 4.5f * u),
                        style = strokeStyle
                    )
                    drawLine(
                        color = tint,
                        start = Offset(12f * u, 7.5f * u),
                        end = Offset(12f * u, 16.5f * u),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
            }

            HealthBarTab.WATER -> {
                val drop = Path().apply {
                    moveTo(12f * u, 3.6f * u)
                    cubicTo(14.5f * u, 7.2f * u, 18.8f * u, 12.1f * u, 18.0f * u, 15.8f * u)
                    cubicTo(17.1f * u, 19.6f * u, 13.7f * u, 21.1f * u, 12f * u, 21.0f * u)
                    cubicTo(10.3f * u, 21.1f * u, 6.9f * u, 19.6f * u, 6.0f * u, 15.8f * u)
                    cubicTo(5.2f * u, 12.1f * u, 9.5f * u, 7.2f * u, 12f * u, 3.6f * u)
                    close()
                }
                drawPath(drop, color = tint, style = strokeStyle)
            }
        }
    }
}

@Composable
fun MaleHealthBackgroundSurface(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (isDark) {
            drawRect(color = MaleHealthColors.DarkBgBase)
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to MaleHealthColors.DarkBgTop,
                        0.68f to MaleHealthColors.DarkBgBase,
                        1f to MaleHealthColors.DarkBgBase
                    ),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = max(size.width * 0.95f, size.height * 0.68f)
                )
            )
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to MaleHealthColors.LightBgTop,
                        0.55f to MaleHealthColors.LightBgMid,
                        1f to MaleHealthColors.LightBgBottom
                    )
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to Color(0x5575B2FF),
                        0.65f to Color.Transparent,
                        1f to Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = max(size.width * 0.90f, size.height * 0.55f)
                )
            )
        }
    }
}

@Composable
fun MaleHealthHeaderRow(
    title: String,
    isDark: Boolean,
    backContentDescription: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutDirection = LocalLayoutDirection.current
    val btnBg = if (isDark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.78f)
    val btnBorder = if (isDark) MaleHealthColors.DarkBorder else MaleHealthColors.LightBorder
    val iconColor = if (isDark) Color.White else MaleHealthColors.LightText
    val titleColor = if (isDark) MaleHealthColors.DarkText else MaleHealthColors.LightText

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onBack)
                .testTag("male_health_back_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(btnBg)
                    .border(1.dp, btnBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(18.dp)
                        .semantics { contentDescription = backContentDescription }
                ) {
                    val isRtl = layoutDirection == LayoutDirection.Rtl
                    val strokePx = 2.dp.toPx()
                    val sx = { x: Float -> if (isRtl) size.width - x else x }
                    val w = size.width
                    val h = size.height
                    drawLine(
                        color = iconColor,
                        start = Offset(sx(w * 0.79f), h * 0.50f),
                        end = Offset(sx(w * 0.21f), h * 0.50f),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = iconColor,
                        start = Offset(sx(w * 0.46f), h * 0.25f),
                        end = Offset(sx(w * 0.21f), h * 0.50f),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = iconColor,
                        start = Offset(sx(w * 0.46f), h * 0.75f),
                        end = Offset(sx(w * 0.21f), h * 0.50f),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Box(
            modifier = Modifier
                .size(34.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(11.dp),
                    ambientColor = MaleHealthColors.AccentBlue.copy(alpha = 0.55f),
                    spotColor = MaleHealthColors.AccentBlue.copy(alpha = 0.55f)
                )
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(MaleHealthColors.BadgeTop, MaleHealthColors.BadgeBottom)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                val u = size.width / 24f
                val heart = Path().apply {
                    moveTo(12f * u, 21f * u)
                    cubicTo(6.5f * u, 17.3f * u, 4f * u, 13.8f * u, 4f * u, 10f * u)
                    cubicTo(4f * u, 6.9f * u, 6.6f * u, 4.8f * u, 9.4f * u, 5.2f * u)
                    cubicTo(10.7f * u, 5.4f * u, 11.5f * u, 6.2f * u, 12f * u, 7f * u)
                    cubicTo(12.5f * u, 6.2f * u, 13.3f * u, 5.4f * u, 14.6f * u, 5.2f * u)
                    cubicTo(17.4f * u, 4.8f * u, 20f * u, 6.9f * u, 20f * u, 10f * u)
                    cubicTo(20f * u, 13.8f * u, 17.5f * u, 17.3f * u, 12f * u, 21f * u)
                    close()
                }
                drawPath(heart, color = Color.White)
            }
        }
    }
}

@Composable
private fun MaleGlassCard(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed && !reducedMotion) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "maleGlassScale"
    )
    val shape = RoundedCornerShape(26.dp)
    val bgColor = if (isDark) MaleHealthColors.DarkGlass else MaleHealthColors.LightGlass
    val borderColor = if (isDark) MaleHealthColors.DarkBorder else MaleHealthColors.LightBorder

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (isDark) 10.dp else 8.dp,
                shape = shape,
                ambientColor = if (isDark) Color(0x45000000) else Color(0x281A5FD0),
                spotColor = if (isDark) Color(0x55000000) else Color(0x241A5FD0)
            )
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else {
                    Modifier
                }
            )
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun MaleCardChip(
    color: Color,
    iconTab: HealthBarTab,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.size(22.dp)) {
            HealthTabIconCanvas(
                tab = iconTab,
                tint = Color.White,
                glowColor = null,
                strokeWidthDp = 2.dp
            )
        }
    }
}

@Composable
fun MaleHealthEntryHubScreen(
    isArabic: Boolean,
    strings: Strings,
    isDark: Boolean,
    onBack: () -> Unit,
    onOpenProfileDetails: () -> Unit,
    onOpenTracking: () -> Unit,
    onOpenMedications: () -> Unit,
    onOpenWater: () -> Unit
) {
    val titleColor = if (isDark) MaleHealthColors.DarkText else MaleHealthColors.LightText
    val mutedColor = if (isDark) MaleHealthColors.DarkMuted else MaleHealthColors.LightMuted

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("male_health_entry_hub")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MaleHealthHeaderRow(
                title = strings.myHealthTitle,
                isDark = isDark,
                backContentDescription = strings.cancel,
                onBack = onBack
            )

            // 1. Wide card: ملفي الصحي
            MaleGlassCard(
                isDark = isDark,
                onClick = onOpenProfileDetails,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("male_entry_profile_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MaleCardChip(
                        color = MaleHealthColors.ChipProfile,
                        iconTab = HealthBarTab.PROFILE
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (isArabic) "ملفي الصحي" else "My Health Profile",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor
                        )
                        Text(
                            text = if (isArabic) "بياناتك الصحية في مكان واحد" else "Your health info in one place",
                            fontSize = 11.5.sp,
                            color = mutedColor
                        )
                    }
                }
            }

            // 2. Half-width row: متابعتي & أدويتي
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MaleGlassCard(
                    isDark = isDark,
                    onClick = onOpenTracking,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("male_entry_tracking_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MaleCardChip(
                            color = MaleHealthColors.ChipTracking,
                            iconTab = HealthBarTab.TRACKING
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (isArabic) "متابعتي" else "Tracking",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isArabic) "القياسات اليومية" else "Daily measurements",
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = mutedColor
                            )
                        }
                    }
                }

                MaleGlassCard(
                    isDark = isDark,
                    onClick = onOpenMedications,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("male_entry_meds_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MaleCardChip(
                            color = MaleHealthColors.ChipMeds,
                            iconTab = HealthBarTab.MEDICATIONS
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (isArabic) "أدويتي" else "Meds",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isArabic) "جدول الجرعات" else "Dose schedule",
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = mutedColor
                            )
                        }
                    }
                }
            }

            // 3. Wide card: الماء
            MaleGlassCard(
                isDark = isDark,
                onClick = onOpenWater,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 104.dp)
                    .testTag("male_entry_water_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MaleCardChip(
                        color = MaleHealthColors.ChipWater,
                        iconTab = HealthBarTab.WATER
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (isArabic) "الماء" else "Water",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor
                        )
                        Text(
                            text = if (isArabic) "تابع شربك اليومي" else "Track daily hydration",
                            fontSize = 11.5.sp,
                            color = mutedColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MaleWaterPlaceholderScreen(
    isArabic: Boolean,
    strings: Strings,
    isDark: Boolean,
    onBack: () -> Unit
) {
    val headingColor = if (isDark) MaleHealthColors.DarkText else MaleHealthColors.LightText
    val mutedColor = if (isDark) MaleHealthColors.DarkMuted else MaleHealthColors.LightMuted
    val chipColor = MaleHealthColors.ChipWater

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("male_water_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MaleHealthHeaderRow(
                title = if (isArabic) "الماء" else "Water",
                isDark = isDark,
                backContentDescription = strings.cancel,
                onBack = onBack
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                MaleGlassCard(
                    isDark = isDark,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MaleCardChip(
                            color = chipColor,
                            iconTab = HealthBarTab.WATER
                        )
                        Text(
                            text = if (isArabic) "الماء" else "Water",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = headingColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.comingSoon,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = chipColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isArabic) {
                                "متابعة شرب الماء اليومي ستتوفر قريباً."
                            } else {
                                "Daily hydration tracking will be available soon."
                            },
                            fontSize = 12.sp,
                            color = mutedColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MaleHealthBottomBar(
    selectedTab: HealthBarTab,
    isDark: Boolean,
    isArabic: Boolean,
    onSelectTab: (HealthBarTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current

    val tabs = remember(isArabic) {
        listOf(
            HealthBarTab.PROFILE to (if (isArabic) "ملفي" else "Profile"),
            HealthBarTab.TRACKING to (if (isArabic) "متابعتي" else "Tracking"),
            HealthBarTab.REFILLS to (if (isArabic) "التعبئة" else "Refills"),
            HealthBarTab.MEDICATIONS to (if (isArabic) "أدويتي" else "Meds"),
            HealthBarTab.WATER to (if (isArabic) "الماء" else "Water")
        )
    }

    val shape = RoundedCornerShape(26.dp)
    val borderColor = if (isDark) MaleHealthColors.DarkBorder else MaleHealthColors.LightBorder
    val shadowColor = if (isDark) Color(0x73000000) else Color(0x331A5FD0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = shape,
                    ambientColor = if (isDark) MaleHealthColors.AccentBlue.copy(alpha = 0.22f) else shadowColor,
                    spotColor = shadowColor
                )
                .clip(shape)
                .background(if (isDark) MaleHealthColors.DarkBarBg else MaleHealthColors.LightBarBg)
                .border(1.dp, borderColor, shape)
                .padding(6.dp)
                .testTag("male_health_bottom_bar")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { (tab, label) ->
                    val selected = tab == selectedTab
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed && !reducedMotion) 0.96f else 1f,
                        animationSpec = tween(durationMillis = 120),
                        label = "maleNavPressScale"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1f,
                        animationSpec = if (reducedMotion) tween(1) else tween(250, easing = FastOutSlowInEasing),
                        label = "maleNavIconScale"
                    )
                    val iconOffsetY by animateDpAsState(
                        targetValue = if (selected) (-1).dp else 0.dp,
                        animationSpec = if (reducedMotion) tween(1) else tween(250, easing = FastOutSlowInEasing),
                        label = "maleNavIconLift"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = when {
                            selected && isDark -> MaleHealthColors.DarkSelectedText
                            selected && !isDark -> DawakPrimaryBlue
                            isDark -> MaleHealthColors.DarkMuted
                            else -> MaleHealthColors.LightUnselectedText
                        },
                        animationSpec = if (reducedMotion) tween(1) else tween(250, easing = FastOutSlowInEasing),
                        label = "maleNavTextColor"
                    )
                    val pillTopAlpha by animateFloatAsState(
                        targetValue = if (selected) (if (isDark) 0.34f else 0.22f) else 0f,
                        animationSpec = if (reducedMotion) tween(1) else tween(250, easing = FastOutSlowInEasing),
                        label = "maleNavPillTopAlpha"
                    )
                    val pillBotAlpha by animateFloatAsState(
                        targetValue = if (selected) (if (isDark) 0.14f else 0.08f) else 0f,
                        animationSpec = if (reducedMotion) tween(1) else tween(250, easing = FastOutSlowInEasing),
                        label = "maleNavPillBotAlpha"
                    )

                    val tabShape = RoundedCornerShape(20.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(tabShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaleHealthColors.AccentBlue.copy(alpha = pillTopAlpha),
                                        MaleHealthColors.AccentBlue.copy(alpha = pillBotAlpha)
                                    )
                                )
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                            .testTag("male_health_nav_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth(0.48f)
                                    .height(2.5.dp)
                                    .shadow(
                                        elevation = 6.dp,
                                        shape = RoundedCornerShape(3.dp),
                                        ambientColor = MaleHealthColors.AccentBlue,
                                        spotColor = MaleHealthColors.AccentBlue
                                    )
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MaleHealthColors.AccentBlue)
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .offset(y = iconOffsetY)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                HealthTabIconCanvas(
                                    tab = tab,
                                    tint = contentColor,
                                    glowColor = if (selected) MaleHealthColors.AccentBlue else null
                                )
                            }
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }
    }
}
