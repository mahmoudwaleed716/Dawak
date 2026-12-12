package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.i18n.Strings
import com.example.ui.theme.*

@Composable
fun rememberStaggeredEntrance(
    visible: Boolean,
    index: Int,
    reducedMotion: Boolean
): Pair<Float, Float> {
    val density = LocalDensity.current
    val initialShiftPx = with(density) { 12.dp.toPx() }
    val delayMs = if (visible && !reducedMotion) (index * 25).coerceAtMost(175) else 0
    val durationMs = if (visible) 220 else 100

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = durationMs, delayMillis = delayMs, easing = FastOutSlowInEasing),
        label = "drawerStaggerAlpha_$index"
    )
    val shift by animateFloatAsState(
        targetValue = if (visible || reducedMotion) 0f else initialShiftPx,
        animationSpec = tween(durationMillis = durationMs, delayMillis = delayMs, easing = FastOutSlowInEasing),
        label = "drawerStaggerShift_$index"
    )
    return alpha to shift
}

@Composable
fun SolidLanguageRow(
    isDark: Boolean,
    language: AppLanguage,
    strings: Strings,
    onToggleLanguage: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberPrefersReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "langRowScale"
    )
    val rowShape = RoundedCornerShape(15.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(rowShape)
            .background(
                if (isPressed) DawakBrightBlue.copy(alpha = if (isDark) 0.18f else 0.10f) else Color.Transparent
            )
            .then(
                if (isPressed) {
                    Modifier.border(1.dp, DawakBrightBlue.copy(alpha = 0.60f), rowShape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleLanguage()
            }
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag("drawer_single_language_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Drawer3DSquircleIcon(
            icon = Icons.Filled.Language,
            topColor = Drawer3DTokens.TealTop,
            bottomColor = Drawer3DTokens.TealBottom,
            size = 42.dp,
            cornerRadius = 13.dp,
            pressed = isPressed
        )

        val seniorMode = LocalSeniorMode.current
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = strings.languageLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (seniorMode) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isDark) DawakWhite else DawakDarkNavy,
                maxLines = if (seniorMode) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (language == AppLanguage.AR) "العربية" else "English",
                style = MaterialTheme.typography.labelSmall,
                color = if (seniorMode) dawakSecondaryTextColor(isDark)
                else if (isDark) DawakSkyBlue.copy(alpha = 0.76f) else DawakPrimaryBlue.copy(alpha = 0.76f)
            )
        }

        Surface(
            shape = RoundedCornerShape(13.dp),
            color = if (isDark) DawakPrimaryBlue.copy(alpha = 0.45f) else DawakSkyBlue,
            border = BorderStroke(
                1.dp,
                if (isDark) DawakBrightBlue.copy(alpha = 0.60f) else DawakPrimaryBlue.copy(alpha = 0.30f)
            )
        ) {
            AnimatedContent(
                targetState = language,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "drawerLanguageTargetPill"
            ) { lang ->
                Text(
                    text = if (lang == AppLanguage.AR) "English" else "العربية",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) DawakWhite else DawakDarkNavy,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
fun SolidAppearanceRow(
    isDark: Boolean,
    strings: Strings,
    onToggleTheme: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "themeRowScale"
    )
    val trackColor by animateColorAsState(
        targetValue = if (isDark) DawakDarkNavy else DawakSkyBlue,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "solidThemeTrack"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (isDark) DawakPrimaryBlue else DawakWhite,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "solidThemeThumb"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isDark) DawakWhite else DawakBrightBlue,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "solidThemeIconColor"
    )
    val iconRotation by animateFloatAsState(
        targetValue = if (isDark) 360f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "solidThemeIconRotation"
    )
    val travelPx = with(density) { 34.dp.toPx() }
    val thumbTranslationX by animateFloatAsState(
        targetValue = if (isDark) (if (isRtl) -travelPx else travelPx) else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "solidThemeThumbTransform"
    )

    val rowShape = RoundedCornerShape(15.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(rowShape)
            .background(
                if (isPressed) DawakBrightBlue.copy(alpha = if (isDark) 0.18f else 0.10f) else Color.Transparent
            )
            .then(
                if (isPressed) {
                    Modifier.border(1.dp, DawakBrightBlue.copy(alpha = 0.60f), rowShape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleTheme()
            }
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag("drawer_single_theme_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Drawer3DSquircleIcon(
            icon = if (isDark) Icons.Filled.DarkMode else Icons.Filled.LightMode,
            topColor = if (isDark) Drawer3DTokens.IndigoTop else Drawer3DTokens.AmberTop,
            bottomColor = if (isDark) Drawer3DTokens.IndigoBottom else Drawer3DTokens.AmberBottom,
            size = 42.dp,
            cornerRadius = 13.dp,
            pressed = isPressed,
            goldAccent = true
        )

        val seniorMode = LocalSeniorMode.current
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = strings.appearanceSettings,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (seniorMode) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isDark) DawakWhite else DawakDarkNavy,
                maxLines = if (seniorMode) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
            AnimatedContent(
                targetState = isDark,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "drawerThemeSubtitle"
            ) { dark ->
                Text(
                    text = if (dark) strings.themeDark else strings.themeLight,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = if (seniorMode) dawakSecondaryTextColor(dark)
                    else if (dark) DawakSkyBlue.copy(alpha = 0.76f) else DawakPrimaryBlue.copy(alpha = 0.76f)
                )
            }
        }

        Box(
            modifier = Modifier
                .width(72.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(trackColor)
                .border(
                    width = 1.dp,
                    color = if (isDark) DawakBrightBlue.copy(alpha = 0.55f) else DawakPrimaryBlue.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(19.dp)
                )
                .padding(4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.LightMode,
                    contentDescription = null,
                    tint = if (isDark) DawakSkyBlue.copy(alpha = 0.45f) else DawakPrimaryBlue,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(start = 3.dp)
                )
                Icon(
                    imageVector = Icons.Filled.DarkMode,
                    contentDescription = null,
                    tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue.copy(alpha = 0.40f),
                    modifier = Modifier
                        .size(16.dp)
                        .padding(end = 3.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = thumbColor,
                shadowElevation = 2.dp,
                border = BorderStroke(
                    1.dp,
                    if (isDark) DawakBrightBlue else DawakPrimaryBlue.copy(alpha = 0.50f)
                ),
                modifier = Modifier
                    .size(30.dp)
                    .graphicsLayer {
                        translationX = thumbTranslationX
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isDark) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier
                            .size(17.dp)
                            .graphicsLayer { rotationZ = iconRotation }
                    )
                }
            }
        }
    }
}

@Composable
fun EmergencyMenuItemRow(
    title: String,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "emergencyRowScale"
    )

    val pulseAlpha = if (reducedMotion) {
        1f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "emergencyPulse")
        infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "emergencyPulseAlpha"
        ).value
    }

    val rowShape = RoundedCornerShape(15.dp)
    val softRedTop = StatusError
    val softRedBottom = Color(0xFF9F1D35)
    val rowBg = if (isPressed) {
        StatusError.copy(alpha = if (isDark) 0.24f else 0.13f)
    } else {
        StatusError.copy(alpha = if (isDark) 0.12f else 0.06f)
    }
    val titleColor = if (isDark) Color(0xFFFFB4BE) else Color(0xFFB4233C)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(rowShape)
            .background(rowBg)
            .border(
                width = 1.dp,
                color = StatusError.copy(alpha = if (isDark) 0.45f else 0.38f),
                shape = rowShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Drawer3DSquircleIcon(
                icon = Icons.Filled.LocalHospital,
                topColor = softRedTop,
                bottomColor = softRedBottom,
                size = 42.dp,
                cornerRadius = 13.dp,
                pressed = isPressed
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Gentle pulsing red dot (transform and opacity only)
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .graphicsLayer {
                                alpha = pulseAlpha
                                val dotScale = if (!reducedMotion) (0.85f + 0.35f * pulseAlpha) else 1f
                                scaleX = dotScale
                                scaleY = dotScale
                            }
                            .clip(CircleShape)
                            .background(StatusError)
                    )
                }
                Text(
                    text = if (LocalAppLanguage.current == AppLanguage.AR) "أرقام الطوارئ السريعة" else "Quick emergency hotline",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusError.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = StatusError.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
